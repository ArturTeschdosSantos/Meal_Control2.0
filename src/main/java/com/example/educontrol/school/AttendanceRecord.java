package com.example.educontrol.school;

import java.util.UUID;
import com.example.educontrol.student.Student;
import jakarta.persistence.*;

@Entity
@Table(name="attendance_records",uniqueConstraints=@UniqueConstraint(name="uk_presence_call_student",columnNames={"call_id","student_id"}))
public class AttendanceRecord {
    @Id @GeneratedValue private UUID id;
    @ManyToOne(optional=false,fetch=FetchType.EAGER) @JoinColumn(name="call_id",nullable=false) private AttendanceCall call;
    @ManyToOne(optional=false,fetch=FetchType.EAGER) @JoinColumn(name="student_id",nullable=false) private Student student;
    @Column(nullable=false,length=20) private String status;
    @Column(length=500) private String observation;
    protected AttendanceRecord() {}
    public AttendanceRecord(AttendanceCall call,Student student,String status,String observation){this.call=call;this.student=student;this.status=status;this.observation=observation;}
    public UUID getId(){return id;} public AttendanceCall getCall(){return call;} public Student getStudent(){return student;} public String getStatus(){return status;} public String getObservation(){return observation;}
}
