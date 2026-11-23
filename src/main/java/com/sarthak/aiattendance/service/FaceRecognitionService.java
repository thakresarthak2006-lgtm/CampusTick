
package com.sarthak.aiattendance.service;

import com.sarthak.aiattendance.dto.DetectedFace;

import nu.pattern.OpenCV;
import jakarta.annotation.PostConstruct;

import org.opencv.core.Mat;
import org.opencv.core.MatOfByte;
import org.opencv.core.Rect;
import org.opencv.core.Size;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.objdetect.FaceDetectorYN;
import org.opencv.objdetect.FaceRecognizerSF;

import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Service
public class FaceRecognitionService {

    private FaceDetectorYN detector;
    private FaceRecognizerSF recognizer;

    @PostConstruct
    public void initialize() {

        OpenCV.loadLocally();

        String detectorPath =
                "src/main/resources/models/face_detection_yunet_2023mar.onnx";

        String recognizerPath =
                "src/main/resources/models/face_recognition_sface_2021dec.onnx";

        try {

            if (!Files.exists(Path.of(detectorPath))
                    || !Files.exists(Path.of(recognizerPath))) {

                throw new IllegalStateException(
                        "Face AI model files not found!");
            }

            detector = FaceDetectorYN.create(
                    detectorPath,
                    "",
                    new Size(320, 320)
            );

            recognizer = FaceRecognizerSF.create(
                    recognizerPath,
                    ""
            );

        } catch (Exception e) {

            throw new RuntimeException(
                    "Face AI initialization failed", e);
        }
    }

    private Mat convertBase64ToImage(String base64Image) {

        if (base64Image == null || base64Image.isBlank()) {
            throw new IllegalArgumentException("Image is required");
        }

        byte[] imageBytes;

        try {

            String imageData = base64Image.contains(",")
                    ? base64Image.substring(base64Image.indexOf(",") + 1)
                    : base64Image;

            imageBytes = Base64.getDecoder().decode(imageData);

        } catch (IllegalArgumentException e) {

            throw new IllegalArgumentException("Invalid Base64 image", e);
        }

        MatOfByte imageBuffer = new MatOfByte(imageBytes);

        try {

            Mat image = Imgcodecs.imdecode(
                    imageBuffer,
                    Imgcodecs.IMREAD_COLOR
            );

            if (image.empty()) {
                image.release();
                throw new IllegalArgumentException("Invalid image");
            }

            return image;

        } finally {
            imageBuffer.release();
        }
    }

    // Existing registration method
    public float[] generateFaceEmbedding(String base64Image) {

        List<float[]> embeddings =
                generateFaceEmbeddings(base64Image);

        if (embeddings.size() != 1) {
            throw new IllegalArgumentException(
                    "Please capture exactly one clear face");
        }

        return embeddings.get(0);
    }

    // Existing group-photo method preserved
    public List<float[]> generateFaceEmbeddings(String base64Image) {

        List<DetectedFace> detectedFaces =
                generateDetectedFaces(base64Image);

        List<float[]> embeddings = new ArrayList<>();

        for (DetectedFace face : detectedFaces) {
            embeddings.add(face.getEmbedding());
        }

        return embeddings;
    }

    // New method: embeddings + cropped face images
    public List<DetectedFace> generateDetectedFaces(
            String base64Image) {

        Mat image = convertBase64ToImage(base64Image);

        Mat faces = new Mat();

        List<DetectedFace> results = new ArrayList<>();

        try {

            detector.setInputSize(
                    new Size(image.cols(), image.rows())
            );

            detector.detect(image, faces);

            if (faces.rows() == 0) {
                throw new IllegalArgumentException(
                        "No faces detected in the image");
            }

            for (int i = 0; i < faces.rows(); i++) {

                Mat faceRow = faces.row(i);

                Mat alignedFace = new Mat();
                Mat features = new Mat();

                try {

                    recognizer.alignCrop(
                            image,
                            faceRow,
                            alignedFace
                    );

                    recognizer.feature(
                            alignedFace,
                            features
                    );

                    if (features.empty()) {
                        continue;
                    }

                    float[] embedding =
                            new float[(int) features.total()];

                    features.get(0, 0, embedding);

                    // Encode aligned face as JPEG Base64
                    MatOfByte imageBytes = new MatOfByte();

                    try {

                        boolean encoded = Imgcodecs.imencode(
                                ".jpg",
                                alignedFace,
                                imageBytes
                        );

                        if (!encoded) {
                            continue;
                        }

                        String faceImageBase64 =
                                Base64.getEncoder().encodeToString(
                                        imageBytes.toArray()
                                );

                        results.add(
                                new DetectedFace(
                                        embedding,
                                        faceImageBase64
                                )
                        );

                    } finally {
                        imageBytes.release();
                    }

                } finally {

                    faceRow.release();
                    alignedFace.release();
                    features.release();
                }
            }

            if (results.isEmpty()) {
                throw new IllegalArgumentException(
                        "Could not process detected faces");
            }

            return results;

        } finally {

            image.release();
            faces.release();
        }
    }

    public double calculateCosineSimilarity(
            float[] first,
            float[] second) {

        if (first == null || second == null
                || first.length == 0
                || first.length != second.length) {

            throw new IllegalArgumentException(
                    "Invalid face embeddings");
        }

        double dotProduct = 0;
        double firstMagnitude = 0;
        double secondMagnitude = 0;

        for (int i = 0; i < first.length; i++) {

            dotProduct += first[i] * second[i];
            firstMagnitude += first[i] * first[i];
            secondMagnitude += second[i] * second[i];
        }

        if (firstMagnitude == 0 || secondMagnitude == 0) {
            throw new IllegalArgumentException(
                    "Invalid face embedding values");
        }

        return dotProduct /
                (Math.sqrt(firstMagnitude)
                        * Math.sqrt(secondMagnitude));
    }
}
