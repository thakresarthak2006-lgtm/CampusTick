
package com.sarthak.aiattendance.service;

import com.sarthak.aiattendance.entity.Attendance;
import com.sarthak.aiattendance.entity.Student;
import com.sarthak.aiattendance.entity.Subject;

import com.sarthak.aiattendance.repository.AttendanceRepository;
import com.sarthak.aiattendance.repository.StudentRepository;
import com.sarthak.aiattendance.repository.SubjectRepository;
import com.sarthak.aiattendance.repository.EnrollmentRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final StudentRepository studentRepository;
    private final SubjectRepository subjectRepository;
    private final EnrollmentRepository enrollmentRepository;

    public AttendanceService(
            AttendanceRepository attendanceRepository,
            StudentRepository studentRepository,
            SubjectRepository subjectRepository,
            EnrollmentRepository enrollmentRepository) {

        this.attendanceRepository = attendanceRepository;
        this.studentRepository = studentRepository;
        this.subjectRepository = subjectRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    // COMMON DUPLICATE CHECK

    private boolean isAlreadyMarkedToday(
            Long studentId,
            Long subjectId) {

        LocalDate today = LocalDate.now();

        LocalDateTime start = today.atStartOfDay();
        LocalDateTime end = today.atTime(LocalTime.MAX);

        return attendanceRepository
                .existsByStudentStudentIdAndSubjectSubjectIdAndAttendanceTimeBetween(
                        studentId,
                        subjectId,
                        start,
                        end
                );
    }

    // MANUAL / VOICE ATTENDANCE - SINGLE STUDENT

    @Transactional
    public Attendance markAttendance(
            Long studentId,
            Long subjectId,
            String status,
            String attendanceMethod,
            Long teacherId) {

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Student not found"));

        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Subject not found"));

        if (subject.getTeacher() == null ||
                !subject.getTeacher().getTeacherId().equals(teacherId)) {

            throw new IllegalArgumentException(
                    "You are not authorized to mark attendance for this subject");
        }

        if (!enrollmentRepository
                .existsByStudentStudentIdAndSubjectSubjectId(
                        studentId, subjectId)) {

            throw new IllegalArgumentException(
                    "Student is not enrolled in this subject");
        }

        if (!"Present".equalsIgnoreCase(status)
                && !"Absent".equalsIgnoreCase(status)) {

            throw new IllegalArgumentException(
                    "Invalid attendance status");
        }

        if (isAlreadyMarkedToday(studentId, subjectId)) {
            throw new IllegalArgumentException(
                    "Attendance is already marked for this student in this subject today");
        }

        Attendance attendance = new Attendance();

        attendance.setStudent(student);
        attendance.setSubject(subject);
        attendance.setStatus(status);
        attendance.setAttendanceMethod(attendanceMethod);

        return attendanceRepository.save(attendance);
    }

    // VOICE ATTENDANCE - SAVE COMPLETE SESSION IN ONE TRANSACTION

    @Transactional
    public int markVoiceAttendanceBatch(
            List<Long> studentIds,
            Long subjectId,
            Long teacherId) {

        if (studentIds == null || studentIds.isEmpty()) {
            throw new IllegalArgumentException(
                    "No students were identified in this voice session");
        }

        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Subject not found"));

        if (subject.getTeacher() == null ||
                !subject.getTeacher().getTeacherId().equals(teacherId)) {

            throw new IllegalArgumentException(
                    "You are not authorized to mark attendance for this subject");
        }

        Set<Long> uniqueStudentIds = new LinkedHashSet<>(studentIds);

        int savedCount = 0;

        for (Long studentId : uniqueStudentIds) {

            if (studentId == null || studentId <= 0) {
                throw new IllegalArgumentException("Invalid student ID");
            }

            Student student = studentRepository.findById(studentId)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Student not found: " + studentId));

            if (!enrollmentRepository
                    .existsByStudentStudentIdAndSubjectSubjectId(
                            studentId, subjectId)) {

                throw new IllegalArgumentException(
                        student.getName() + " is not enrolled in this subject");
            }

            // Skip students whose attendance is already marked today.

            if (isAlreadyMarkedToday(studentId, subjectId)) {
                continue;
            }

            Attendance attendance = new Attendance();

            attendance.setStudent(student);
            attendance.setSubject(subject);
            attendance.setStatus("Present");
            attendance.setAttendanceMethod("Voice");

            attendanceRepository.save(attendance);

            savedCount++;
        }

        return savedCount;
    }

    // FACE ATTENDANCE

    @Transactional
    public Attendance markFaceAttendance(
            Long studentId,
            Long subjectId) {

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Student not found"));

        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Subject not found"));

        if (!enrollmentRepository
                .existsByStudentStudentIdAndSubjectSubjectId(
                        studentId, subjectId)) {

            throw new IllegalArgumentException(
                    "You are not enrolled in this subject");
        }

        if (isAlreadyMarkedToday(studentId, subjectId)) {
            throw new IllegalArgumentException(
                    "Your attendance is already marked for today");
        }

        Attendance attendance = new Attendance();

        attendance.setStudent(student);
        attendance.setSubject(subject);
        attendance.setStatus("Present");
        attendance.setAttendanceMethod("Face");

        return attendanceRepository.save(attendance);
    }

    // GROUP PHOTO ATTENDANCE

    @Transactional
    public int markGroupPhotoAttendance(
            List<Long> studentIds,
            Long subjectId,
            Long teacherId) {

        if (studentIds == null || studentIds.isEmpty()) {
            throw new IllegalArgumentException(
                    "Please select at least one student");
        }

        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Subject not found"));

        if (subject.getTeacher() == null ||
                !subject.getTeacher().getTeacherId().equals(teacherId)) {

            throw new IllegalArgumentException(
                    "You are not authorized to mark attendance for this subject");
        }

        Set<Long> uniqueStudentIds = new LinkedHashSet<>(studentIds);

        int savedCount = 0;

        for (Long studentId : uniqueStudentIds) {

            Student student = studentRepository.findById(studentId)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Student not found: " + studentId));

            if (!enrollmentRepository
                    .existsByStudentStudentIdAndSubjectSubjectId(
                            studentId, subjectId)) {

                throw new IllegalArgumentException(
                        student.getName()
                                + " is not enrolled in this subject");
            }

            if (isAlreadyMarkedToday(studentId, subjectId)) {
                continue;
            }

            Attendance attendance = new Attendance();

            attendance.setStudent(student);
            attendance.setSubject(subject);
            attendance.setStatus("Present");
            attendance.setAttendanceMethod("GroupPhoto");

            attendanceRepository.save(attendance);

            savedCount++;
        }

        return savedCount;
    }
}
