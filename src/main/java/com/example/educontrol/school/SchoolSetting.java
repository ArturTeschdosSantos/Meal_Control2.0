package com.example.educontrol.school;
import jakarta.persistence.*;
@Entity @Table(name="school_settings")
public class SchoolSetting {
 @Id private Integer id=1;
 @Column(nullable=false,length=160) private String schoolName="Escola Municipal EduControl";
 @Column(length=500) private String schoolLogo="";
 @Column(nullable=false) private int schoolYear=2026;
 @Column(nullable=false) private int absenceAlertThreshold=5;
 @Column(length=1000) private String classrooms="A1,B1";
 @Column(length=500) private String mealTypes="LANCHE_MANHA,ALMOCO,LANCHE_TARDE";
 @Column(nullable=false) private boolean notificationsEnabled=true;
 public SchoolSetting(){}
 public Integer getId(){return id;} public String getSchoolName(){return schoolName;} public String getSchoolLogo(){return schoolLogo;} public int getSchoolYear(){return schoolYear;} public int getAbsenceAlertThreshold(){return absenceAlertThreshold;} public String getClassrooms(){return classrooms;} public String getMealTypes(){return mealTypes;} public boolean isNotificationsEnabled(){return notificationsEnabled;}
 public void setSchoolName(String v){schoolName=v;} public void setSchoolLogo(String v){schoolLogo=v;} public void setSchoolYear(int v){schoolYear=v;} public void setAbsenceAlertThreshold(int v){absenceAlertThreshold=v;} public void setClassrooms(String v){classrooms=v;} public void setMealTypes(String v){mealTypes=v;} public void setNotificationsEnabled(boolean v){notificationsEnabled=v;}
}
