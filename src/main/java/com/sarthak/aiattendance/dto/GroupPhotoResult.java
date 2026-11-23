
package com.sarthak.aiattendance.dto;

import java.util.ArrayList;
import java.util.List;

public class GroupPhotoResult {

    private int totalPhotos;
    private int totalFacesDetected;
    private int totalUnrecognizedFaces;

    private List<StudentPhotoCount> students = new ArrayList<>();
    private List<FaceReviewItem> faces = new ArrayList<>();

    public GroupPhotoResult() {
    }

    public int getTotalPhotos() {
        return totalPhotos;
    }

    public void setTotalPhotos(int totalPhotos) {
        this.totalPhotos = totalPhotos;
    }

    public int getTotalFacesDetected() {
        return totalFacesDetected;
    }

    public void setTotalFacesDetected(int totalFacesDetected) {
        this.totalFacesDetected = totalFacesDetected;
    }

    public int getTotalUnrecognizedFaces() {
        return totalUnrecognizedFaces;
    }

    public void setTotalUnrecognizedFaces(int totalUnrecognizedFaces) {
        this.totalUnrecognizedFaces = totalUnrecognizedFaces;
    }

    public List<StudentPhotoCount> getStudents() {
        return students;
    }

    public void setStudents(List<StudentPhotoCount> students) {
        this.students = students;
    }

    public List<FaceReviewItem> getFaces() {
        return faces;
    }

    public void setFaces(List<FaceReviewItem> faces) {
        this.faces = faces;
    }
}
