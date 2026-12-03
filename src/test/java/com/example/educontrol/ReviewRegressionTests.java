package com.example.educontrol;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReviewRegressionTests {
    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;

    @Test
    void sampleWorkbookImportsIntoChosenClassAndRejectsDuplicates() throws Exception {
        var teacher = login("professor");
        try (var stream = getClass().getResourceAsStream("/static/Alunos_Ficticios_Teste.xlsx")) {
            var file = new org.springframework.mock.web.MockMultipartFile("file", "alunos.xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", stream);
            java.util.function.Function<String, org.springframework.test.web.servlet.RequestBuilder> upload = classroom ->
                    multipart("/api/import").file(file).param("classroom", classroom).session(teacher)
                            .header("X-CSRF-TOKEN", teacher.getAttribute("csrfToken"));
            mvc.perform(upload.apply("Turma sem vínculo")).andExpect(status().isForbidden());
            mvc.perform(upload.apply("a1")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.classroom").value("A1")).andExpect(jsonPath("$.imported").value(6));
            mvc.perform(upload.apply("A1")).andExpect(status().isBadRequest());
            mvc.perform(get("/api/students").session(teacher).param("classroom","A1").param("q","Teste Aurora"))
                    .andExpect(jsonPath("$.length()").value(1));
            var admin = login("admin");
            mvc.perform(multipart("/api/import").file(file).param("classroom","Turma Exemplo")
                    .session(admin).header("X-CSRF-TOKEN", admin.getAttribute("csrfToken")))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.classroom").value("Turma Exemplo"));
        }
    }

    @Test
    void deactivationRevokesAnExistingSession() throws Exception {
        MockHttpSession teacher = login("professor");
        MockHttpSession admin = login("admin");
        write(post("/api/users/professor/deactivate"), admin, "{}").andExpect(status().isOk());
        mvc.perform(get("/api/dashboard").session(teacher)).andExpect(status().isUnauthorized());
        assertTrue(teacher.isInvalid());
    }

    @Test
    void roleAndClassroomChangesApplyToAnExistingSession() throws Exception {
        MockHttpSession teacher = login("professor");
        MockHttpSession admin = login("admin");
        write(put("/api/users/professor"), admin, """
                {"username":"professor","name":"Professora Ana","email":"professor@educontrol.local",
                 "role":"TEACHER","classrooms":"B1"}
                """).andExpect(status().isOk());
        mvc.perform(get("/api/attendance").session(teacher)
                .param("classroom", "A1").param("date", LocalDate.now().toString()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/attendance").session(teacher)
                .param("classroom", "B1").param("date", LocalDate.now().toString()))
                .andExpect(status().isOk());
        write(put("/api/users/professor"), admin, """
                {"username":"professor","name":"Equipe Cozinha","email":"professor@educontrol.local",
                 "role":"KITCHEN","classrooms":""}
                """).andExpect(status().isOk());
        mvc.perform(get("/api/students").session(teacher)).andExpect(status().isForbidden());
        mvc.perform(get("/api/auth/me").session(teacher)).andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("KITCHEN"))
                .andExpect(jsonPath("$.name").value("Equipe Cozinha"));
    }

    @Test
    void demotedAdministratorLosesAdministrativeAccess() throws Exception {
        MockHttpSession admin = login("admin");
        write(post("/api/users"), admin, """
                {"username":"second-admin","name":"Admin Dois","email":"second@educontrol.local",
                 "role":"ADMIN","classrooms":"","password":"EduControl@2026"}
                """).andExpect(status().isCreated());
        MockHttpSession secondAdmin = login("second-admin");
        write(put("/api/users/admin"), secondAdmin, """
                {"username":"admin","name":"Ex Admin","email":"admin@educontrol.local",
                 "role":"TEACHER","classrooms":"A1"}
                """).andExpect(status().isOk());
        mvc.perform(get("/api/users").session(admin)).andExpect(status().isForbidden());
    }

    @Test
    void attendanceTotalsUseSavedStatusesIncludingOmittedStudents() throws Exception {
        MockHttpSession admin = login("admin");
        String present = createStudent(admin, "Presente", "COUNT");
        String absent = createStudent(admin, "Ausente", "COUNT");
        String justified = createStudent(admin, "Justificado", "COUNT");
        createStudent(admin, "Não enviado", "COUNT");
        write(put("/api/attendance"), admin, """
                {"classroom":"COUNT","date":"2026-10-01","records":[
                  {"studentId":"%s","status":"presente"},
                  {"studentId":"%s","status":"AUSENTE"},
                  {"studentId":"%s","status":"JUSTIFICADO"}]}
                """.formatted(present, absent, justified))
                .andExpect(status().isOk()).andExpect(jsonPath("$.present").value(1))
                .andExpect(jsonPath("$.absent").value(2));
        mvc.perform(get("/api/reports").session(admin).param("from", "2026-10-01")
                .param("to", "2026-10-01").param("classroom", "COUNT"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.attendance.length()").value(4));
        write(put("/api/attendance"), admin, """
                {"classroom":"COUNT","date":"2026-10-01","records":[
                  {"studentId":"%s","status":"AUSENTE"},
                  {"studentId":"%s","status":"AUSENTE"},
                  {"studentId":"%s","status":"AUSENTE"}]}
                """.formatted(present, absent, justified))
                .andExpect(status().isOk()).andExpect(jsonPath("$.present").value(0))
                .andExpect(jsonPath("$.absent").value(4));
    }

    @Test
    void mealReportRespectsClassroomAndStudentFilters() throws Exception {
        MockHttpSession admin = login("admin");
        String first = createStudent(admin, "Aluno Um", "REPORT-A");
        String second = createStudent(admin, "Aluno Dois", "REPORT-B");
        markPresentAndServe(admin, first, "REPORT-A");
        markPresentAndServe(admin, second, "REPORT-B");
        mvc.perform(get("/api/reports").session(admin).param("from", "2026-10-02")
                .param("to", "2026-10-02").param("classroom", "REPORT-A"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.meals").value(1))
                .andExpect(jsonPath("$.mealByType.ALMOCO").value(1));
        mvc.perform(get("/api/reports").session(admin).param("from", "2026-10-02")
                .param("to", "2026-10-02").param("classroom", "REPORT-A").param("student", second))
                .andExpect(status().isOk()).andExpect(jsonPath("$.meals").value(0));
    }

    @Test
    void studentsWithTheSameNameHaveSeparateAttendanceReports() throws Exception {
        MockHttpSession admin = login("admin");
        String first = createStudent(admin, "Ana | Silva", "NAMES");
        String second = createStudent(admin, "Ana | Silva", "NAMES");
        write(put("/api/attendance"), admin, """
                {"classroom":"NAMES","date":"2026-10-03","records":[
                  {"studentId":"%s","status":"PRESENTE"},
                  {"studentId":"%s","status":"AUSENTE"}]}
                """.formatted(first, second)).andExpect(status().isOk());
        mvc.perform(get("/api/reports").session(admin).param("from", "2026-10-03")
                .param("to", "2026-10-03").param("classroom", "NAMES"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.attendance.length()").value(2))
                .andExpect(jsonPath("$.attendance[*].studentId", hasItem(first)))
                .andExpect(jsonPath("$.attendance[*].studentId", hasItem(second)))
                .andExpect(jsonPath("$.attendance[0].student").value("Ana | Silva"))
                .andExpect(jsonPath("$.attendance[*].percent", hasItem(0)))
                .andExpect(jsonPath("$.attendance[*].percent", hasItem(100)));
    }

    @Test
    void rosterUsesInternalIdsAndQuickLookupRejectsAmbiguousNames() throws Exception {
        MockHttpSession teacher = login("professor");
        String body = """
                {"name":"  Aluno Normalizado  ","registration":"obsolete","cpf":"ignored","guardian":"ignored",
                 "classroom":" A1 ","turn":"MORNING"}
                """;
        String response = write(post("/api/students"), teacher, body).andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Aluno Normalizado"))
                .andExpect(jsonPath("$.registration").doesNotExist())
                .andExpect(jsonPath("$.guardian").doesNotExist())
                .andExpect(jsonPath("$.cpf").doesNotExist())
                .andExpect(jsonPath("$.classroom").value("A1"))
                .andReturn().getResponse().getContentAsString();
        String id = json.readTree(response).get("id").asString();
        mvc.perform(get("/api/attendance").session(teacher).param("classroom", "A1")
                .param("date", LocalDate.now().toString())).andExpect(status().isOk())
                .andExpect(jsonPath("$.students[*].student.id", hasItem(id)));
        String other = createStudent(teacher, "Outro Aluno", "A1");
        write(put("/api/students/{id}", other), teacher, body).andExpect(status().isOk());
        mvc.perform(get("/api/quick-student").session(login("admin")).param("q", "Aluno Normalizado"))
                .andExpect(status().isConflict());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            PUT | /api/settings | {"schoolYear":2026,"absenceThreshold":5,"mealTypes":"ALMOCO"}
            PUT | /api/settings | {"schoolName":"Escola","schoolYear":2026,"absenceThreshold":5}
            PUT | /api/meals/plan | {"date":"2026-10-01","prepared":1}
            PUT | /api/meals/plan | {"type":"ALMOCO","prepared":1}
            POST | /api/export | {}
            POST | /api/users | {"username":"user","name":"Nome","email":"nome@example.com","password":"EduControl@2026"}
            PUT | /api/attendance | {"classroom":"A1","date":"2026-10-01","records":[{"studentId":"40000000-0000-0000-0000-000000000001"}]}
            PUT | /api/attendance | {"classroom":"A1","date":"2026-10-01","records":[null]}
            PUT | /api/attendance | {"classroom":"A1","date":"2026-10-01","records":[{"status":"PRESENTE"}]}
            """)
    void missingRequiredFieldsReturnBadRequest(String method, String path, String body) throws Exception {
        write(method.equals("PUT") ? put(path) : post(path), login("admin"), body)
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "{\"status\":\"PRESENTE\"}",
            "{\"studentId\":\"40000000-0000-0000-0000-000000000002\",\"status\":\"PRESENTE\"}",
            "{\"studentId\":\"40000000-0000-0000-0000-000000000001\",\"status\":\"INVALIDO\"}",
            "{\"studentId\":\"40000000-0000-0000-0000-000000000001\",\"status\":\"PRESENTE\"},"
                    + "{\"studentId\":\"40000000-0000-0000-0000-000000000001\",\"status\":\"AUSENTE\"}"})
    void invalidAttendanceDoesNotReplaceTheSavedCall(String records) throws Exception {
        MockHttpSession admin = login("admin");
        write(put("/api/attendance"), admin, """
                {"classroom":"A1","date":"2026-10-04","records":[
                  {"studentId":"40000000-0000-0000-0000-000000000001","status":"PRESENTE"}]}
                """).andExpect(status().isOk());
        write(put("/api/attendance"), admin, """
                {"classroom":"A1","date":"2026-10-04","records":[%s]}
                """.formatted(records)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/attendance").session(admin).param("classroom", "A1").param("date", "2026-10-04"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.students[?(@.student.id == '40000000-0000-0000-0000-000000000001')].status", hasItem("PRESENTE")));
    }

    @Test
    void oversizedStudentFieldsAreRejectedBeforeSaving() throws Exception {
        MockHttpSession admin = login("admin");
        String body = json.writeValueAsString(Map.of("name", "a".repeat(256),
                "classroom", "A1", "turn", "MORNING"));
        write(post("/api/students"), admin, body).andExpect(status().isBadRequest());
        mvc.perform(get("/api/students").session(admin).param("q", "LONG-001"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void teacherCanSaveAndCorrectIntakeOnlyForAssignedStudents() throws Exception {
        MockHttpSession teacher = login("professor");
        String id = createStudent(teacher, "Teste de consumo", "A1");
        String body = """
                {"classroom":"A1","date":"2026-11-27","type":"ALMOCO","ate":false}
                """;
        var roster = get("/api/meal-intake").session(teacher).param("date","2026-11-27")
                .param("type","ALMOCO").param("classroom","A1");
        mvc.perform(roster).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == '" + id + "')].ate", hasItem(org.hamcrest.Matchers.nullValue())));
        write(put("/api/meal-intake/{id}",id),teacher,body).andExpect(status().isNoContent());
        mvc.perform(roster).andExpect(jsonPath("$[?(@.id == '" + id + "')].ate", hasItem(false)));
        write(put("/api/meal-intake/{id}",id),teacher,body.replace("false","true")).andExpect(status().isNoContent());
        mvc.perform(roster).andExpect(jsonPath("$[?(@.id == '" + id + "')].ate", hasItem(true)));
        String other = createStudent(login("admin"), "Outra turma", "ZZ");
        write(put("/api/meal-intake/{id}",other),teacher,body).andExpect(status().isForbidden());
        write(put("/api/meal-intake/{id}",id),login("merendeira"),body).andExpect(status().isForbidden());
    }

    private String createStudent(MockHttpSession session, String name, String classroom) throws Exception {
        String body = json.writeValueAsString(Map.of("name", name, "registration", UUID.randomUUID().toString(),
                "classroom", classroom, "turn", "MORNING"));
        String response = write(post("/api/students"), session, body).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("id").asString();
    }

    private void markPresentAndServe(MockHttpSession session, String student, String classroom) throws Exception {
        write(put("/api/attendance"), session, """
                {"classroom":"%s","date":"2026-10-02","records":[{"studentId":"%s","status":"PRESENTE"}]}
                """.formatted(classroom, student)).andExpect(status().isOk());
        write(post("/api/meals"), session, """
                {"studentId":"%s","date":"2026-10-02","type":"ALMOCO"}
                """.formatted(student)).andExpect(status().isCreated());
    }

    private ResultActions write(MockHttpServletRequestBuilder request, MockHttpSession session, String body) throws Exception {
        return mvc.perform(request.session(session).header("X-CSRF-TOKEN", session.getAttribute("csrfToken"))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private MockHttpSession login(String username) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("username", username, "password", "EduControl@2026"))))
                .andExpect(status().isOk()).andReturn().getRequest().getSession(false);
    }
}
