package com.example.educontrol.school;
import java.time.LocalDate; import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface MealRecordRepository extends JpaRepository<MealRecord,UUID>{ List<MealRecord> findByMealDateAndMealType(LocalDate date,String type); long countByMealDate(LocalDate date); long countByMealDateAndMealType(LocalDate date,String type); boolean existsByStudentIdAndMealDateAndMealType(UUID studentId,LocalDate date,String type); }
