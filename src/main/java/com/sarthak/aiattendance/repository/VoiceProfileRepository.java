
package com.sarthak.aiattendance.repository;

import com.sarthak.aiattendance.entity.VoiceProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VoiceProfileRepository
        extends JpaRepository<VoiceProfile, Long> {

    Optional<VoiceProfile> findByStudentStudentId(Long studentId);
}
