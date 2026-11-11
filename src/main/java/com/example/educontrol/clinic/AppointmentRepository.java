package com.example.educontrol.clinic;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {
    List<Appointment> findAllByOrderByAppointmentDateAscAppointmentTimeAsc();
    boolean existsByPatientId(UUID patientId);
    boolean existsByPhysicianId(UUID physicianId);
    boolean existsByPhysicianIdAndAppointmentDateAndAppointmentTime(UUID physicianId,
            java.time.LocalDate date, java.time.LocalTime time);
}
