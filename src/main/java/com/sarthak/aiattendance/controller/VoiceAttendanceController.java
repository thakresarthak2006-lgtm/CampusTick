
package com.sarthak.aiattendance.controller;

import com.sarthak.aiattendance.entity.Student;
import com.sarthak.aiattendance.repository.StudentRepository;
import com.sarthak.aiattendance.service.AttendanceService;
import com.sarthak.aiattendance.service.VoiceAiClient;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.client.HttpStatusCodeException;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/voice-attendance")
public class VoiceAttendanceController {

    private final VoiceAiClient voiceAiClient;
    private final AttendanceService attendanceService;
    private final StudentRepository studentRepository;

    public VoiceAttendanceController(
            VoiceAiClient voiceAiClient,
            AttendanceService attendanceService,
            StudentRepository studentRepository
    ) {
        this.voiceAiClient = voiceAiClient;
        this.attendanceService = attendanceService;
        this.studentRepository = studentRepository;
    }

    // IDENTIFY STUDENT ONLY - DO NOT SAVE ATTENDANCE HERE

    @PostMapping(
            value = "/identify",
            consumes = "multipart/form-data"
    )
    public ResponseEntity<Map<String, Object>> identifyStudent(
            @RequestParam Long subjectId,
            @RequestParam("audio") MultipartFile audio,
            HttpSession session
    ) {

        Map<String, Object> response = new LinkedHashMap<>();

        Long teacherId = (Long) session.getAttribute("teacherId");

        if (teacherId == null) {
            response.put("status", "unauthorized");
            response.put("message", "Please login as a teacher.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        if (subjectId == null || subjectId <= 0) {
            response.put("status", "error");
            response.put("message", "Please select a valid subject.");
            return ResponseEntity.badRequest().body(response);
        }

        if (audio == null || audio.isEmpty()) {
            response.put("status", "error");
            response.put("message", "Audio recording is empty.");
            return ResponseEntity.badRequest().body(response);
        }

        try {
            Map aiResult = voiceAiClient.identifyVoiceForAttendance(audio);

            String aiStatus = String.valueOf(aiResult.get("status"));

            response.put("transcript", aiResult.get("transcript"));
            response.put("similarity", aiResult.get("similarity"));

            if ("invalid_command".equalsIgnoreCase(aiStatus)) {
                response.put("status", "invalid_command");
                response.put("message", aiResult.getOrDefault(
                        "message", "Please say Present clearly."
                ));
                return ResponseEntity.ok(response);
            }

            if (!"identified".equalsIgnoreCase(aiStatus)) {
                response.put("status", "unknown_speaker");
                response.put("message", aiResult.getOrDefault(
                        "message", "Student voice could not be recognized."
                ));
                return ResponseEntity.ok(response);
            }

            Object studentIdObject = aiResult.get("student_id");

            if (studentIdObject == null) {
                response.put("status", "unknown_speaker");
                response.put("message", "Student could not be identified.");
                return ResponseEntity.ok(response);
            }

            Long studentId = studentIdObject instanceof Number number
                    ? number.longValue()
                    : Long.parseLong(studentIdObject.toString());

            Student student = studentRepository.findById(studentId)
                    .orElseThrow(() ->
                            new IllegalArgumentException("Student not found.")
                    );

            // IMPORTANT: Attendance is NOT saved here.
            // The student ID will be collected by the browser
            // and saved only when the teacher's session finishes.

            response.put("status", "identified");
            response.put("studentId", studentId);
            response.put("studentName", student.getName());
            response.put("message", student.getName() + " identified successfully.");

            System.out.println("========== STUDENT IDENTIFIED ==========");
            System.out.println("Student: " + student.getName());
            System.out.println("Student ID: " + studentId);
            System.out.println("Attendance: Waiting for session completion");
            System.out.println("========================================");

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            response.put("status", "error");
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);

        } catch (HttpStatusCodeException e) {
            response.put("status", "ai_service_error");
            response.put("message", "Python AI error: " + e.getResponseBodyAsString());
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(response);

        } catch (IOException e) {
            response.put("status", "error");
            response.put("message", "Could not process the recorded audio.");
            return ResponseEntity.internalServerError().body(response);

        } catch (Exception e) {
            e.printStackTrace();
            response.put("status", "error");
            response.put("message", "Something went wrong while identifying the student.");
            return ResponseEntity.internalServerError().body(response);
        }
    }

    // SAVE ALL IDENTIFIED STUDENTS WHEN THE SESSION ENDS

    @PostMapping("/complete-session")
    public ResponseEntity<Map<String, Object>> completeVoiceSession(
            @RequestBody VoiceAttendanceBatchRequest request,
            HttpSession session
    ) {

        Map<String, Object> response = new LinkedHashMap<>();

        Long teacherId = (Long) session.getAttribute("teacherId");

        if (teacherId == null) {
            response.put("status", "unauthorized");
            response.put("message", "Please login as a teacher.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        if (request == null || request.getSubjectId() == null
                || request.getSubjectId() <= 0) {
            response.put("status", "error");
            response.put("message", "Please select a valid subject.");
            return ResponseEntity.badRequest().body(response);
        }

        List<Long> studentIds = request.getStudentIds();

        if (studentIds == null || studentIds.isEmpty()) {
            response.put("status", "empty_session");
            response.put("savedCount", 0);
            response.put("message", "No recognized students were found in this session.");
            return ResponseEntity.ok(response);
        }

        try {
            int savedCount = attendanceService.markVoiceAttendanceBatch(
                    studentIds,
                    request.getSubjectId(),
                    teacherId
            );

            response.put("status", "completed");
            response.put("savedCount", savedCount);
            response.put("identifiedCount", studentIds.size());
            response.put("message", savedCount
                    + " students' attendance saved successfully.");

            System.out.println("========== VOICE SESSION COMPLETED ==========");
            System.out.println("Subject ID: " + request.getSubjectId());
            System.out.println("Identified students: " + studentIds.size());
            System.out.println("Attendance records saved: " + savedCount);
            System.out.println("==============================================");

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            response.put("status", "error");
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);

        } catch (Exception e) {
            e.printStackTrace();
            response.put("status", "error");
            response.put("message", "Could not save voice attendance session.");
            return ResponseEntity.internalServerError().body(response);
        }
    }

    // REQUEST BODY FOR BATCH ATTENDANCE

    public static class VoiceAttendanceBatchRequest {

        private Long subjectId;
        private List<Long> studentIds;

        public Long getSubjectId() {
            return subjectId;
        }

        public void setSubjectId(Long subjectId) {
            this.subjectId = subjectId;
        }

        public List<Long> getStudentIds() {
            return studentIds;
        }

        public void setStudentIds(List<Long> studentIds) {
            this.studentIds = studentIds;
        }
    }
}
