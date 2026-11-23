
package com.sarthak.aiattendance.controller;

import com.sarthak.aiattendance.entity.Enrollment;
import com.sarthak.aiattendance.repository.EnrollmentRepository;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class TeacherStudentController {

    private final EnrollmentRepository enrollmentRepository;

    public TeacherStudentController(
            EnrollmentRepository enrollmentRepository) {

        this.enrollmentRepository = enrollmentRepository;
    }

    @GetMapping("/teacher/students")
    public String teacherStudents(
            HttpSession session,
            Model model) {

        Long teacherId =
                (Long) session.getAttribute("teacherId");

        if (teacherId == null) {
            return "redirect:/login";
        }

        List<Enrollment> enrollments =
                enrollmentRepository
                        .findBySubjectTeacherTeacherId(teacherId);

        model.addAttribute("enrollments", enrollments);
        model.addAttribute(
                "totalEnrolledStudents", enrollments.size());

        return "teacher-students";
    }
}
