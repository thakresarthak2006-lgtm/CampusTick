
package com.sarthak.aiattendance.controller;

import java.util.Arrays;
import java.util.List;

import com.sarthak.aiattendance.dto.RegistrationFaceOption;
import com.sarthak.aiattendance.entity.Teacher;
import com.sarthak.aiattendance.entity.Student;
import com.sarthak.aiattendance.entity.FaceProfile;
import com.sarthak.aiattendance.entity.VoiceProfile;

import com.sarthak.aiattendance.repository.TeacherRepository;
import com.sarthak.aiattendance.repository.StudentRepository;
import com.sarthak.aiattendance.repository.FaceProfileRepository;
import com.sarthak.aiattendance.repository.VoiceProfileRepository;

import com.sarthak.aiattendance.service.FaceRecognitionService;
import com.sarthak.aiattendance.service.RegistrationFacePreviewService;
import com.sarthak.aiattendance.service.VoiceAiClient;

import jakarta.servlet.http.HttpSession;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class RegistrationController {

    private final TeacherRepository teacherRepository;
    private final StudentRepository studentRepository;
    private final FaceProfileRepository faceProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final FaceRecognitionService faceRecognitionService;
    private final RegistrationFacePreviewService registrationFacePreviewService;
    private final VoiceProfileRepository voiceProfileRepository;
    private final VoiceAiClient voiceAiClient;

    public RegistrationController(
            TeacherRepository teacherRepository,
            StudentRepository studentRepository,
            FaceProfileRepository faceProfileRepository,
            PasswordEncoder passwordEncoder,
            FaceRecognitionService faceRecognitionService,
            RegistrationFacePreviewService registrationFacePreviewService,
            VoiceProfileRepository voiceProfileRepository,
            VoiceAiClient voiceAiClient) {

        this.teacherRepository = teacherRepository;
        this.studentRepository = studentRepository;
        this.faceProfileRepository = faceProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.faceRecognitionService = faceRecognitionService;
        this.registrationFacePreviewService = registrationFacePreviewService;
        this.voiceProfileRepository = voiceProfileRepository;
        this.voiceAiClient = voiceAiClient;
    }

    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    @PostMapping("/register-teacher")
    public String registerTeacher(
            @RequestParam String name,
            @RequestParam String username,
            @RequestParam String password,
            Model model) {

        if (teacherRepository.findByUsername(username).isPresent()) {
            model.addAttribute("error", "Username already exists");
            return "register";
        }

        Teacher teacher = new Teacher();
        teacher.setName(name);
        teacher.setUsername(username);
        teacher.setPassword(passwordEncoder.encode(password));

        teacherRepository.save(teacher);

        return "redirect:/login";
    }

    // STEP 1: Preview detected faces
    @PostMapping("/register-student/face-preview")
    public String previewStudentFaces(
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam(required = false) String faceImage,
            @RequestParam(defaultValue = "false") boolean faceConsent,
            HttpSession session,
            Model model) {

        System.out.println("========== STUDENT REGISTRATION STEP 1 ==========");

        if (studentRepository.findByEmail(email).isPresent()) {
            model.addAttribute("error", "Email already exists");
            return "register";
        }

        if (!faceConsent) {
            model.addAttribute("error", "Please give consent for face registration");
            return "register";
        }

        if (faceImage == null || faceImage.isBlank()) {
            model.addAttribute("error", "Please capture or upload a photo");
            return "register";
        }

        try {
            List<RegistrationFaceOption> faceOptions =
                    registrationFacePreviewService.detectFaces(faceImage);

            if (faceOptions == null || faceOptions.isEmpty()) {
                model.addAttribute("error", "No face detected. Please try another photo.");
                return "register";
            }

            session.setAttribute("pendingStudentName", name);
            session.setAttribute("pendingStudentEmail", email);
            session.setAttribute(
                    "pendingStudentPasswordHash",
                    passwordEncoder.encode(password)
            );
            session.setAttribute("pendingStudentFaceImage", faceImage);
            session.setAttribute("pendingStudentFaceConsent", true);

            session.removeAttribute("pendingStudentFaceNumber");

            model.addAttribute("studentName", name);
            model.addAttribute("faceOptions", faceOptions);

            System.out.println("STEP 1 SUCCESS: Face preview page opened.");

            return "registration-face-selection";

        } catch (Exception e) {
            System.err.println("STEP 1 FAILED: Face preview error.");
            e.printStackTrace();

            model.addAttribute("error", "Face preview failed: " + e.getMessage());
            return "register";
        }
    }

    // STEP 2: Select face and open voice registration page
    @PostMapping("/register-student/select-face")
    public String selectStudentFace(
            @RequestParam int faceNumber,
            HttpSession session,
            Model model) {

        System.out.println("========== STUDENT REGISTRATION STEP 2 ==========");
        System.out.println("DEBUG: Face selection method reached.");
        System.out.println("DEBUG: Selected face number = " + faceNumber);

        String name = (String) session.getAttribute("pendingStudentName");

        String originalImage =
                (String) session.getAttribute("pendingStudentFaceImage");

        Boolean faceConsent =
                (Boolean) session.getAttribute("pendingStudentFaceConsent");

        System.out.println("DEBUG: Student name exists = " + (name != null));
        System.out.println("DEBUG: Original image exists = " + (originalImage != null));
        System.out.println("DEBUG: Face consent = " + faceConsent);

        if (name == null || originalImage == null
                || !Boolean.TRUE.equals(faceConsent)) {

            System.err.println("STEP 2 FAILED: Registration session is missing.");

            return "redirect:/register";
        }

        try {
            System.out.println("DEBUG: Generating detected faces again.");

            var detectedFaces =
                    faceRecognitionService.generateDetectedFaces(originalImage);

            System.out.println(
                    "DEBUG: Total detected faces = " + detectedFaces.size()
            );

            if (faceNumber < 1 || faceNumber > detectedFaces.size()) {

                System.err.println("STEP 2 FAILED: Invalid face number.");

                return showFaceSelection(
                        model,
                        name,
                        originalImage,
                        "Invalid face selection. Please select again."
                );
            }

            session.setAttribute("pendingStudentFaceNumber", faceNumber);

            model.addAttribute("studentName", name);
            model.addAttribute("faceNumber", faceNumber);

            System.out.println("STEP 2 SUCCESS: Opening registration-voice page.");

            return "registration-voice";

        } catch (Exception e) {

            System.err.println("STEP 2 FAILED: Face selection exception.");
            e.printStackTrace();

            return showFaceSelection(
                    model,
                    name,
                    originalImage,
                    "Face selection failed: " + e.getMessage()
            );
        }
    }

    // STEP 3: Final student registration
    @PostMapping("/register-student/confirm")
    @Transactional
    public String confirmStudentRegistration(
            @RequestParam(value = "voiceSample1", required = false)
            MultipartFile voiceSample1,

            @RequestParam(value = "voiceSample2", required = false)
            MultipartFile voiceSample2,

            @RequestParam(value = "voiceConsent", defaultValue = "false")
            boolean voiceConsent,

            @RequestParam int faceNumber,

            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {

        System.out.println("========== STUDENT REGISTRATION STEP 3 ==========");

        String name = (String) session.getAttribute("pendingStudentName");
        String email = (String) session.getAttribute("pendingStudentEmail");

        String passwordHash =
                (String) session.getAttribute("pendingStudentPasswordHash");

        String originalImage =
                (String) session.getAttribute("pendingStudentFaceImage");

        Boolean faceConsent =
                (Boolean) session.getAttribute("pendingStudentFaceConsent");

        Integer selectedFaceNumber =
                (Integer) session.getAttribute("pendingStudentFaceNumber");

        if (name == null || email == null || passwordHash == null
                || originalImage == null
                || !Boolean.TRUE.equals(faceConsent)
                || selectedFaceNumber == null) {

            System.err.println("STEP 3 FAILED: Registration session missing.");

            return "redirect:/register";
        }

        if (faceNumber != selectedFaceNumber) {
            return showVoiceRegistration(
                    model, name, faceNumber,
                    "Face selection mismatch. Please try again."
            );
        }

        if (!voiceConsent) {
            return showVoiceRegistration(
                    model, name, faceNumber,
                    "Voice consent is required."
            );
        }

        if (voiceSample1 == null || voiceSample1.isEmpty()
                || voiceSample2 == null || voiceSample2.isEmpty()) {

            return showVoiceRegistration(
                    model, name, faceNumber,
                    "Please record both voice samples."
            );
        }

        try {
            if (studentRepository.findByEmail(email).isPresent()) {
                return showVoiceRegistration(
                        model, name, faceNumber,
                        "This email is already registered."
                );
            }

            var detectedFaces =
                    faceRecognitionService.generateDetectedFaces(originalImage);

            if (faceNumber < 1 || faceNumber > detectedFaces.size()) {
                return showFaceSelection(
                        model, name, originalImage,
                        "Invalid face selection. Please select again."
                );
            }

            float[] selectedEmbedding =
                    detectedFaces.get(faceNumber - 1).getEmbedding();

            Student student = new Student();
            student.setName(name);
            student.setEmail(email);
            student.setPasswordHash(passwordHash);

            Student savedStudent = studentRepository.save(student);

            System.out.println(
                    "DEBUG: Student saved with ID = " +
                            savedStudent.getStudentId()
            );

            System.out.println("DEBUG: Sending voice samples to Python AI.");

            voiceAiClient.registerVoice(
                    savedStudent.getStudentId(),
                    voiceSample1,
                    voiceSample2
            );

            System.out.println("DEBUG: Python voice registration successful.");

            FaceProfile faceProfile = new FaceProfile();
            faceProfile.setStudent(savedStudent);
            faceProfile.setFaceEmbedding(Arrays.toString(selectedEmbedding));
            faceProfile.setConsentGiven(true);

            faceProfileRepository.save(faceProfile);

            VoiceProfile voiceProfile = new VoiceProfile();
            voiceProfile.setStudent(savedStudent);
            voiceProfile.setConsentGiven(true);

            voiceProfileRepository.save(voiceProfile);

            clearPendingRegistration(session);

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Student registered successfully! Please login."
            );

            System.out.println("STEP 3 SUCCESS: Student registration completed.");

            return "redirect:/login";

        } catch (Exception e) {

            System.err.println("STEP 3 FAILED: Student registration error.");
            e.printStackTrace();

            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();

            return showVoiceRegistration(
                    model, name, faceNumber,
                    "Student registration failed: " + e.getMessage()
            );
        }
    }

    // Reload face selection page
    private String showFaceSelection(
            Model model,
            String name,
            String originalImage,
            String error) {

        model.addAttribute("error", error);
        model.addAttribute("studentName", name);

        try {
            model.addAttribute(
                    "faceOptions",
                    registrationFacePreviewService.detectFaces(originalImage)
            );

            return "registration-face-selection";

        } catch (Exception e) {
            e.printStackTrace();

            model.addAttribute(
                    "error",
                    "Could not reload face selection: " + e.getMessage()
            );

            return "register";
        }
    }

    // Reload voice registration page
    private String showVoiceRegistration(
            Model model,
            String name,
            int faceNumber,
            String error) {

        model.addAttribute("studentName", name);
        model.addAttribute("faceNumber", faceNumber);
        model.addAttribute("error", error);

        return "registration-voice";
    }

    private void clearPendingRegistration(HttpSession session) {
        session.removeAttribute("pendingStudentName");
        session.removeAttribute("pendingStudentEmail");
        session.removeAttribute("pendingStudentPasswordHash");
        session.removeAttribute("pendingStudentFaceImage");
        session.removeAttribute("pendingStudentFaceConsent");
        session.removeAttribute("pendingStudentFaceNumber");
    }
}
