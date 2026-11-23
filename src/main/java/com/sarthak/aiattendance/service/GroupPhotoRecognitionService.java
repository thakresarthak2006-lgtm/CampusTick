
package com.sarthak.aiattendance.service;

import com.sarthak.aiattendance.dto.DetectedFace;
import com.sarthak.aiattendance.entity.FaceProfile;
import com.sarthak.aiattendance.repository.FaceProfileRepository;

import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class GroupPhotoRecognitionService {

    private final FaceRecognitionService faceRecognitionService;
    private final FaceProfileRepository faceProfileRepository;

    private static final double MATCH_THRESHOLD = 0.363;

    public GroupPhotoRecognitionService(
            FaceRecognitionService faceRecognitionService,
            FaceProfileRepository faceProfileRepository) {

        this.faceRecognitionService = faceRecognitionService;
        this.faceProfileRepository = faceProfileRepository;
    }

    public Map<String, Object> recognizeGroupPhoto(String base64Image) {

        List<DetectedFace> detectedFaces =
                faceRecognitionService.generateDetectedFaces(base64Image);

        List<FaceProfile> profiles =
                faceProfileRepository.findAll();

        List<Map<String, Object>> matches = new ArrayList<>();

        for (int i = 0; i < detectedFaces.size(); i++) {

            DetectedFace detectedFace = detectedFaces.get(i);

            float[] detectedEmbedding =
                    detectedFace.getEmbedding();

            FaceProfile bestProfile = null;
            double bestScore = -1;

            for (FaceProfile profile : profiles) {

                if (!profile.isConsentGiven()) {
                    continue;
                }

                try {

                    float[] savedEmbedding =
                            parseEmbedding(profile.getFaceEmbedding());

                    double score =
                            faceRecognitionService.calculateCosineSimilarity(
                                    detectedEmbedding,
                                    savedEmbedding
                            );

                    if (score > bestScore) {
                        bestScore = score;
                        bestProfile = profile;
                    }

                } catch (Exception e) {
                    // Invalid saved profile is skipped.
                }
            }

            Map<String, Object> result =
                    new LinkedHashMap<>();

            result.put("faceNumber", i + 1);

            result.put(
                    "faceImageBase64",
                    detectedFace.getFaceImageBase64()
            );

            result.put(
                    "similarity",
                    Math.max(0,
                            Math.round(bestScore * 10000.0) / 100.0)
            );

            if (bestProfile != null
                    && bestScore >= MATCH_THRESHOLD) {

                result.put(
                        "studentId",
                        bestProfile.getStudent().getStudentId()
                );

                result.put(
                        "studentName",
                        bestProfile.getStudent().getName()
                );

                result.put(
                        "email",
                        bestProfile.getStudent().getEmail()
                );

                result.put("status", "MATCHED");

            } else {

                result.put("studentId", null);
                result.put("studentName", "Unknown");
                result.put("email", null);
                result.put("status", "REVIEW_REQUIRED");
            }

            matches.add(result);
        }

        Map<String, Object> response =
                new LinkedHashMap<>();

        response.put(
                "totalFacesDetected",
                detectedFaces.size()
        );

        response.put("matches", matches);

        return response;
    }

    private float[] parseEmbedding(String embeddingText) {

        if (embeddingText == null || embeddingText.isBlank()) {
            throw new IllegalArgumentException(
                    "Face embedding is empty");
        }

        String cleaned = embeddingText
                .replace("[", "")
                .replace("]", "")
                .trim();

        String[] values = cleaned.split(",");

        float[] embedding = new float[values.length];

        for (int i = 0; i < values.length; i++) {
            embedding[i] =
                    Float.parseFloat(values[i].trim());
        }

        return embedding;
    }
}
