
package com.sarthak.aiattendance.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "voice_profiles")
public class VoiceProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long voiceProfileId;

    @OneToOne
    @JoinColumn(name = "student_id", nullable = false, unique = true)
    private Student student;

    @Column(nullable = false)
    private boolean consentGiven;

    private LocalDateTime createdAt;

    public VoiceProfile() {
    }

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public Long getVoiceProfileId() {
        return voiceProfileId;
    }

    public void setVoiceProfileId(Long voiceProfileId) {
        this.voiceProfileId = voiceProfileId;
    }

    public Student getStudent() {
        return student;
    }

    public void setStudent(Student student) {
        this.student = student;
    }

    public boolean isConsentGiven() {
        return consentGiven;
    }

    public void setConsentGiven(boolean consentGiven) {
        this.consentGiven = consentGiven;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
