package com.example.educontrol.clinic;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "physicians")
public class Physician {
    @Id @GeneratedValue
    private UUID id;
    @Column(nullable = false, length = 160)
    private String name;
    @Column(nullable = false, unique = true, length = 30)
    private String crm;
    @Column(nullable = false, length = 100)
    private String specialty;
    @Column(length = 30)
    private String phone;
    @Column(length = 160)
    private String email;

    protected Physician() {}
    public Physician(String name, String crm, String specialty, String phone, String email) {
        this.name = name; this.crm = crm; this.specialty = specialty; this.phone = phone; this.email = email;
    }
    public UUID getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCrm() { return crm; }
    public void setCrm(String crm) { this.crm = crm; }
    public String getSpecialty() { return specialty; }
    public void setSpecialty(String specialty) { this.specialty = specialty; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}
