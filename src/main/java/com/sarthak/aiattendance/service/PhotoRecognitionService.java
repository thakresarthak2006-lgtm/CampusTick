
package com.sarthak.aiattendance.service;

import com.sarthak.aiattendance.dto.GroupPhotoResult;
import com.sarthak.aiattendance.dto.StudentPhotoCount;
import com.sarthak.aiattendance.dto.FaceReviewItem;
import com.sarthak.aiattendance.entity.FaceProfile;
import com.sarthak.aiattendance.repository.FaceProfileRepository;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;

@Service
public class PhotoRecognitionService {

    private static final int MAX_PHOTOS = 10;
    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

    private final GroupPhotoRecognitionService groupPhotoRecognitionService;
    private final FaceProfileRepository faceProfileRepository;

    public PhotoRecognitionService(
            GroupPhotoRecognitionService groupPhotoRecognitionService,
            FaceProfileRepository faceProfileRepository) {

        this.groupPhotoRecognitionService = groupPhotoRecognitionService;
        this.faceProfileRepository = faceProfileRepository;
    }

    public GroupPhotoResult recognizePhotos(List<MultipartFile> photos) {

        if (photos == null || photos.isEmpty()) {
            throw new IllegalArgumentException(
                    "Please upload at least one group photo");
        }

        if (photos.size() > MAX_PHOTOS) {
            throw new IllegalArgumentException(
                    "You can upload a maximum of 10 photos at a time.");
        }

        Map<Long, StudentPhotoCount> studentCounts =
                new LinkedHashMap<>();

        List<FaceReviewItem> faceReviews = new ArrayList<>();

        List<FaceProfile> profiles = faceProfileRepository.findAll();

        for (FaceProfile profile : profiles) {

            if (!profile.isConsentGiven()
                    || profile.getStudent() == null) {
                continue;
            }

            Long studentId = profile.getStudent().getStudentId();

            StudentPhotoCount count = new StudentPhotoCount(
                    studentId,
                    profile.getStudent().getName(),
                    profile.getStudent().getEmail(),
                    0,
                    "NOT_DETECTED"
            );

            studentCounts.put(studentId, count);
        }

        int totalFaces = 0;
        int unrecognizedFaces = 0;
        int processedPhotos = 0;
        int photoNumber = 0;

        for (MultipartFile photo : photos) {

            photoNumber++;

            if (photo == null || photo.isEmpty()) {
                continue;
            }

            if (photo.getSize() > MAX_FILE_SIZE) {
                throw new IllegalArgumentException(
                        "Photo " + photoNumber
                                + " exceeds the 5 MB file size limit.");
            }

            String contentType = photo.getContentType();

            if (contentType == null
                    || !(contentType.equalsIgnoreCase("image/jpeg")
                    || contentType.equalsIgnoreCase("image/png")
                    || contentType.equalsIgnoreCase("image/webp"))) {

                throw new IllegalArgumentException(
                        "Photo " + photoNumber
                                + " must be JPG, PNG, or WEBP.");
            }

            try {

                byte[] imageBytes = photo.getBytes();

                String base64Image =
                        Base64.getEncoder().encodeToString(imageBytes);

                Map<String, Object> response;

                try {

                    response = groupPhotoRecognitionService
                            .recognizeGroupPhoto(base64Image);

                } catch (IllegalArgumentException e) {

                    String errorMessage = e.getMessage();

                    if (errorMessage != null
                            && (errorMessage.toLowerCase().contains("no face")
                            || errorMessage.toLowerCase().contains("no faces"))) {

                        processedPhotos++;
                        continue;
                    }

                    throw new IllegalArgumentException(
                            "Could not process photo " + photoNumber
                                    + ": " + errorMessage, e);
                }

                Object faceCountObject =
                        response.get("totalFacesDetected");

                if (!(faceCountObject instanceof Number faceCount)) {
                    throw new IllegalStateException(
                            "Invalid face detection response.");
                }

                totalFaces += faceCount.intValue();

                Object matchesObject = response.get("matches");

                if (!(matchesObject instanceof List<?> matches)) {
                    throw new IllegalStateException(
                            "Invalid recognition response.");
                }

                Set<Long> studentsInThisPhoto =
                        new LinkedHashSet<>();

                int faceNumber = 0;

                for (Object item : matches) {

                    if (!(item instanceof Map<?, ?> match)) {
                        continue;
                    }

                    faceNumber++;

                    String status =
                            String.valueOf(match.get("status"));

                    Object studentIdObject = match.get("studentId");

                    Long studentId = studentIdObject instanceof Number
                            ? ((Number) studentIdObject).longValue()
                            : null;

                    String studentName =
                            match.get("studentName") == null
                                    ? "Unknown"
                                    : String.valueOf(match.get("studentName"));

                    String email =
                            match.get("email") == null
                                    ? null
                                    : String.valueOf(match.get("email"));

                    String faceImageBase64 =
                            match.get("faceImageBase64") == null
                                    ? null
                                    : String.valueOf(
                                    match.get("faceImageBase64"));

                    Double similarity =
                            match.get("similarity") instanceof Number number
                                    ? number.doubleValue()
                                    : 0.0;

                    // Save individual face review information
                    FaceReviewItem faceReview = new FaceReviewItem(
                            UUID.randomUUID().toString(),
                            photoNumber,
                            faceNumber,
                            faceImageBase64,
                            studentId,
                            studentName,
                            email,
                            similarity,
                            status
                    );

                    faceReviews.add(faceReview);

                    if ("MATCHED".equals(status)
                            && studentId != null
                            && studentCounts.containsKey(studentId)) {

                        studentsInThisPhoto.add(studentId);

                    } else {

                        unrecognizedFaces++;
                    }
                }

                // Count each recognized student only once per photo
                for (Long studentId : studentsInThisPhoto) {

                    StudentPhotoCount count =
                            studentCounts.get(studentId);

                    count.setPhotosDetected(
                            count.getPhotosDetected() + 1
                    );

                    count.setStatus("PRESENT");
                }

                processedPhotos++;

            } catch (IOException e) {

                throw new IllegalArgumentException(
                        "Could not read photo " + photoNumber, e);
            }
        }

        if (processedPhotos == 0) {
            throw new IllegalArgumentException(
                    "No valid photos were uploaded.");
        }

        GroupPhotoResult result = new GroupPhotoResult();

        result.setTotalPhotos(processedPhotos);
        result.setTotalFacesDetected(totalFaces);
        result.setTotalUnrecognizedFaces(unrecognizedFaces);

        result.setStudents(
                new ArrayList<>(studentCounts.values())
        );

        result.setFaces(faceReviews);

        return result;
    }
}
