package com.example.educontrol.clinic;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "patients")
public class Patient {
    @Id @GeneratedValue
    private UUID id;
    @Convert(converter = PatientDataConverter.class)
    @Column(nullable = false, length = 512)
    private String name;
    @Convert(converter = PatientDateConverter.class)
    @Column(name = "birth_date", length = 128)
    private LocalDate birthDate;
    @Convert(converter = PatientDataConverter.class)
    @Column(length = 128)
    private String phone;
    @Convert(converter = PatientDataConverter.class)
    @Column(length = 512)
    private String email;
    @Convert(converter = PatientDataConverter.class)
    @Column(length = 1600)
    private String notes;

    protected Patient() {}
    public Patient(String name, LocalDate birthDate, String phone, String email, String notes) {
        this.name = name; this.birthDate = birthDate; this.phone = phone; this.email = email; this.notes = notes;
    }
    public UUID getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public LocalDate getBirthDate() { return birthDate; }
    public void setBirthDate(LocalDate birthDate) { this.birthDate = birthDate; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
