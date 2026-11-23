
package com.sarthak.aiattendance.repository;

import com.sarthak.aiattendance.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.time.LocalDateTime;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    List<Attendance> findByStudentStudentId(Long studentId);

    List<Attendance> findBySubjectSubjectId(Long subjectId);

    List<Attendance> findBySubjectTeacherTeacherId(Long teacherId);

    boolean existsByStudentStudentIdAndSubjectSubjectIdAndAttendanceTimeBetween(
            Long studentId,
            Long subjectId,
            LocalDateTime start,
            LocalDateTime end
    );
}
