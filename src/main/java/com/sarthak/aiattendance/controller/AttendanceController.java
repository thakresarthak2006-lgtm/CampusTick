
package com.sarthak.aiattendance.controller;

import com.sarthak.aiattendance.dto.GroupPhotoResult;
import com.sarthak.aiattendance.entity.Attendance;
import com.sarthak.aiattendance.entity.Enrollment;
import com.sarthak.aiattendance.entity.FaceProfile;
import com.sarthak.aiattendance.entity.Subject;
import com.sarthak.aiattendance.repository.AttendanceRepository;
import com.sarthak.aiattendance.repository.EnrollmentRepository;
import com.sarthak.aiattendance.repository.SubjectRepository;
import com.sarthak.aiattendance.repository.FaceProfileRepository;
import com.sarthak.aiattendance.service.AttendanceService;
import com.sarthak.aiattendance.service.StudentService;
import com.sarthak.aiattendance.service.FaceRecognitionService;
import com.sarthak.aiattendance.service.PhotoRecognitionService;

import jakarta.servlet.http.HttpSession;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.*;

@Controller
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final AttendanceRepository attendanceRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final SubjectRepository subjectRepository;
    private final StudentService studentService;
    private final FaceProfileRepository faceProfileRepository;
    private final FaceRecognitionService faceRecognitionService;
    private final PhotoRecognitionService photoRecognitionService;

    public AttendanceController(
            AttendanceService attendanceService,
            AttendanceRepository attendanceRepository,
            EnrollmentRepository enrollmentRepository,
            SubjectRepository subjectRepository,
            StudentService studentService,
            FaceProfileRepository faceProfileRepository,
            FaceRecognitionService faceRecognitionService,
            PhotoRecognitionService photoRecognitionService) {

        this.attendanceService = attendanceService;
        this.attendanceRepository = attendanceRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.subjectRepository = subjectRepository;
        this.studentService = studentService;
        this.faceProfileRepository = faceProfileRepository;
        this.faceRecognitionService = faceRecognitionService;
        this.photoRecognitionService = photoRecognitionService;
    }

    // TEACHER ATTENDANCE PAGE

    @GetMapping("/attendance")
    public String attendancePage(
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            HttpSession session,
            Model model) {

        Long teacherId = (Long) session.getAttribute("teacherId");

        if (teacherId == null) {
            return "redirect:/login";
        }

        loadTeacherAttendance(
                teacherId, subjectId, fromDate, toDate, model);

        return "attendance";
    }

    // MANUAL / VOICE ATTENDANCE

    @PostMapping("/attendance/mark")
    public String markAttendance(
            @RequestParam Long studentId,
            @RequestParam Long subjectId,
            @RequestParam String status,
            @RequestParam(defaultValue = "Manual") String attendanceMethod,
            HttpSession session,
            Model model) {

        Long teacherId = (Long) session.getAttribute("teacherId");

        if (teacherId == null) {
            return "redirect:/login";
        }

        String method = "Voice".equalsIgnoreCase(attendanceMethod)
                ? "Voice" : "Manual";

        try {

            attendanceService.markAttendance(
                    studentId, subjectId, status, method, teacherId);

            model.addAttribute(
                    "message", "Attendance marked successfully!");

        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
        }

        loadTeacherAttendance(
                teacherId, null, null, null, model);

        return "attendance";
    }

    // LOAD TEACHER ATTENDANCE

    private void loadTeacherAttendance(
            Long teacherId,
            Long subjectId,
            LocalDate fromDate,
            LocalDate toDate,
            Model model) {

        model.addAttribute(
                "subjects",
                subjectRepository.findByTeacherTeacherId(teacherId));

        List<Attendance> records =
                attendanceRepository.findBySubjectTeacherTeacherId(teacherId);

        if (subjectId != null) {
            records = records.stream()
                    .filter(a -> a.getSubject().getSubjectId().equals(subjectId))
                    .toList();
        }

        if (fromDate != null) {
            records = records.stream()
                    .filter(a -> a.getAttendanceTime() != null)
                    .filter(a -> !a.getAttendanceTime().toLocalDate()
                            .isBefore(fromDate))
                    .toList();
        }

        if (toDate != null) {
            records = records.stream()
                    .filter(a -> a.getAttendanceTime() != null)
                    .filter(a -> !a.getAttendanceTime().toLocalDate()
                            .isAfter(toDate))
                    .toList();
        }

        long presentCount = records.stream()
                .filter(a -> "Present".equalsIgnoreCase(a.getStatus()))
                .count();

        long absentCount = records.stream()
                .filter(a -> "Absent".equalsIgnoreCase(a.getStatus()))
                .count();

        model.addAttribute("attendanceRecords", records);
        model.addAttribute("totalAttendance", records.size());
        model.addAttribute("presentCount", presentCount);
        model.addAttribute("absentCount", absentCount);
        model.addAttribute("selectedSubjectId", subjectId);
        model.addAttribute("fromDate", fromDate);
        model.addAttribute("toDate", toDate);
    }

    // STUDENT ATTENDANCE PAGE

    @GetMapping("/student-attendance")
    public String studentAttendance(
            HttpSession session,
            Model model) {

        Long studentId = (Long) session.getAttribute("studentId");

        if (studentId == null) {
            return "redirect:/login";
        }

        var student = studentService.findById(studentId);

        if (student.isEmpty()) {
            session.invalidate();
            return "redirect:/login";
        }

        List<Attendance> attendanceRecords =
                attendanceRepository.findByStudentStudentId(studentId);

        List<Enrollment> enrollments =
                enrollmentRepository.findByStudentStudentId(studentId);

        long totalAttendance = attendanceRecords.size();

        long presentCount = attendanceRecords.stream()
                .filter(a -> "Present".equalsIgnoreCase(a.getStatus()))
                .count();

        long attendancePercentage = totalAttendance == 0
                ? 0
                : Math.round(presentCount * 100.0 / totalAttendance);

        model.addAttribute("student", student.get());
        model.addAttribute("attendanceRecords", attendanceRecords);
        model.addAttribute("enrollments", enrollments);
        model.addAttribute("totalSubjects", enrollments.size());
        model.addAttribute("totalAttendance", totalAttendance);
        model.addAttribute("presentCount", presentCount);
        model.addAttribute("attendancePercentage", attendancePercentage);

        return "student-attendance";
    }

    // STUDENT FACE ATTENDANCE

    @PostMapping("/student/face-attendance")
    public String markFaceAttendance(
            @RequestParam Long subjectId,
            @RequestParam String faceImage,
            HttpSession session,
            Model model) {

        Long studentId = (Long) session.getAttribute("studentId");

        if (studentId == null) {
            return "redirect:/login";
        }

        try {

            FaceProfile profile = faceProfileRepository
                    .findByStudentStudentId(studentId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Face profile not found. Please register your face first."));

            if (!profile.isConsentGiven()) {
                throw new IllegalArgumentException(
                        "Face attendance consent is not available.");
            }

            float[] capturedEmbedding =
                    faceRecognitionService.generateFaceEmbedding(faceImage);

            String savedData = profile.getFaceEmbedding()
                    .replace("[", "")
                    .replace("]", "");

            String[] values = savedData.split(",");
            float[] savedEmbedding = new float[values.length];

            for (int i = 0; i < values.length; i++) {
                savedEmbedding[i] = Float.parseFloat(values[i].trim());
            }

            double similarity =
                    faceRecognitionService.calculateCosineSimilarity(
                            savedEmbedding, capturedEmbedding);

            if (similarity < 0.363) {
                throw new IllegalArgumentException(
                        "Face not matched. Please try again.");
            }

            attendanceService.markFaceAttendance(studentId, subjectId);

            model.addAttribute(
                    "faceMessage",
                    "Face verified! Your attendance is marked Present.");

        } catch (IllegalArgumentException e) {

            model.addAttribute("faceError", e.getMessage());

        } catch (Exception e) {

            model.addAttribute(
                    "faceError",
                    "Face attendance could not be completed. Please try again.");
        }

        return studentAttendance(session, model);
    }

    // GROUP PHOTO PREVIEW

    @PostMapping("/teacher/group-photo/preview")
    public String previewGroupPhotoAttendance(
            @RequestParam("subjectId") Long subjectId,
            @RequestParam("photos") List<MultipartFile> photos,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {

        Long teacherId = (Long) session.getAttribute("teacherId");

        if (teacherId == null) {
            return "redirect:/login";
        }

        clearGroupPhotoPreview(session);

        Subject subject = subjectRepository.findById(subjectId)
                .orElse(null);

        if (subject == null) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", "Selected subject not found.");
            return "redirect:/attendance";
        }

        if (subject.getTeacher() == null
                || !teacherId.equals(subject.getTeacher().getTeacherId())) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "You are not allowed to access this subject.");

            return "redirect:/attendance";
        }

        try {

            GroupPhotoResult result =
                    photoRecognitionService.recognizePhotos(photos);

            List<Enrollment> enrollments =
                    enrollmentRepository.findBySubjectSubjectId(subjectId);

            List<com.sarthak.aiattendance.entity.Student> enrolledStudents =
                    enrollments.stream()
                            .map(Enrollment::getStudent)
                            .filter(Objects::nonNull)
                            .toList();

            List<Long> allowedStudentIds = enrolledStudents.stream()
                    .map(student -> student.getStudentId())
                    .filter(Objects::nonNull)
                    .toList();

            List<Long> detectedStudentIds = result.getStudents()
                    .stream()
                    .filter(student -> student.getPhotosDetected() > 0)
                    .map(student -> student.getStudentId())
                    .filter(Objects::nonNull)
                    .toList();

            List<String> faceIds = result.getFaces()
                    .stream()
                    .map(face -> face.getFaceId())
                    .filter(Objects::nonNull)
                    .toList();

            session.setAttribute(
                    "groupPhotoPreviewStudentIds", detectedStudentIds);

            session.setAttribute(
                    "groupPhotoPreviewSubjectId", subjectId);

            session.setAttribute(
                    "groupPhotoPreviewFaceIds", faceIds);

            session.setAttribute(
                    "groupPhotoPreviewAllowedStudentIds", allowedStudentIds);

            model.addAttribute("result", result);
            model.addAttribute("subject", subject);
            model.addAttribute("subjectId", subjectId);
            model.addAttribute("enrolledStudents", enrolledStudents);

            return "teacher-group-photo-review";

        } catch (IllegalArgumentException e) {

            clearGroupPhotoPreview(session);

            redirectAttributes.addFlashAttribute(
                    "errorMessage", e.getMessage());

            return "redirect:/attendance";
        }
    }

    // CLEAR GROUP PHOTO PREVIEW


    private void clearGroupPhotoPreview(HttpSession session) {

        session.removeAttribute("groupPhotoPreviewStudentIds");
        session.removeAttribute("groupPhotoPreviewSubjectId");
        session.removeAttribute("groupPhotoPreviewFaceIds");
        session.removeAttribute("groupPhotoPreviewAllowedStudentIds");
    }


    // CONFIRM GROUP PHOTO ATTENDANCE - EXISTING CHECKBOX FLOW


    @PostMapping("/teacher/group-photo/confirm")
    public String confirmGroupPhotoAttendance(
            @RequestParam Long subjectId,
            @RequestParam Map<String, String> requestParams,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Long teacherId = (Long) session.getAttribute("teacherId");

        if (teacherId == null) {
            return "redirect:/login";
        }

        try {

            // 1. Get saved preview information from session

            Object previewSubjectObject =
                    session.getAttribute("groupPhotoPreviewSubjectId");

            Object previewFaceIdsObject =
                    session.getAttribute("groupPhotoPreviewFaceIds");

            Object allowedStudentsObject =
                    session.getAttribute("groupPhotoPreviewAllowedStudentIds");

            if (!(previewSubjectObject instanceof Long previewSubjectId)
                    || !(previewFaceIdsObject instanceof List<?> previewFaceIdsRaw)
                    || !(allowedStudentsObject instanceof List<?> allowedStudentsRaw)) {

                throw new IllegalArgumentException(
                        "Preview expired. Please upload the photos again.");
            }

            // 2. Verify subject

            if (!previewSubjectId.equals(subjectId)) {
                throw new IllegalArgumentException(
                        "Invalid subject. Please upload photos again.");
            }

            Subject subject = subjectRepository.findById(subjectId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Subject not found."));

            if (subject.getTeacher() == null
                    || !teacherId.equals(subject.getTeacher().getTeacherId())) {

                throw new IllegalArgumentException(
                        "You are not allowed to access this subject.");
            }

            // 3. Get valid face IDs

            Set<String> expectedFaceIds = new HashSet<>();

            for (Object id : previewFaceIdsRaw) {
                if (id instanceof String faceId) {
                    expectedFaceIds.add(faceId);
                }
            }

            if (expectedFaceIds.isEmpty()) {
                throw new IllegalArgumentException(
                        "No valid faces found in preview.");
            }

            // 4. Get students enrolled in this subject

            Set<Long> allowedStudentIds = new HashSet<>();

            for (Object id : allowedStudentsRaw) {
                if (id instanceof Long studentId) {
                    allowedStudentIds.add(studentId);
                }
            }

            // 5. Read faceAssignments from the HTML form

            String prefix = "faceAssignments[";

            Set<String> submittedFaceIds = new HashSet<>();

            Set<Long> selectedStudentIds = new LinkedHashSet<>();

            for (Map.Entry<String, String> entry
                    : requestParams.entrySet()) {

                String key = entry.getKey();

                if (!key.startsWith(prefix) || !key.endsWith("]")) {
                    continue;
                }

                String faceId = key.substring(
                        prefix.length(), key.length() - 1);

                // Face must belong to this preview

                if (!expectedFaceIds.contains(faceId)) {
                    throw new IllegalArgumentException(
                            "Invalid face selection. Please upload photos again.");
                }

                submittedFaceIds.add(faceId);

                String assignedStudent = entry.getValue();

                // Empty dropdown means leave this face unassigned

                if (assignedStudent == null
                        || assignedStudent.trim().isEmpty()) {
                    continue;
                }

                Long studentId;

                try {
                    studentId = Long.parseLong(assignedStudent.trim());
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(
                            "Invalid student selection.");
                }

                // Student must be enrolled in the selected subject

                if (!allowedStudentIds.contains(studentId)) {
                    throw new IllegalArgumentException(
                            "Selected student is not enrolled in this subject.");
                }

                selectedStudentIds.add(studentId);
            }

            // 6. Make sure every preview face was submitted

            if (!submittedFaceIds.equals(expectedFaceIds)) {
                throw new IllegalArgumentException(
                        "Face review data is incomplete. Please upload photos again.");
            }

            // 7. At least one student must be assigned

            if (selectedStudentIds.isEmpty()) {
                throw new IllegalArgumentException(
                        "Please assign at least one face to a student.");
            }

            // 8. Clear preview to prevent reuse

            clearGroupPhotoPreview(session);

            // 9. Save attendance

            int savedCount = attendanceService.markGroupPhotoAttendance(
                    new ArrayList<>(selectedStudentIds),
                    subjectId,
                    teacherId
            );

            if (savedCount > 0) {

                redirectAttributes.addFlashAttribute(
                        "successMessage",
                        savedCount + " students' attendance marked successfully!");

            } else {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "No new attendance was saved. Attendance may already be marked for today.");
            }

        } catch (IllegalArgumentException e) {

            clearGroupPhotoPreview(session);

            redirectAttributes.addFlashAttribute(
                    "errorMessage", e.getMessage());

        } catch (Exception e) {

            clearGroupPhotoPreview(session);

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Attendance could not be confirmed. Please try again.");
        }

        return "redirect:/attendance";
    }


    // TEACHER REPORTS

    @GetMapping("/teacher/reports")
    public String teacherReports(
            HttpSession session,
            Model model) {

        Long teacherId = (Long) session.getAttribute("teacherId");

        if (teacherId == null) {
            return "redirect:/login";
        }

        List<Attendance> records =
                attendanceRepository.findBySubjectTeacherTeacherId(teacherId);

        Map<Long, StudentAttendanceSummary> studentMap =
                new LinkedHashMap<>();

        Map<Long, SubjectAttendanceSummary> subjectMap =
                new LinkedHashMap<>();

        for (Attendance a : records) {

            Long studentId = a.getStudent().getStudentId();
            Long subjectId = a.getSubject().getSubjectId();

            StudentAttendanceSummary studentSummary =
                    studentMap.computeIfAbsent(studentId,
                            id -> new StudentAttendanceSummary(
                                    a.getStudent().getName(),
                                    a.getStudent().getEmail()));

            studentSummary.addRecord(a.getStatus());

            SubjectAttendanceSummary subjectSummary =
                    subjectMap.computeIfAbsent(subjectId,
                            id -> new SubjectAttendanceSummary(
                                    a.getSubject().getSubjectName(),
                                    a.getSubject().getCourseCode()));

            subjectSummary.addRecord(a.getStatus());
        }

        model.addAttribute(
                "studentReports", new ArrayList<>(studentMap.values()));

        model.addAttribute(
                "subjectReports", new ArrayList<>(subjectMap.values()));

        model.addAttribute("totalRecords", records.size());

        model.addAttribute(
                "totalPresent",
                records.stream()
                        .filter(a -> "Present".equalsIgnoreCase(a.getStatus()))
                        .count());

        model.addAttribute(
                "totalAbsent",
                records.stream()
                        .filter(a -> "Absent".equalsIgnoreCase(a.getStatus()))
                        .count());

        return "teacher-reports";
    }

    // STUDENT REPORT SUMMARY

    public static class StudentAttendanceSummary {

        private final String studentName;
        private final String email;
        private long total;
        private long present;
        private long absent;

        public StudentAttendanceSummary(String studentName, String email) {
            this.studentName = studentName;
            this.email = email;
        }

        public void addRecord(String status) {
            total++;

            if ("Present".equalsIgnoreCase(status)) {
                present++;
            } else if ("Absent".equalsIgnoreCase(status)) {
                absent++;
            }
        }

        public String getStudentName() { return studentName; }
        public String getEmail() { return email; }
        public long getTotal() { return total; }
        public long getPresent() { return present; }
        public long getAbsent() { return absent; }

        public long getPercentage() {
            return total == 0 ? 0 : Math.round(present * 100.0 / total);
        }
    }

    // SUBJECT REPORT SUMMARY

    public static class SubjectAttendanceSummary {

        private final String subjectName;
        private final String courseCode;
        private long total;
        private long present;
        private long absent;

        public SubjectAttendanceSummary(
                String subjectName, String courseCode) {
            this.subjectName = subjectName;
            this.courseCode = courseCode;
        }

        public void addRecord(String status) {
            total++;

            if ("Present".equalsIgnoreCase(status)) {
                present++;
            } else if ("Absent".equalsIgnoreCase(status)) {
                absent++;
            }
        }

        public String getSubjectName() { return subjectName; }
        public String getCourseCode() { return courseCode; }
        public long getTotal() { return total; }
        public long getPresent() { return present; }
        public long getAbsent() { return absent; }

        public long getPercentage() {
            return total == 0 ? 0 : Math.round(present * 100.0 / total);
        }
    }
}
