
package com.sarthak.aiattendance.repository;

import com.sarthak.aiattendance.entity.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    List<Enrollment> findByStudentStudentId(Long studentId);

    List<Enrollment> findBySubjectSubjectId(Long subjectId);

    List<Enrollment> findBySubjectTeacherTeacherId(Long teacherId);

    boolean existsByStudentStudentIdAndSubjectSubjectId(Long studentId, Long subjectId);
}
