package com.example.educontrol.school;

import java.time.LocalDate;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MealIntakeRepository extends JpaRepository<MealIntake, UUID> {
    Optional<MealIntake> findByStudentIdAndMealDateAndMealType(UUID id, LocalDate date, String type);
    List<MealIntake> findByStudentClassroomAndMealDateAndMealType(String classroom, LocalDate date, String type);
}
