
package com.sarthak.aiattendance.repository;

import com.sarthak.aiattendance.entity.FaceProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FaceProfileRepository
        extends JpaRepository<FaceProfile, Long> {

    Optional<FaceProfile> findByStudentStudentId(Long studentId);
}
