
package com.sarthak.aiattendance.controller;

import com.sarthak.aiattendance.entity.Attendance;
import com.sarthak.aiattendance.entity.Enrollment;
import com.sarthak.aiattendance.repository.AttendanceRepository;
import com.sarthak.aiattendance.repository.EnrollmentRepository;
import com.sarthak.aiattendance.repository.SubjectRepository;
import com.sarthak.aiattendance.service.TeacherService;
import com.sarthak.aiattendance.service.StudentService;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
public class AuthController {

    private final TeacherService teacherService;
    private final StudentService studentService;
    private final EnrollmentRepository enrollmentRepository;
    private final AttendanceRepository attendanceRepository;
    private final SubjectRepository subjectRepository;

    public AuthController(
            TeacherService teacherService,
            StudentService studentService,
            EnrollmentRepository enrollmentRepository,
            AttendanceRepository attendanceRepository,
            SubjectRepository subjectRepository) {

        this.teacherService = teacherService;
        this.studentService = studentService;
        this.enrollmentRepository = enrollmentRepository;
        this.attendanceRepository = attendanceRepository;
        this.subjectRepository = subjectRepository;
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    // TEACHER LOGIN
    @PostMapping("/teacher-login")
    public String teacherLogin(
            @RequestParam String username,
            @RequestParam String password,
            Model model,
            HttpSession session) {

        var teacher = teacherService.login(username, password);

        if (teacher.isPresent()) {

            Long teacherId = teacher.get().getTeacherId();

            session.removeAttribute("studentId");
            session.setAttribute("teacherId", teacherId);
            session.setAttribute("role", "TEACHER");

            // Get only this teacher's subjects
            var subjects =
                    subjectRepository.findByTeacherTeacherId(teacherId);

            long totalSubjects = subjects.size();

            // Get only students enrolled in this teacher's subjects
            List<Enrollment> enrollments =
                    enrollmentRepository.findBySubjectTeacherTeacherId(teacherId);

            // Count unique students, not total enrollments
            long totalStudents = enrollments.stream()
                    .map(e -> e.getStudent().getStudentId())
                    .distinct()
                    .count();

            // Get only attendance for this teacher's subjects
            List<Attendance> attendanceRecords =
                    attendanceRepository.findBySubjectTeacherTeacherId(teacherId);

            long totalAttendance = attendanceRecords.size();

            long presentCount = attendanceRecords.stream()
                    .filter(a -> "Present".equalsIgnoreCase(a.getStatus()))
                    .count();

            model.addAttribute("teacher", teacher.get());
            model.addAttribute("totalStudents", totalStudents);
            model.addAttribute("totalSubjects", totalSubjects);
            model.addAttribute("totalAttendance", totalAttendance);
            model.addAttribute("presentCount", presentCount);

            return "teacher-dashboard";
        }

        model.addAttribute("error", "Invalid username or password");
        return "login";
    }

    // STUDENT LOGIN
    @PostMapping("/student-login")
    public String studentLogin(
            @RequestParam String email,
            @RequestParam String password,
            Model model,
            HttpSession session) {

        var student = studentService.login(email, password);

        if (student.isPresent()) {

            Long studentId = student.get().getStudentId();

            session.removeAttribute("teacherId");
            session.setAttribute("studentId", studentId);
            session.setAttribute("role", "STUDENT");

            List<Enrollment> enrollments =
                    enrollmentRepository.findByStudentStudentId(studentId);

            List<Attendance> attendanceRecords =
                    attendanceRepository.findByStudentStudentId(studentId);

            long totalSubjects = enrollments.size();
            long totalAttendance = attendanceRecords.size();

            long presentCount = attendanceRecords.stream()
                    .filter(a -> "Present".equalsIgnoreCase(a.getStatus()))
                    .count();

            long attendancePercentage = totalAttendance == 0
                    ? 0
                    : Math.round(presentCount * 100.0 / totalAttendance);

            model.addAttribute("student", student.get());
            model.addAttribute("totalSubjects", totalSubjects);
            model.addAttribute("totalAttendance", totalAttendance);
            model.addAttribute("presentCount", presentCount);
            model.addAttribute("attendancePercentage", attendancePercentage);

            return "student-dashboard";
        }

        model.addAttribute("error", "Invalid email or password");
        return "login";
    }

    // LOGOUT
    @GetMapping("/logout")
    public String logout(HttpSession session) {

        session.invalidate();

        return "redirect:/login";
    }
}
