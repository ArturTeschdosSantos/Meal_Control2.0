package com.example.educontrol.school;
import java.time.LocalDate; import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord,UUID>{ List<AttendanceRecord> findByCallIdOrderByStudentNameAsc(UUID callId); boolean existsByStudentIdAndCallAttendanceDateAndStatus(UUID studentId,LocalDate date,String status); }
