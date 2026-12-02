package com.example.educontrol.repositories;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.educontrol.student.Student;

public interface StudentRepository extends JpaRepository<Student, UUID> {
    java.util.List<Student> findByClassroomAndActiveTrueOrderByNameAscIdAsc(String classroom);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select s from Student s where s.id = :id")
    java.util.Optional<Student> lockStudent(UUID id);
}