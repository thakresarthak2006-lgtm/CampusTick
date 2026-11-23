package com.sarthak.aiattendance.service;

import com.sarthak.aiattendance.dto.VoiceVerificationResponse;

import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Service
public class VoiceAiClient {

    private final RestTemplate restTemplate;
    private final String baseUrl = "http://127.0.0.1:8000";

    public VoiceAiClient() {
        this.restTemplate = new RestTemplate();
    }

    private ByteArrayResource createAudioResource(
            MultipartFile audio,
            String filename
    ) throws IOException {

        return new ByteArrayResource(audio.getBytes()) {
            @Override
            public String getFilename() {
                return filename;
            }
        };
    }

    public Map registerVoice(
            Long studentId,
            MultipartFile sample1,
            MultipartFile sample2
    ) throws IOException {

        if (studentId == null || studentId <= 0) {
            throw new IllegalArgumentException(
                    "Valid student ID is required."
            );
        }

        if (sample1 == null || sample1.isEmpty()
                || sample2 == null || sample2.isEmpty()) {
            throw new IllegalArgumentException(
                    "Both voice recordings are required."
            );
        }

        MultiValueMap<String, Object> body =
                new LinkedMultiValueMap<>();

        HttpHeaders idHeaders = new HttpHeaders();
        idHeaders.setContentType(MediaType.TEXT_PLAIN);
        idHeaders.setContentDisposition(
                ContentDisposition.formData()
                        .name("student_id")
                        .build()
        );

        body.add(
                "student_id",
                new HttpEntity<>(studentId.toString(), idHeaders)
        );

        HttpHeaders audio1Headers = new HttpHeaders();
        audio1Headers.setContentType(
                MediaType.parseMediaType("audio/webm")
        );
        audio1Headers.setContentDisposition(
                ContentDisposition.formData()
                        .name("audio_files")
                        .filename("voice-sample-1.webm")
                        .build()
        );

        body.add(
                "audio_files",
                new HttpEntity<>(
                        createAudioResource(sample1, "voice-sample-1.webm"),
                        audio1Headers
                )
        );

        HttpHeaders audio2Headers = new HttpHeaders();
        audio2Headers.setContentType(
                MediaType.parseMediaType("audio/webm")
        );
        audio2Headers.setContentDisposition(
                ContentDisposition.formData()
                        .name("audio_files")
                        .filename("voice-sample-2.webm")
                        .build()
        );

        body.add(
                "audio_files",
                new HttpEntity<>(
                        createAudioResource(sample2, "voice-sample-2.webm"),
                        audio2Headers
                )
        );

        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.setContentType(MediaType.MULTIPART_FORM_DATA);

        HttpEntity<MultiValueMap<String, Object>> request =
                new HttpEntity<>(body, requestHeaders);

        return restTemplate.postForObject(
                baseUrl + "/register-voice",
                request,
                Map.class
        );
    }

    public VoiceVerificationResponse verifyVoice(
            MultipartFile audio
    ) throws IOException {

        if (audio == null || audio.isEmpty()) {
            throw new IllegalArgumentException(
                    "Voice recording is required."
            );
        }

        MultiValueMap<String, Object> body =
                new LinkedMultiValueMap<>();

        HttpHeaders audioHeaders = new HttpHeaders();
        audioHeaders.setContentType(
                MediaType.parseMediaType("audio/webm")
        );
        audioHeaders.setContentDisposition(
                ContentDisposition.formData()
                        .name("audio")
                        .filename("voice-verification.webm")
                        .build()
        );

        body.add(
                "audio",
                new HttpEntity<>(
                        createAudioResource(audio, "voice-verification.webm"),
                        audioHeaders
                )
        );

        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.setContentType(MediaType.MULTIPART_FORM_DATA);

        HttpEntity<MultiValueMap<String, Object>> request =
                new HttpEntity<>(body, requestHeaders);

        return restTemplate.postForObject(
                baseUrl + "/verify-voice",
                request,
                VoiceVerificationResponse.class
        );
    }

    // NEW: VOICE ATTENDANCE IDENTIFICATION

    public Map identifyVoiceForAttendance(
            MultipartFile audio
    ) throws IOException {

        if (audio == null || audio.isEmpty()) {
            throw new IllegalArgumentException(
                    "Voice recording is required."
            );
        }

        MultiValueMap<String, Object> body =
                new LinkedMultiValueMap<>();

        HttpHeaders audioHeaders = new HttpHeaders();

        audioHeaders.setContentType(
                MediaType.parseMediaType("audio/webm")
        );

        audioHeaders.setContentDisposition(
                ContentDisposition.formData()
                        .name("audio")
                        .filename("attendance-voice.webm")
                        .build()
        );

        body.add(
                "audio",
                new HttpEntity<>(
                        createAudioResource(
                                audio,
                                "attendance-voice.webm"
                        ),
                        audioHeaders
                )
        );

        HttpHeaders requestHeaders = new HttpHeaders();

        requestHeaders.setContentType(
                MediaType.MULTIPART_FORM_DATA
        );

        HttpEntity<MultiValueMap<String, Object>> request =
                new HttpEntity<>(body, requestHeaders);

        System.out.println("========== VOICE ATTENDANCE REQUEST ==========");
        System.out.println("Sending audio to Python AI service...");
        System.out.println("Audio size: " + audio.getSize());

        return restTemplate.postForObject(
                baseUrl + "/voice-attendance/identify",
                request,
                Map.class
        );
    }
}