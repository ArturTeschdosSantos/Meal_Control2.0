package com.example.educontrol.clinic;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import com.example.educontrol.school.*;
import com.example.educontrol.student.Student;
import com.example.educontrol.student.Period;
import com.example.educontrol.repositories.StudentRepository;
import com.example.educontrol.service.ExcelService;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api")
public class EduControlController {
    private static final Set<String> ROLES = Set.of("ADMIN", "TEACHER", "KITCHEN");
    private static final Set<String> STATUSES = Set.of("PRESENTE", "AUSENTE", "JUSTIFICADO");
    private final StudentRepository students;
    private final UserAccountRepository users;
    private final AttendanceCallRepository calls;
    private final AttendanceRecordRepository attendance;
    private final MealRecordRepository meals;
    private final MealPlanRepository plans;
    private final MealIntakeRepository intake;
    private final AuditEventRepository audit;
    private final SchoolSettingRepository settings;
    private final ExcelService excelService;

    public EduControlController(StudentRepository students, UserAccountRepository users, AttendanceCallRepository calls,
            AttendanceRecordRepository attendance, MealRecordRepository meals, MealPlanRepository plans,
            AuditEventRepository audit, SchoolSettingRepository settings, ExcelService excelService, MealIntakeRepository intake) {
        this.intake = intake;
        this.students=students; this.users=users; this.calls=calls; this.attendance=attendance;
        this.meals=meals; this.plans=plans; this.audit=audit; this.settings=settings; this.excelService=excelService;
    }

    @GetMapping("/dashboard")
    public Map<String,Object> dashboard(@RequestParam(required=false) LocalDate date,HttpSession session) {
        LocalDate day=date==null?LocalDate.now():date; List<Student> roster=visibleStudents(session);
        List<AttendanceCall> due=calls.findAll().stream().filter(c->c.getAttendanceDate().equals(day)&&allowedClass(session,c.getClassroom())).toList();
        List<AttendanceRecord> dayRecords=attendance.findAll().stream().filter(r->r.getCall().getAttendanceDate().equals(day)&&allowedClass(session,r.getCall().getClassroom())).toList();
        Set<String> done=due.stream().map(AttendanceCall::getClassroom).collect(Collectors.toSet());
        List<String> pending=roster.stream().map(Student::getClassroom).filter(Objects::nonNull).distinct().filter(c->!done.contains(c)).sorted().toList();
        return Map.of("date",day,"students",roster.size(),"present",dayRecords.stream().filter(r->r.getStatus().equals("PRESENTE")).count(),
                "absent",dayRecords.stream().filter(r->r.getStatus().equals("AUSENTE")).count(),"justified",dayRecords.stream().filter(r->r.getStatus().equals("JUSTIFICADO")).count(),
                "attendancePercent",dayRecords.isEmpty()?0:(int)Math.round(100.0*dayRecords.stream().filter(r->r.getStatus().equals("PRESENTE")).count()/dayRecords.size()),
                "meals",meals.findAll().stream().filter(m->m.getMealDate().equals(day)).filter(m->allowedMealStudent(session,m.getStudent())).count(),"pendingClasses",pending);
    }

    @GetMapping("/students")
    public List<Student> listStudents(@RequestParam(defaultValue="") String q,@RequestParam(required=false) String classroom,
            @RequestParam(required=false) Boolean active,HttpSession session){
        if(role(session).equals("KITCHEN")) deny();
        String term=q.trim().toLowerCase(Locale.ROOT);
        return students.findAll().stream().filter(s->allowedClass(session,s.getClassroom()))
                .filter(s->active==null||s.isActive()==active).filter(s->classroom==null||classroom.equals(s.getClassroom()))
                .filter(s->term.isBlank()||s.getName().toLowerCase(Locale.ROOT).contains(term))
                .sorted(Comparator.comparing(Student::getName,String.CASE_INSENSITIVE_ORDER)).toList();
    }

