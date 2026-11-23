package com.sarthak.aiattendance.repository;

import com.sarthak.aiattendance.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SubjectRepository extends JpaRepository<Subject, Long> {

    Optional<Subject> findByCourseCode(String courseCode);

    List<Subject> findByTeacherTeacherId(Long teacherId);
}