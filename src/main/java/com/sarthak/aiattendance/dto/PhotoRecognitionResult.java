package com.sarthak.aiattendance.dto;

public class PhotoRecognitionResult {

    private Long studentId;
    private String studentName;
    private double similarity;
    private String status;

    public PhotoRecognitionResult() {
    }

    public PhotoRecognitionResult(
            Long studentId,
            String studentName,
            double similarity,
            String status) {

        this.studentId = studentId;
        this.studentName = studentName;
        this.similarity = similarity;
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

    public double getSimilarity() {
        return similarity;
    }

    public void setSimilarity(double similarity) {
        this.similarity = similarity;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}