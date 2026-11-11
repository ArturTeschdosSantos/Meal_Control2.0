package com.example.educontrol.school;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name="attendance_calls", uniqueConstraints=@UniqueConstraint(name="uk_call_class_date", columnNames={"classroom","attendance_date"}))
public class AttendanceCall {
    @Id @GeneratedValue private UUID id;
    @Column(nullable=false,length=255) private String classroom;
    @Column(name="attendance_date",nullable=false) private LocalDate attendanceDate;
    @Column(nullable=false,length=80) private String recordedBy;
    @Column(nullable=false) private LocalDateTime updatedAt;
    protected AttendanceCall() {}
    public AttendanceCall(String classroom, LocalDate date, String recordedBy) { this.classroom=classroom; this.attendanceDate=date; this.recordedBy=recordedBy; this.updatedAt=LocalDateTime.now(); }
    public UUID getId(){return id;} public String getClassroom(){return classroom;} public LocalDate getAttendanceDate(){return attendanceDate;} public String getRecordedBy(){return recordedBy;} public LocalDateTime getUpdatedAt(){return updatedAt;}
    public void setRecordedBy(String value){recordedBy=value;} public void setUpdatedAt(LocalDateTime value){updatedAt=value;}
}
