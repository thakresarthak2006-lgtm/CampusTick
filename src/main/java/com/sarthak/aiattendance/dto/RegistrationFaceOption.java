
package com.sarthak.aiattendance.dto;

public class RegistrationFaceOption {

    private int faceNumber;
    private String faceImageBase64;

    public RegistrationFaceOption() {
    }

    public RegistrationFaceOption(
            int faceNumber,
            String faceImageBase64) {

        this.faceNumber = faceNumber;
        this.faceImageBase64 = faceImageBase64;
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
}
