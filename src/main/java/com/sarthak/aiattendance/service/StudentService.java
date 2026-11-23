package com.sarthak.aiattendance.service;

import com.sarthak.aiattendance.entity.Student;
import com.sarthak.aiattendance.repository.StudentRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;

    public StudentService(
            StudentRepository studentRepository,
            PasswordEncoder passwordEncoder) {

        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public Optional<Student> login(String email, String password) {

        Optional<Student> student =
                studentRepository.findByEmail(email);

        if (student.isEmpty()) {
            return Optional.empty();
        }

        Student existingStudent = student.get();
        String storedPassword = existingStudent.getPasswordHash();

        if (storedPassword.startsWith("$2")) {

            if (passwordEncoder.matches(password, storedPassword)) {
                return student;
            }

        } else if (storedPassword.equals(password)) {

            // Upgrade old plain-text password to BCrypt
            existingStudent.setPasswordHash(
                    passwordEncoder.encode(password)
            );

            studentRepository.save(existingStudent);

            return student;
        }

        return Optional.empty();
    }

    public Optional<Student> findById(Long studentId) {
        return studentRepository.findById(studentId);
    }
}