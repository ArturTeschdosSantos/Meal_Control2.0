package com.example.educontrol.clinic;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Profile("clinic")
@RequestMapping("/api")
public class ClinicController {
    private final PatientRepository patients;
    private final PhysicianRepository physicians;
    private final AppointmentRepository appointments;

    public ClinicController(PatientRepository patients, PhysicianRepository physicians,
            AppointmentRepository appointments) {
        this.patients = patients;
        this.physicians = physicians;
        this.appointments = appointments;
    }

    @GetMapping("/patients")
    public List<Patient> patients(@RequestParam(defaultValue = "") String q) {
        String term = q.trim().toLowerCase(java.util.Locale.ROOT);
        return patients.findAll().stream()
                .filter(patient -> term.isEmpty() || patient.getName().toLowerCase(java.util.Locale.ROOT).contains(term))
                .sorted(java.util.Comparator.comparing(Patient::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @PostMapping("/patients")
    @ResponseStatus(HttpStatus.CREATED)
    public Patient createPatient(@RequestBody PatientRequest body) {
        validateRequired(body.name(), "Nome do paciente");
        validatePatientLengths(body);
        return patients.saveAndFlush(new Patient(clean(body.name()), body.birthDate(), clean(body.phone()),
                clean(body.email()), clean(body.notes())));
    }

    @PutMapping("/patients/{id}")
    public Patient updatePatient(@PathVariable UUID id, @RequestBody PatientRequest body) {
        Patient patient = patient(id);
        validateRequired(body.name(), "Nome do paciente");
        validatePatientLengths(body);
        patient.setName(clean(body.name())); patient.setBirthDate(body.birthDate());
        patient.setPhone(clean(body.phone())); patient.setEmail(clean(body.email())); patient.setNotes(clean(body.notes()));
        return patients.saveAndFlush(patient);
    }

    @DeleteMapping("/patients/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePatient(@PathVariable UUID id) {
        Patient patient = patient(id);
        if (appointments.existsByPatientId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "O paciente possui consultas; exclua ou reprograme as consultas primeiro");
        }
        patients.delete(patient);
    }

    @GetMapping("/physicians")
    public List<Physician> physicians() {
        return physicians.findAll(org.springframework.data.domain.Sort.by("name").ascending());
    }

    @PostMapping("/physicians")
    @ResponseStatus(HttpStatus.CREATED)
    public Physician createPhysician(@RequestBody PhysicianRequest body) {
        validatePhysician(body);
        if (physicians.existsByCrm(clean(body.crm()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "CRM já cadastrado");
        }
        return physicians.saveAndFlush(new Physician(clean(body.name()), clean(body.crm()), clean(body.specialty()),
                clean(body.phone()), clean(body.email())));
    }

    @PutMapping("/physicians/{id}")
    public Physician updatePhysician(@PathVariable UUID id, @RequestBody PhysicianRequest body) {
        Physician physician = physicians.findById(id).orElseThrow(() -> notFound("Médico"));
        validatePhysician(body);
        if (!physician.getCrm().equals(clean(body.crm())) && physicians.existsByCrm(clean(body.crm()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "CRM já cadastrado");
        }
        physician.setName(clean(body.name())); physician.setCrm(clean(body.crm()));
        physician.setSpecialty(clean(body.specialty())); physician.setPhone(clean(body.phone()));
        physician.setEmail(clean(body.email()));
        return physicians.saveAndFlush(physician);
    }

    @DeleteMapping("/physicians/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePhysician(@PathVariable UUID id) {
        Physician physician = physicians.findById(id).orElseThrow(() -> notFound("Médico"));
        if (appointments.existsByPhysicianId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "O médico possui consultas; exclua ou reprograme as consultas primeiro");
        }
        physicians.delete(physician);
    }

    @GetMapping("/appointments")
    public List<Appointment> appointments() {
        return appointments.findAllByOrderByAppointmentDateAscAppointmentTimeAsc();
    }

    @PostMapping("/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    public Appointment createAppointment(@RequestBody AppointmentRequest body) {
        validateAppointment(body);
        Patient patient = patient(body.patientId());
        Physician physician = physicians.findById(body.physicianId()).orElseThrow(() -> notFound("Médico"));
        ensureAvailable(physician, body.date(), body.time(), null);
        return appointments.saveAndFlush(new Appointment(patient, physician, body.date(), body.time(),
                status(body.status()), clean(body.notes())));
    }

    @PutMapping("/appointments/{id}")
    public Appointment updateAppointment(@PathVariable UUID id, @RequestBody AppointmentRequest body) {
        Appointment appointment = appointments.findById(id).orElseThrow(() -> notFound("Consulta"));
        validateAppointment(body);
        Patient patient = patient(body.patientId());
        Physician physician = physicians.findById(body.physicianId()).orElseThrow(() -> notFound("Médico"));
        ensureAvailable(physician, body.date(), body.time(), id);
        appointment.setPatient(patient); appointment.setPhysician(physician);
        appointment.setAppointmentDate(body.date()); appointment.setAppointmentTime(body.time());
        appointment.setStatus(status(body.status())); appointment.setNotes(clean(body.notes()));
        return appointments.saveAndFlush(appointment);
    }

    @DeleteMapping("/appointments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAppointment(@PathVariable UUID id) {
        appointments.delete(appointments.findById(id).orElseThrow(() -> notFound("Consulta")));
    }

    private Patient patient(UUID id) {
        if (id == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Paciente é obrigatório");
        return patients.findById(id).orElseThrow(() -> notFound("Paciente"));
    }

    private void validatePhysician(PhysicianRequest body) {
        validateRequired(body.name(), "Nome do médico");
        validateRequired(body.crm(), "CRM");
        validateRequired(body.specialty(), "Especialidade");
    }

    private void validatePatientLengths(PatientRequest body) {
        validateLength(body.name(), 160, "Nome");
        validateLength(body.phone(), 30, "Telefone");
        validateLength(body.email(), 160, "E-mail");
        validateLength(body.notes(), 500, "Observações");
    }

    private void validateLength(String value, int maximum, String field) {
        if (value != null && value.length() > maximum) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " deve ter no máximo " + maximum + " caracteres");
        }
    }

    private void validateAppointment(AppointmentRequest body) {
        if (body.patientId() == null || body.physicianId() == null || body.date() == null || body.time() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Paciente, médico, data e horário são obrigatórios");
        }
    }

    private void ensureAvailable(Physician physician, LocalDate date, LocalTime time, UUID excludingId) {
        boolean occupied = appointments.existsByPhysicianIdAndAppointmentDateAndAppointmentTime(
                physician.getId(), date, time);
        if (occupied && (excludingId == null || appointments.findAllByOrderByAppointmentDateAscAppointmentTimeAsc()
                .stream().anyMatch(a -> !a.getId().equals(excludingId) && a.getPhysician().getId().equals(physician.getId())
                        && a.getAppointmentDate().equals(date) && a.getAppointmentTime().equals(time)))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "O médico já possui consulta nesse horário");
        }
    }

    private String status(String status) {
        String value = status == null || status.isBlank() ? "AGENDADA" : status.trim().toUpperCase();
        if (!List.of("AGENDADA", "REALIZADA", "CANCELADA").contains(value)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status deve ser AGENDADA, REALIZADA ou CANCELADA");
        }
        return value;
    }

    private void validateRequired(String value, String field) {
        if (value == null || value.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " é obrigatório");
    }

    private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private ResponseStatusException notFound(String entity) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, entity + " não encontrado(a)");
    }

    public record PatientRequest(String name, LocalDate birthDate, String phone, String email, String notes) {}
    public record PhysicianRequest(String name, String crm, String specialty, String phone, String email) {}
    public record AppointmentRequest(UUID patientId, UUID physicianId, LocalDate date, LocalTime time,
            String status, String notes) {}
}
