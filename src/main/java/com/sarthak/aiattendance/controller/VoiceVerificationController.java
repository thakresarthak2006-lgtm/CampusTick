
package com.sarthak.aiattendance.controller;

import com.sarthak.aiattendance.dto.VoiceVerificationResponse;
import com.sarthak.aiattendance.service.VoiceAiClient;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/voice")
public class VoiceVerificationController {

    private final VoiceAiClient voiceAiClient;

    public VoiceVerificationController(VoiceAiClient voiceAiClient) {
        this.voiceAiClient = voiceAiClient;
    }

    @PostMapping(
            value = "/verify",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<VoiceVerificationResponse> verifyVoice(
            @RequestParam("audio") MultipartFile audio
    ) throws IOException {

        if (audio.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        VoiceVerificationResponse response =
                voiceAiClient.verifyVoice(audio);

        return ResponseEntity.ok(response);
    }
}
