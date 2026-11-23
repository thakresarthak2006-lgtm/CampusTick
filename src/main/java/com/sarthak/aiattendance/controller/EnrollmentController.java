
package com.sarthak.aiattendance.controller;

import com.sarthak.aiattendance.entity.Subject;
import com.sarthak.aiattendance.repository.StudentRepository;
import com.sarthak.aiattendance.repository.SubjectRepository;
import com.sarthak.aiattendance.service.EnrollmentService;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
public class EnrollmentController {

    private final EnrollmentService enrollmentService;
    private final StudentRepository studentRepository;
    private final SubjectRepository subjectRepository;

    public EnrollmentController(
            EnrollmentService enrollmentService,
            StudentRepository studentRepository,
            SubjectRepository subjectRepository) {

        this.enrollmentService = enrollmentService;
        this.studentRepository = studentRepository;
        this.subjectRepository = subjectRepository;
    }

    // STUDENT ENROLLMENT PAGE
    @GetMapping("/enroll")
    public String enrollmentPage() {
        return "enrollment";
    }

    // STUDENT ENROLLMENT
    @PostMapping("/enroll")
    public String enroll(
            @RequestParam String courseCode,
            HttpSession session,
            Model model) {

        Long studentId = (Long) session.getAttribute("studentId");

        if (studentId == null) {
            return "redirect:/login";
        }

        try {
            enrollmentService.enrollStudent(studentId, courseCode);

            model.addAttribute(
                    "message",
                    "Successfully enrolled in the subject!");

        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
        }

        return "enrollment";
    }

    // TEACHER ENROLLMENT PAGE
    @GetMapping("/teacher/enrollment")
    public String teacherEnrollmentPage(
            HttpSession session,
            Model model) {

        Long teacherId = (Long) session.getAttribute("teacherId");

        if (teacherId == null) {
            return "redirect:/login";
        }

        List<Subject> subjects =
                subjectRepository.findByTeacherTeacherId(teacherId);

        model.addAttribute("subjects", subjects);

        return "teacher-enrollment";
    }

    // TEACHER ENROLLS STUDENT
    @PostMapping("/teacher/enrollment")
    public String teacherEnrollStudent(
            @RequestParam String studentEmail,
            @RequestParam String courseCode,
            HttpSession session,
            Model model) {

        Long teacherId = (Long) session.getAttribute("teacherId");

        if (teacherId == null) {
            return "redirect:/login";
        }

        try {

            var student = studentRepository.findByEmail(studentEmail);

            if (student.isEmpty()) {
                throw new IllegalArgumentException(
                        "No student found with this email");
            }

            enrollmentService.enrollStudentByTeacher(
                    student.get().getStudentId(),
                    courseCode,
                    teacherId
            );

            model.addAttribute(
                    "message",
                    "Student enrolled successfully!");

        } catch (IllegalArgumentException e) {

            model.addAttribute("error", e.getMessage());
        }

        model.addAttribute(
                "subjects",
                subjectRepository.findByTeacherTeacherId(teacherId)
        );

        return "teacher-enrollment";
    }
}