    @PostMapping("/students") @ResponseStatus(HttpStatus.CREATED)
    public Student createStudent(@RequestBody Student body,HttpSession session){
        requireAdminOrTeacher(session); validateStudent(body); assertClass(session,body.getClassroom().trim()); body.setId(null); body.setActive(true);
        Student saved = students.saveAndFlush(body);
        audit(session,"CRIAR","ALUNO",saved.getId().toString());
        return saved;
    }
    @PutMapping("/students/{id}") public Student updateStudent(@PathVariable UUID id,@RequestBody Student body,HttpSession session){
        requireAdminOrTeacher(session); Student old=student(id); assertClass(session,old.getClassroom()); validateStudent(body);
        assertClass(session,body.getClassroom().trim());
        old.setName(body.getName().trim()); old.setClassroom(body.getClassroom().trim()); old.setTurn(body.getTurn());
        old.setFoodRestrictions(body.getFoodRestrictions());
        audit(session,"ALTERAR","ALUNO",old.getId().toString()); return students.saveAndFlush(old);
    }
    @PostMapping("/students/{id}/inactivate") public Student inactivateStudent(@PathVariable UUID id,HttpSession session){
        requireAdminOrTeacher(session); Student s=student(id); assertClass(session,s.getClassroom()); s.setActive(false); audit(session,"INATIVAR","ALUNO",s.getId().toString()); return students.saveAndFlush(s);
    }
    @GetMapping("/classes") public List<String> classes(HttpSession session){Set<String> result=new TreeSet<>(visibleStudents(session).stream().map(Student::getClassroom).filter(Objects::nonNull).toList());if(role(session).equals("ADMIN")){settings.findById(1).map(SchoolSetting::getClassrooms).ifPresent(value->Arrays.stream(value.split(",")).map(String::trim).filter(v->!v.isBlank()).forEach(result::add));}return List.copyOf(result);}

    @GetMapping("/attendance") public Map<String,Object> getAttendance(@RequestParam String classroom,@RequestParam LocalDate date,HttpSession session){
        assertClass(session,classroom); List<Student> roster=students.findAll().stream().filter(Student::isActive).filter(s->classroom.equals(s.getClassroom())).sorted(Comparator.comparing(Student::getName)).toList();
        Optional<AttendanceCall> call=calls.findByClassroomAndAttendanceDate(classroom,date);
        Map<UUID,AttendanceRecord> saved=call.map(c->attendance.findByCallIdOrderByStudentNameAsc(c.getId()).stream().collect(Collectors.toMap(r->r.getStudent().getId(),r->r))).orElse(Map.of());
        List<Map<String,Object>> rows=roster.stream().map(s->{AttendanceRecord r=saved.get(s.getId()); return Map.<String,Object>of("student",s,"status",r==null?"AUSENTE":r.getStatus(),"observation",r==null?"":Objects.toString(r.getObservation(),""));}).toList();
        return Map.of("classroom",classroom,"date",date,"saved",call.isPresent(),"students",rows);
    }
    @PutMapping("/attendance") @Transactional public Map<String,Object> saveAttendance(@RequestBody AttendanceRequest req,HttpSession session){
        requireAdminOrTeacher(session);
        if(req.classroom()==null||req.classroom().isBlank()||req.date()==null||req.records()==null)bad("Turma, data e registros da chamada são obrigatórios");
        String classroom = req.classroom().trim();
        assertClass(session,classroom); if(req.date().isBefore(LocalDate.now())&&!role(session).equals("ADMIN")) deny();
        List<Student> roster=students.findAll().stream().filter(Student::isActive).filter(s->classroom.equals(s.getClassroom())).toList();
        Set<UUID> studentIds=roster.stream().map(Student::getId).collect(Collectors.toSet());
        Map<UUID,AttendanceRequest.Row> submitted=new HashMap<>();
        for(AttendanceRequest.Row row:req.records()){
            if(row==null||row.studentId()==null||row.status()==null||row.status().isBlank())bad("Aluno e situação são obrigatórios em cada registro da chamada");
            String status=row.status().trim().toUpperCase(Locale.ROOT);
            if(!STATUSES.contains(status))bad("Situação inválida");
            if(!studentIds.contains(row.studentId()))bad("A chamada contém aluno inativo ou de outra turma");
            validateLength(row.observation(),500,"Observação");
            if(submitted.putIfAbsent(row.studentId(),new AttendanceRequest.Row(row.studentId(),status,row.observation()))!=null)bad("Aluno repetido na chamada");
        }
        AttendanceCall call=calls.findByClassroomAndAttendanceDate(classroom,req.date()).orElseGet(()->calls.saveAndFlush(new AttendanceCall(classroom,req.date(),username(session))));
        call.setRecordedBy(username(session)); call.setUpdatedAt(LocalDateTime.now());
        attendance.deleteAll(attendance.findByCallIdOrderByStudentNameAsc(call.getId()));
        // Execute removals before inserting replacements with the same call/student key.
        attendance.flush();
        int present=0,absent=0,justified=0;
        for(Student s:roster){
            AttendanceRequest.Row row=submitted.get(s.getId());
            String status=row==null?"AUSENTE":row.status();
            attendance.save(new AttendanceRecord(call,s,status,row==null?null:row.observation()));
            switch(status){case "PRESENTE" -> present++; case "AUSENTE" -> absent++; case "JUSTIFICADO" -> justified++;}
        }
        audit(session,"SALVAR_CHAMADA","PRESENCA",classroom+" / "+req.date());
        return Map.of("message","Chamada salva","present",present,"absent",absent,"justified",justified);
    }

