package com.example.educontrol.clinic;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "appointments", uniqueConstraints = @UniqueConstraint(
        name = "uk_appointment_physician_slot", columnNames = {"physician_id", "appointment_date", "appointment_time"}))
public class Appointment {
    @Id @GeneratedValue
    private UUID id;
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "physician_id", nullable = false)
    private Physician physician;
    @Column(name = "appointment_date", nullable = false)
    private LocalDate appointmentDate;
    @Column(name = "appointment_time", nullable = false)
    private LocalTime appointmentTime;
    @Column(nullable = false, length = 30)
    private String status;
    @Column(length = 500)
    private String notes;

    protected Appointment() {}
    public Appointment(Patient patient, Physician physician, LocalDate date, LocalTime time, String status, String notes) {
        this.patient = patient; this.physician = physician; this.appointmentDate = date;
        this.appointmentTime = time; this.status = status; this.notes = notes;
    }
    public UUID getId() { return id; }
    public Patient getPatient() { return patient; }
    public void setPatient(Patient patient) { this.patient = patient; }
    public Physician getPhysician() { return physician; }
    public void setPhysician(Physician physician) { this.physician = physician; }
    public LocalDate getAppointmentDate() { return appointmentDate; }
    public void setAppointmentDate(LocalDate appointmentDate) { this.appointmentDate = appointmentDate; }
    public LocalTime getAppointmentTime() { return appointmentTime; }
    public void setAppointmentTime(LocalTime appointmentTime) { this.appointmentTime = appointmentTime; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
