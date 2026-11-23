
package com.sarthak.aiattendance.service;

import com.sarthak.aiattendance.entity.Enrollment;
import com.sarthak.aiattendance.entity.Student;
import com.sarthak.aiattendance.entity.Subject;

import com.sarthak.aiattendance.repository.EnrollmentRepository;
import com.sarthak.aiattendance.repository.StudentRepository;
import com.sarthak.aiattendance.repository.SubjectRepository;

import org.springframework.stereotype.Service;

@Service
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final SubjectRepository subjectRepository;

    public EnrollmentService(
            EnrollmentRepository enrollmentRepository,
            StudentRepository studentRepository,
            SubjectRepository subjectRepository) {

        this.enrollmentRepository = enrollmentRepository;
        this.studentRepository = studentRepository;
        this.subjectRepository = subjectRepository;
    }

    // Student enrollment
    public Enrollment enrollStudent(Long studentId, String courseCode) {

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Student not found"));

        Subject subject = subjectRepository.findByCourseCode(courseCode)
                .orElseThrow(() ->
                        new IllegalArgumentException("Invalid course code"));

        checkDuplicateEnrollment(studentId, subject);

        Enrollment enrollment = new Enrollment();
        enrollment.setStudent(student);
        enrollment.setSubject(subject);

        return enrollmentRepository.save(enrollment);
    }

    // Teacher enrollment
    public Enrollment enrollStudentByTeacher(
            Long studentId,
            String courseCode,
            Long teacherId) {

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Student not found"));

        Subject subject = subjectRepository.findByCourseCode(courseCode)
                .orElseThrow(() ->
                        new IllegalArgumentException("Invalid course code"));

        // Check subject ownership
        if (subject.getTeacher() == null ||
                !subject.getTeacher().getTeacherId().equals(teacherId)) {

            throw new IllegalArgumentException(
                    "You can only enroll students in your own subjects");
        }

        checkDuplicateEnrollment(studentId, subject);

        Enrollment enrollment = new Enrollment();
        enrollment.setStudent(student);
        enrollment.setSubject(subject);

        return enrollmentRepository.save(enrollment);
    }

    // Duplicate enrollment check
    private void checkDuplicateEnrollment(
            Long studentId,
            Subject subject) {

        boolean alreadyEnrolled =
                enrollmentRepository.existsByStudentStudentIdAndSubjectSubjectId(
                        studentId,
                        subject.getSubjectId());

        if (alreadyEnrolled) {
            throw new IllegalArgumentException(
                    "Student is already enrolled in this subject");
        }
    }
}
