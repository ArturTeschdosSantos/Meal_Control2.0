package com.example.educontrol.school;
import java.time.LocalDate; import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AttendanceCallRepository extends JpaRepository<AttendanceCall,UUID>{ Optional<AttendanceCall> findByClassroomAndAttendanceDate(String classroom,LocalDate date); boolean existsByClassroomAndAttendanceDate(String classroom,LocalDate date); }
