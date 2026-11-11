package com.example.educontrol.student;

import java.util.UUID;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "students")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Student {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(nullable = false, unique = true, length = 255)
    private String registration;

    @Column(length = 255)
    private String classroom;

    @Enumerated(EnumType.STRING)
    @Column(name = "turn", nullable = false)
    private Period turn;

    private LocalDate birthDate;
    @Column(length = 160)
    private String guardian;
    @Column(length = 40)
    private String contactPhone;
    @Column(length = 500)
    private String foodRestrictions;
    @Column(nullable = false)
    private boolean active = true;
}
