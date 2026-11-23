package com.sarthak.aiattendance.service;

import com.sarthak.aiattendance.entity.Teacher;
import com.sarthak.aiattendance.repository.TeacherRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class TeacherService {

    private final TeacherRepository teacherRepository;
    private final PasswordEncoder passwordEncoder;

    public TeacherService(
            TeacherRepository teacherRepository,
            PasswordEncoder passwordEncoder) {

        this.teacherRepository = teacherRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public Optional<Teacher> login(String username, String password) {

        Optional<Teacher> teacher =
                teacherRepository.findByUsername(username);

        if (teacher.isEmpty()) {
            return Optional.empty();
        }

        Teacher existingTeacher = teacher.get();
        String storedPassword = existingTeacher.getPassword();

        if (storedPassword.startsWith("$2")) {

            if (passwordEncoder.matches(password, storedPassword)) {
                return teacher;
            }

        } else if (storedPassword.equals(password)) {

            // Upgrade old plain-text password to BCrypt
            existingTeacher.setPassword(
                    passwordEncoder.encode(password)
            );

            teacherRepository.save(existingTeacher);

            return teacher;
        }

        return Optional.empty();
    }
}