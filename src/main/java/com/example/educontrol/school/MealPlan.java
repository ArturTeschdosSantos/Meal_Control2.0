package com.example.educontrol.school;

import java.time.LocalDate;
import java.util.UUID;
import jakarta.persistence.*;

@Entity
@Table(name="meal_plans",uniqueConstraints=@UniqueConstraint(name="uk_meal_plan_day_type",columnNames={"meal_date","meal_type"}))
public class MealPlan {
    @Id @GeneratedValue private UUID id;
    @Column(name="meal_date",nullable=false) private LocalDate mealDate;
    @Column(name="meal_type",nullable=false,length=30) private String mealType;
    @Column(length=500) private String menu;
    @Column(nullable=false) private int prepared;
    @Column(nullable=false,length=80) private String updatedBy;
    protected MealPlan() {}
    public MealPlan(LocalDate date,String type,String menu,int prepared,String user){this.mealDate=date;this.mealType=type;this.menu=menu;this.prepared=prepared;this.updatedBy=user;}
    public UUID getId(){return id;} public LocalDate getMealDate(){return mealDate;} public String getMealType(){return mealType;} public String getMenu(){return menu;} public int getPrepared(){return prepared;} public String getUpdatedBy(){return updatedBy;}
    public void setMenu(String value){menu=value;} public void setPrepared(int value){prepared=value;} public void setUpdatedBy(String value){updatedBy=value;}
}
