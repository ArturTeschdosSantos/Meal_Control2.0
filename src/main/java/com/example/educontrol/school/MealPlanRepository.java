package com.example.educontrol.school;
import java.time.LocalDate; import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface MealPlanRepository extends JpaRepository<MealPlan,UUID>{ Optional<MealPlan> findByMealDateAndMealType(LocalDate date,String type); }