    @GetMapping("/meal-intake/options")
    public Map<String,List<String>> intakeOptions(HttpSession session) {
        requireAdminOrTeacher(session);
        String permitted = settings.findById(1).map(SchoolSetting::getMealTypes)
                .orElse("LANCHE_MANHA,ALMOCO,LANCHE_TARDE");
        Set<String> classrooms = new TreeSet<>(classes(session));
        if ("TEACHER".equals(role(session))) {
            Arrays.stream(Objects.toString(session.getAttribute("eduClassrooms"), "").split(","))
                    .map(String::trim).filter(name -> !name.isBlank()).forEach(classrooms::add);
        }
        return Map.of("classes", List.copyOf(classrooms), "types", Arrays.stream(permitted.split(","))
                .map(String::trim).filter(type -> !type.isBlank()).distinct().toList());
    }

    public record IntakeRow(UUID id, String name, String restriction, Boolean ate) {}
    public record IntakeRequest(String classroom, LocalDate date, String type, Boolean ate) {}

    @GetMapping("/meal-intake")
    public List<IntakeRow> intakeRoster(@RequestParam String classroom, @RequestParam LocalDate date,
                                        @RequestParam String type, HttpSession session) {
        requireAdminOrTeacher(session);
        assertClass(session, classroom);
        validateMealType(type);
        Map<UUID, Boolean> outcomes = intake.findByStudentClassroomAndMealDateAndMealType(classroom, date, type)
                .stream().collect(Collectors.toMap(MealIntake::studentId, MealIntake::ate));
        return students.findByClassroomAndActiveTrueOrderByNameAscIdAsc(classroom).stream()
                .map(s -> new IntakeRow(s.getId(), s.getName(), s.getFoodRestrictions(), outcomes.get(s.getId())))
                .toList();
    }

