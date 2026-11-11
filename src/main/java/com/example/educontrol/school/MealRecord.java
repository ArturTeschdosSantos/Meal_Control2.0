package com.example.educontrol.school;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import com.example.educontrol.student.Student;
import jakarta.persistence.*;

@Entity
@Table(name="meal_records",uniqueConstraints=@UniqueConstraint(name="uk_meal_student_day_type",columnNames={"student_id","meal_date","meal_type"}))
public class MealRecord {
    @Id @GeneratedValue private UUID id;
    @ManyToOne(optional=false,fetch=FetchType.EAGER) @JoinColumn(name="student_id",nullable=false) private Student student;
    @Column(name="meal_date",nullable=false) private LocalDate mealDate;
    @Column(name="meal_time",nullable=false) private LocalDateTime mealTime;
    @Column(name="meal_type",nullable=false,length=30) private String mealType;
    @Column(nullable=false,length=80) private String recordedBy;
    @Column(nullable=false,length=30) private String source;
    protected MealRecord() {}
    public MealRecord(Student student,LocalDate date,String type,String user,String source){this.student=student;this.mealDate=date;this.mealTime=LocalDateTime.now();this.mealType=type;this.recordedBy=user;this.source=source;}
    public UUID getId(){return id;} public Student getStudent(){return student;} public LocalDate getMealDate(){return mealDate;} public LocalDateTime getMealTime(){return mealTime;} public String getMealType(){return mealType;} public String getRecordedBy(){return recordedBy;} public String getSource(){return source;}
}
