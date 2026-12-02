package com.example.educontrol.school;

import java.time.LocalDate;
import java.util.UUID;
import com.example.educontrol.student.Student;
import jakarta.persistence.*;

@Entity
@Table(name = "meal_intake", uniqueConstraints = @UniqueConstraint(
        columnNames = {"student_id", "meal_date", "meal_type"}))
public class MealIntake {
    @Id @GeneratedValue private UUID id;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id") private Student student;
    @Column(name = "meal_date", nullable = false) private LocalDate mealDate;
    @Column(name = "meal_type", nullable = false) private String mealType;
    @Column(nullable = false) private boolean ate;
    @Column(nullable = false) private String recordedBy;

    protected MealIntake() {}

    public MealIntake(Student student, LocalDate date, String type) {
        this.student = student;
        this.mealDate = date;
        this.mealType = type;
    }

    public void record(boolean ate, String username) {
        this.ate = ate;
        this.recordedBy = username;
    }

    public UUID studentId() { return student.getId(); }
    public boolean ate() { return ate; }
}
