
package com.sarthak.aiattendance.controller;

import com.sarthak.aiattendance.service.SubjectService;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class SubjectController {

    private final SubjectService subjectService;

    public SubjectController(SubjectService subjectService) {
        this.subjectService = subjectService;
    }

    @GetMapping("/subjects")
    public String subjectPage() {
        return "subject";
    }

    @PostMapping("/subjects/create")
    public String createSubject(
            @RequestParam String subjectName,
            @RequestParam String courseCode,
            HttpSession session,
            Model model) {

        Long teacherId = (Long) session.getAttribute("teacherId");

        if (teacherId == null) {
            return "redirect:/login";
        }

        try {
            subjectService.createSubject(
                    subjectName,
                    courseCode,
                    teacherId
            );

            model.addAttribute(
                    "message",
                    "Subject created successfully!"
            );

        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
        }

        return "subject";
    }
}
