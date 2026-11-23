
package com.sarthak.aiattendance.dto;

public class FaceReviewItem {

    private String faceId;
    private int photoNumber;
    private int faceNumber;
    private String faceImageBase64;

    private Long studentId;
    private String studentName;
    private String email;

    private Double similarity;
    private String status;

    public FaceReviewItem() {
    }

    public FaceReviewItem(
            String faceId,
            int photoNumber,
            int faceNumber,
            String faceImageBase64,
            Long studentId,
            String studentName,
            String email,
            Double similarity,
            String status) {

        this.faceId = faceId;
        this.photoNumber = photoNumber;
        this.faceNumber = faceNumber;
        this.faceImageBase64 = faceImageBase64;
        this.studentId = studentId;
        this.studentName = studentName;
        this.email = email;
        this.similarity = similarity;
        this.status = status;
    }

    public String getFaceId() {
        return faceId;
    }

    public void setFaceId(String faceId) {
        this.faceId = faceId;
    }

    public int getPhotoNumber() {
        return photoNumber;
    }

    public void setPhotoNumber(int photoNumber) {
        this.photoNumber = photoNumber;
    }

    public int getFaceNumber() {
        return faceNumber;
    }

    public void setFaceNumber(int faceNumber) {
        this.faceNumber = faceNumber;
    }

    public String getFaceImageBase64() {
        return faceImageBase64;
    }

    public void setFaceImageBase64(String faceImageBase64) {
        this.faceImageBase64 = faceImageBase64;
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

    public Double getSimilarity() {
        return similarity;
    }

    public void setSimilarity(Double similarity) {
        this.similarity = similarity;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
