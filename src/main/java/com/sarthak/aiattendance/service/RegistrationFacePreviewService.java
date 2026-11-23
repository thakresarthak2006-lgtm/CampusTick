
package com.sarthak.aiattendance.service;

import com.sarthak.aiattendance.dto.DetectedFace;
import com.sarthak.aiattendance.dto.RegistrationFaceOption;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class RegistrationFacePreviewService {

    private final FaceRecognitionService faceRecognitionService;

    public RegistrationFacePreviewService(
            FaceRecognitionService faceRecognitionService) {
        this.faceRecognitionService = faceRecognitionService;
    }

    public List<RegistrationFaceOption> detectFaces(String image) {

        List<DetectedFace> detectedFaces =
                faceRecognitionService.generateDetectedFaces(image);

        List<RegistrationFaceOption> options = new ArrayList<>();

        for (int i = 0; i < detectedFaces.size(); i++) {

            DetectedFace face = detectedFaces.get(i);

            options.add(
                    new RegistrationFaceOption(
                            i + 1,
                            face.getFaceImageBase64()
                    )
            );
        }

        return options;
    }
}
