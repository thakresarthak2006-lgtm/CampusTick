
package com.sarthak.aiattendance.dto;

public class StudentPhotoCount {

    private Long studentId;
    private String studentName;
    private String email;

    private int photosDetected;

    private String status;

    public StudentPhotoCount() {
    }

    public StudentPhotoCount(
            Long studentId,
            String studentName,
            String email,
            int photosDetected,
            String status) {

        this.studentId = studentId;
        this.studentName = studentName;
        this.email = email;
        this.photosDetected = photosDetected;
        this.status = status;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public int getPhotosDetected() {
        return photosDetected;
    }

    public void setPhotosDetected(int photosDetected) {
        this.photosDetected = photosDetected;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
