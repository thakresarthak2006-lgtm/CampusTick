
package com.sarthak.aiattendance.dto;

public class DetectedFace {

    private float[] embedding;
    private String faceImageBase64;

    public DetectedFace() {
    }

    public DetectedFace(
            float[] embedding,
            String faceImageBase64) {

        this.embedding = embedding;
        this.faceImageBase64 = faceImageBase64;
    }

    public float[] getEmbedding() {
        return embedding;
    }

    public void setEmbedding(float[] embedding) {
        this.embedding = embedding;
    }

    public String getFaceImageBase64() {
        return faceImageBase64;
    }

    public void setFaceImageBase64(String faceImageBase64) {
        this.faceImageBase64 = faceImageBase64;
    }
}