    @PutMapping("/meal-intake/{id}")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void recordIntake(@PathVariable UUID id, @RequestBody IntakeRequest input, HttpSession session) {
        requireAdminOrTeacher(session);
        if (input.ate() == null || input.date() == null || input.classroom() == null)
            bad("Informe a turma, a data e se o aluno comeu.");
        assertClass(session, input.classroom());
        validateMealType(input.type());
        Student student = students.lockStudent(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        assertClass(session, student.getClassroom());
        if (!student.isActive() || !input.classroom().equals(student.getClassroom()))
            conflict("A turma do aluno mudou ou o cadastro foi inativado. Atualize a lista.");
        MealIntake record = intake.findByStudentIdAndMealDateAndMealType(id, input.date(), input.type())
                .orElseGet(() -> new MealIntake(student, input.date(), input.type()));
        record.record(input.ate(), username(session));
        intake.save(record);
    }

    @GetMapping("/meals") public Map<String,Object> getMeals(@RequestParam LocalDate date,@RequestParam String type,HttpSession session){
        validateMealType(type); List<Student> present=students.findAll().stream().filter(Student::isActive).filter(s->allowedMealStudent(session,s)&&attendance.existsByStudentIdAndCallAttendanceDateAndStatus(s.getId(),date,"PRESENTE")).toList();
        Set<UUID> marked=meals.findByMealDateAndMealType(date,type).stream().map(m->m.getStudent().getId()).collect(Collectors.toSet()); MealPlan plan=plans.findByMealDateAndMealType(date,type).orElse(null);
        return Map.of("date",date,"type",type,"students",present.stream().map(s->Map.of("student",s,"served",marked.contains(s.getId()))).toList(),"served",marked.size(),"present",present.size(),"prepared",plan==null?0:plan.getPrepared(),"menu",plan==null?"":Objects.toString(plan.getMenu(),""),"leftovers",Math.max(0,(plan==null?0:plan.getPrepared())-marked.size()));
    }
    @PutMapping("/meals/plan") @Transactional public MealPlan saveMealPlan(@RequestBody MealPlanRequest req,HttpSession session){requireRole(session,"ADMIN","KITCHEN"); if(req.date()==null)bad("Data é obrigatória"); validateMealType(req.type()); if(req.prepared()<0)bad("Quantidade não pode ser negativa");
        MealPlan plan=plans.findByMealDateAndMealType(req.date(),req.type()).orElseGet(()->new MealPlan(req.date(),req.type(),req.menu(),req.prepared(),username(session)));
        plan.setMenu(req.menu());plan.setPrepared(req.prepared());plan.setUpdatedBy(username(session));audit(session,"SALVAR_CARDAPIO","ALIMENTACAO",req.date()+" / "+req.type());return plans.saveAndFlush(plan); }
    @PostMapping("/meals") @ResponseStatus(HttpStatus.CREATED) @Transactional public MealRecord serveMeal(@RequestBody MealRequest req,HttpSession session){requireRole(session,"ADMIN","KITCHEN"); if(req.date()==null||req.type()==null||req.studentId()==null)bad("Aluno, data e tipo de refeição são obrigatórios");validateMealType(req.type()); Student s=student(req.studentId()); if(!s.isActive())bad("Aluno inativo não pode receber refeição"); if(!attendance.existsByStudentIdAndCallAttendanceDateAndStatus(s.getId(),req.date(),"PRESENTE"))bad("Refeição não registrada: aluno ausente ou sem chamada salva"); if(meals.existsByStudentIdAndMealDateAndMealType(s.getId(),req.date(),req.type()))conflict("Esta refeição já foi registrada para o aluno"); MealRecord r=meals.saveAndFlush(new MealRecord(s,req.date(),req.type(),username(session),req.source()==null?"ALIMENTACAO":req.source()));audit(session,"REGISTRAR_REFEICAO","REFEICAO",s.getId()+" / "+req.type());return r; }
    @DeleteMapping("/meals/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void undoMeal(@PathVariable UUID id,HttpSession session){requireRole(session,"ADMIN","KITCHEN"); MealRecord r=meals.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND)); if(!r.getRecordedBy().equals(username(session))&&!role(session).equals("ADMIN"))deny();audit(session,"DESFAZER_REFEICAO","REFEICAO",r.getStudent().getId()+" / "+r.getMealType());meals.delete(r);}
    @GetMapping("/quick-student")
    public Student quickStudent(@RequestParam String q, HttpSession session) {
        requireRole(session,"ADMIN","KITCHEN");
        List<Student> matches = students.findAll().stream().filter(Student::isActive)
                .filter(student -> student.getName().equalsIgnoreCase(q.trim())).limit(2).toList();
        if (matches.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Aluno ativo não encontrado");
        if (matches.size() > 1) conflict("Há alunos com o mesmo nome. Selecione a turma e o aluno em Alimentação.");
        return matches.get(0);
    }

    @GetMapping("/reports") public Map<String,Object> reports(@RequestParam LocalDate from,@RequestParam LocalDate to,@RequestParam(required=false) String classroom,@RequestParam(required=false) String student,@RequestParam(required=false) String mealType,HttpSession session){
        if(from.isAfter(to))bad("A data inicial deve ser anterior à data final");
        List<AttendanceRecord> a=attendance.findAll().stream().filter(r->!r.getCall().getAttendanceDate().isBefore(from)&&!r.getCall().getAttendanceDate().isAfter(to)&&allowedClass(session,r.getCall().getClassroom())&&(classroom==null||classroom.isBlank()||classroom.equals(r.getCall().getClassroom()))&&(student==null||student.isBlank()||r.getStudent().getId().toString().equals(student))).toList();
        List<MealRecord> m=meals.findAll().stream().filter(r->!r.getMealDate().isBefore(from)&&!r.getMealDate().isAfter(to)&&allowedMealStudent(session,r.getStudent())&&(classroom==null||classroom.isBlank()||classroom.equals(r.getStudent().getClassroom()))&&(student==null||student.isBlank()||r.getStudent().getId().toString().equals(student))&&(mealType==null||mealType.isBlank()||r.getMealType().equals(mealType))).toList();
        int threshold=settings.findById(1).map(SchoolSetting::getAbsenceAlertThreshold).orElse(5);
        List<Map<String,Object>> byStudent=a.stream()
                .collect(Collectors.groupingBy(r->r.getStudent().getId(),LinkedHashMap::new,Collectors.toList()))
                .values().stream().map(records->{
                    Student pupil=records.get(0).getStudent();
                    long present=records.stream().filter(r->r.getStatus().equals("PRESENTE")).count();
                    long absent=records.stream().filter(r->r.getStatus().equals("AUSENTE")).count();
                    return Map.<String,Object>of("studentId",pupil.getId(),
                            "student",pupil.getName(),"classroom",Objects.toString(pupil.getClassroom(),""),
                            "present",present,"absent",absent,
                            "justified",records.stream().filter(r->r.getStatus().equals("JUSTIFICADO")).count(),
                            "percent",(int)(100*present/records.size()),"alert",absent>=threshold);
                }).toList();
        List<MealPlan> periodPlans=plans.findAll().stream().filter(p->!p.getMealDate().isBefore(from)&&!p.getMealDate().isAfter(to)&&(mealType==null||mealType.isBlank()||mealType.equals(p.getMealType()))).toList();
        long prepared=role(session).equals("TEACHER")?0:periodPlans.stream().mapToLong(MealPlan::getPrepared).sum();
        long leftovers=role(session).equals("TEACHER")?0:periodPlans.stream().mapToLong(p->Math.max(0,p.getPrepared()-meals.countByMealDateAndMealType(p.getMealDate(),p.getMealType()))).sum();
        return Map.of("from",from,"to",to,"attendance",byStudent,"meals",m.size(),"mealByType",m.stream().collect(Collectors.groupingBy(MealRecord::getMealType,Collectors.counting())),"absenceThreshold",threshold,"prepared",prepared,"leftovers",leftovers);
    }
    @PostMapping("/export") public ResponseEntity<ByteArrayResource> export(@RequestBody ExportRequest request,HttpSession session)throws Exception{
        String dataset=request.dataset(),format=request.format()==null?"csv":request.format();
        requireRole(session,"ADMIN","TEACHER"); if(dataset==null||!Set.of("students","attendance","meals").contains(dataset))bad("Conjunto inválido"); if(!Set.of("csv","xlsx").contains(format.toLowerCase(Locale.ROOT)))bad("Formato deve ser CSV ou XLSX");
        List<List<String>> data=exportRows(dataset,session,request.from(),request.to(),request.classroom()); byte[] bytes; String type; String filename="educontrol-"+dataset+"."+format;
        if(format.equalsIgnoreCase("csv")){String csv=data.stream().map(row->row.stream().map(this::csv).collect(Collectors.joining(";"))).collect(Collectors.joining("\r\n"));bytes=("\uFEFF"+csv).getBytes(StandardCharsets.UTF_8);type="text/csv;charset=UTF-8";}
        else{try(XSSFWorkbook book=new XSSFWorkbook();ByteArrayOutputStream out=new ByteArrayOutputStream()){var sheet=book.createSheet("Dados");for(int i=0;i<data.size();i++){Row row=sheet.createRow(i);for(int j=0;j<data.get(i).size();j++)row.createCell(j).setCellValue(data.get(i).get(j));}book.write(out);bytes=out.toByteArray();}type="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";}
        audit(session,"EXPORTAR","DADOS",dataset+" / "+format); return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\""+filename+"\"").contentType(MediaType.parseMediaType(type)).body(new ByteArrayResource(bytes));
    }

    @PostMapping(value="/import", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public Map<String,Object> importStudents(@RequestParam("file") MultipartFile file,
            @RequestParam String classroom, HttpSession session) throws IOException {
        requireAdminOrTeacher(session);
        if (file==null||file.isEmpty()) bad("Selecione uma planilha Excel .xlsx");
        String target=Objects.toString(classroom,"").trim();
        if (target.isBlank()) bad("Informe a turma que receberá os alunos");
        boolean classExists=students.findAll().stream().anyMatch(s->target.equalsIgnoreCase(s.getClassroom()))
                || settings.findById(1).map(SchoolSetting::getClassrooms).stream()
                .flatMap(value->Arrays.stream(value.split(","))).map(String::trim).anyMatch(target::equalsIgnoreCase);
        if (!classExists) {
            requireRole(session,"ADMIN");
            SchoolSetting school=settings.findById(1).orElseGet(SchoolSetting::new);
            String current=Objects.toString(school.getClassrooms(),"").trim();
            school.setClassrooms(current.isBlank()?target:current+","+target);
            settings.save(school);
        }
        assertClass(session,target);
        List<Map<String,Object>> rows;
        Set<String> acceptedHeaders = Set.of("nome", "aluno", "turno", "periodo",
                "restricoes alimentares", "restricoes", "alergias");
        try (InputStream input=file.getInputStream()) {
            rows=excelService.extrairLinhas(input, header -> acceptedHeaders.contains(normalize(header)));
        }
        if (rows.isEmpty()) bad("A planilha não possui linhas de alunos");
        if (rows.size()>1000) bad("A planilha pode conter no máximo 1000 alunos por importação");
        Set<List<String>> roster = new HashSet<>();
        students.findAll().stream().filter(student -> target.equals(student.getClassroom()))
                .forEach(student -> roster.add(List.of(normalize(student.getName()), student.getTurn().name())));
        List<Student> imported=new ArrayList<>();
        for (int index=0; index<rows.size(); index++) {
            Map<String,Object> row=rows.get(index);
            Student student=new Student();
            student.setName(cell(row,"nome","aluno"));
            student.setClassroom(target);
            student.setTurn(parsePeriod(cell(row,"turno","periodo"),index+2));
            student.setFoodRestrictions(cell(row,"restricoes alimentares","restricoes","alergias"));
            validateStudent(student);
            if (!roster.add(List.of(normalize(student.getName()), student.getTurn().name())))
                bad("Nome já presente nesta turma e turno na linha "+(index+2)+". Confira os homônimos antes de cadastrar manualmente.");
            student.setActive(true);
            imported.add(student);
        }
        students.saveAll(imported);
        audit(session,"IMPORTAR","ALUNOS",target+" / "+imported.size()+" registros");
        return Map.of("classroom",target,"imported",imported.size());
    }

    private String cell(Map<String,Object> row,String... names) {
        for (String name:names) for (Map.Entry<String,Object> entry:row.entrySet())
            if (normalize(entry.getKey()).equals(normalize(name))) return Objects.toString(entry.getValue(),"").trim();
        return "";
    }
    private String normalize(String value) { return java.text.Normalizer.normalize(Objects.toString(value,"").toLowerCase(Locale.ROOT),java.text.Normalizer.Form.NFD).replaceAll("\\p{M}","").trim(); }
    private Period parsePeriod(String value,int line) { String normalized=normalize(value); if(normalized.equals("morning")||normalized.equals("manha")) return Period.MORNING; if(normalized.equals("afternoon")||normalized.equals("tarde")) return Period.AFTERNOON; bad("Turno inválido na linha "+line+". Use Manhã ou Tarde"); return null; }
    @GetMapping("/users") public List<Map<String,Object>> listUsers(HttpSession s){requireRole(s,"ADMIN");return users.findAll().stream().map(u->Map.<String,Object>of("username",u.getUsername(),"name",u.getDisplayName(),"email",u.getEmail(),"role",u.getRole(),"classrooms",Objects.toString(u.getClassrooms(),""),"active",u.isActive())).toList();}
    @PostMapping("/users") @ResponseStatus(HttpStatus.CREATED) public Map<String,Object> createUser(@RequestBody UserRequest req,HttpSession s){requireRole(s,"ADMIN");validateUser(req,true); if(users.existsById(req.username()))conflict("Usuário já existe");return createAccount(req,s);}
    private Map<String,Object> createAccount(UserRequest req,HttpSession s){UserAccount u=UserAccount.create(req.username(),req.name(),req.email(),req.role(),req.classrooms(),ClinicApiConfiguration.newPasswordHash(req.password()));users.saveAndFlush(u);audit(s,"CRIAR","USUARIO",u.getUsername());return Map.of("username",u.getUsername(),"name",u.getDisplayName());}
    @PutMapping("/users/{username}") public Map<String,Object> updateUser(@PathVariable String username,@RequestBody UserRequest req,HttpSession s){requireRole(s,"ADMIN");UserAccount u=users.findById(username).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));validateUser(req,false);if(u.isActive()&&u.getRole().equals("ADMIN")&&!req.role().equals("ADMIN")&&users.findAll().stream().filter(UserAccount::isActive).filter(a->a.getRole().equals("ADMIN")).count()<=1)conflict("Deve existir ao menos um Administrador ativo");u.setDisplayName(req.name().trim());u.setEmail(req.email().trim());u.setRole(req.role());u.setClassrooms(req.classrooms());if(req.password()!=null&&!req.password().isBlank()){if(req.password().length()<10)bad("A senha deve ter ao menos 10 caracteres");u.setPasswordHash(ClinicApiConfiguration.newPasswordHash(req.password()));}users.saveAndFlush(u);audit(s,"ALTERAR","USUARIO",username);return Map.of("username",username,"name",u.getDisplayName());}
    @PostMapping("/users/{username}/deactivate") public void deactivateUser(@PathVariable String username,HttpSession s){requireRole(s,"ADMIN");UserAccount u=users.findById(username).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));if(u.getRole().equals("ADMIN")&&u.isActive()&&users.findAll().stream().filter(UserAccount::isActive).filter(a->a.getRole().equals("ADMIN")).count()<=1)conflict("Deve existir ao menos um Administrador ativo");u.setActive(false);users.saveAndFlush(u);audit(s,"DESATIVAR","USUARIO",username);if(username.equals(username(s)))s.invalidate();}
    @GetMapping("/settings") public SchoolSetting getSettings(HttpSession s){requireRole(s,"ADMIN");return settings.findById(1).orElseGet(()->settings.save(new SchoolSetting()));}
    @PutMapping("/settings") public SchoolSetting updateSettings(@RequestBody SettingsRequest req,HttpSession s){requireRole(s,"ADMIN");if(req.schoolName()==null||req.schoolName().isBlank()||req.schoolYear()<2000||req.absenceThreshold()<1||req.mealTypes()==null||req.mealTypes().isBlank()||Arrays.stream(req.mealTypes().split(",",-1)).anyMatch(String::isBlank))bad("Revise os campos obrigatórios");SchoolSetting x=settings.findById(1).orElseGet(SchoolSetting::new);x.setSchoolName(req.schoolName().trim());x.setSchoolLogo(Objects.toString(req.schoolLogo(),""));x.setSchoolYear(req.schoolYear());x.setAbsenceAlertThreshold(req.absenceThreshold());x.setClassrooms(Objects.toString(req.classrooms(),""));x.setMealTypes(req.mealTypes());x.setNotificationsEnabled(req.notificationsEnabled());audit(s,"ALTERAR","CONFIGURACAO",req.schoolName());return settings.saveAndFlush(x);}
    @GetMapping("/audit") public List<AuditEvent> auditEvents(HttpSession s){requireRole(s,"ADMIN");return audit.findTop200ByOrderByOccurredAtDesc();}

    private List<List<String>> exportRows(String d,HttpSession s,LocalDate from,LocalDate to,String classroom){List<List<String>> out=new ArrayList<>();if(d.equals("students")){out.add(List.of("Nome","Turma","Turno","Ativo"));for(Student x:students.findAll().stream().filter(a->allowedClass(s,a.getClassroom())).filter(a->classroom==null||classroom.isBlank()||classroom.equals(a.getClassroom())).toList())out.add(List.of(x.getName(),Objects.toString(x.getClassroom(),""),x.getTurn().name(),Boolean.toString(x.isActive())));}else if(d.equals("attendance")){out.add(List.of("Aluno","Turma","Data","Situação","Observação"));attendance.findAll().stream().filter(r->allowedClass(s,r.getCall().getClassroom())).filter(r->classroom==null||classroom.isBlank()||classroom.equals(r.getCall().getClassroom())).filter(r->from==null||!r.getCall().getAttendanceDate().isBefore(from)).filter(r->to==null||!r.getCall().getAttendanceDate().isAfter(to)).forEach(r->out.add(List.of(r.getStudent().getName(),r.getCall().getClassroom(),r.getCall().getAttendanceDate().toString(),r.getStatus(),Objects.toString(r.getObservation(),""))));}else{out.add(List.of("Aluno","Data","Hora","Refeição","Origem","Registrado por"));meals.findAll().stream().filter(m->allowedMealStudent(s,m.getStudent())).filter(m->from==null||!m.getMealDate().isBefore(from)).filter(m->to==null||!m.getMealDate().isAfter(to)).filter(m->classroom==null||classroom.isBlank()||classroom.equals(m.getStudent().getClassroom())).forEach(m->out.add(List.of(m.getStudent().getName(),m.getMealDate().toString(),m.getMealTime().toString(),m.getMealType(),m.getSource(),m.getRecordedBy())));}return out;}
    private String csv(String x){return "\""+x.replace("\"","\"\"")+"\"";}
    private void audit(HttpSession s,String action,String entity,String details){audit.save(new AuditEvent(username(s),action,entity,details));}
    private List<Student> visibleStudents(HttpSession s){return students.findAll().stream().filter(Student::isActive).filter(x->role(s).equals("KITCHEN")||allowedClass(s,x.getClassroom())).toList();}
    private boolean allowedMealStudent(HttpSession s,Student x){return role(s).equals("KITCHEN")||allowedClass(s,x.getClassroom());}
    private boolean allowedClass(HttpSession s,String c){return role(s).equals("ADMIN")||(role(s).equals("TEACHER")&&c!=null&&!c.isBlank()&&Arrays.stream(Objects.toString(s.getAttribute("eduClassrooms"),"").split(",")).map(String::trim).anyMatch(c::equals));}
    private void assertClass(HttpSession s,String c){if(!allowedClass(s,c))deny();}
    private void requireAdminOrTeacher(HttpSession s){requireRole(s,"ADMIN","TEACHER");}
    private void requireRole(HttpSession s,String...roles){if(Arrays.stream(roles).noneMatch(role(s)::equals))deny();}
    private String role(HttpSession s){return Objects.toString(s.getAttribute("eduRole"),"");}
    private String username(HttpSession s){return Objects.toString(s.getAttribute("eduUser"),"");}
    private Student student(UUID id){return students.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Aluno não encontrado"));}
    private void validateStudent(Student s){
        if(s.getName()==null||s.getName().isBlank()||s.getClassroom()==null||s.getClassroom().isBlank()||s.getTurn()==null)bad("Nome, turma e turno são obrigatórios");
        s.setName(s.getName().trim());s.setClassroom(s.getClassroom().trim());
        validateLength(s.getName(),255,"Nome");validateLength(s.getClassroom(),255,"Turma");
        validateLength(s.getFoodRestrictions(),500,"Restrições alimentares");
    }
    private void validateLength(String value,int max,String field){if(value!=null&&value.length()>max)bad(field+" deve ter no máximo "+max+" caracteres");}
    private void validateMealType(String type){if(type==null||type.isBlank())bad("Tipo de refeição é obrigatório");String list=settings.findById(1).map(SchoolSetting::getMealTypes).orElse("LANCHE_MANHA,ALMOCO,LANCHE_TARDE");if(Arrays.stream(list.split(",")).map(String::trim).noneMatch(type::equals))bad("Tipo de refeição inválido");}
    private void validateUser(UserRequest r,boolean passwordRequired){if(r.username()==null||r.username().isBlank()||r.name()==null||r.name().isBlank()||r.email()==null||!r.email().contains("@")||r.role()==null||!ROLES.contains(r.role())||(passwordRequired&&(r.password()==null||r.password().length()<10)))bad("Informe login, nome, e-mail, perfil e senha com ao menos 10 caracteres");}
    private void deny(){throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Seu perfil não tem acesso a esta ação");}
    private void bad(String msg){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,msg);}
    private void conflict(String msg){throw new ResponseStatusException(HttpStatus.CONFLICT,msg);}
    public record AttendanceRequest(String classroom,LocalDate date,List<Row> records){public record Row(UUID studentId,String status,String observation){}}
    public record MealRequest(UUID studentId,LocalDate date,String type,String source){}
    public record MealPlanRequest(LocalDate date,String type,String menu,int prepared){}
    public record UserRequest(String username,String name,String email,String role,String classrooms,String password){}
    public record SettingsRequest(String schoolName,String schoolLogo,int schoolYear,int absenceThreshold,String classrooms,String mealTypes,boolean notificationsEnabled){}
    public record ExportRequest(String dataset,String format,LocalDate from,LocalDate to,String classroom){}
}
