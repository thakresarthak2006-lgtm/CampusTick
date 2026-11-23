from fastapi import FastAPI, UploadFile, File, HTTPException, Form
from typing import List
from pathlib import Path

import torch
import numpy as np
import json
import io
import av
import re

from speechbrain.inference.speaker import EncoderClassifier
from speechbrain.utils.fetching import LocalStrategy
from faster_whisper import WhisperModel


app = FastAPI(
    title="CampusTick Voice AI",
    description="AI Speaker Recognition and Voice Attendance Service",
    version="2.1.0"
)


SPEAKER_MODEL = None
TRANSCRIPTION_MODEL = None

BASE_DIR = Path(__file__).resolve().parent
VOICE_PROFILES_DIR = BASE_DIR / "voice_profiles"

SIMILARITY_THRESHOLD = 0.45
MAX_AUDIO_SIZE = 20 * 1024 * 1024
SAMPLE_RATE = 16000


# --------------------------------------------------
# LOAD AI MODELS
# --------------------------------------------------

@app.on_event("startup")
def load_models():
    global SPEAKER_MODEL, TRANSCRIPTION_MODEL

    VOICE_PROFILES_DIR.mkdir(parents=True, exist_ok=True)

    print("Loading SpeechBrain speaker recognition model...")

    SPEAKER_MODEL = EncoderClassifier.from_hparams(
        source="speechbrain/spkrec-ecapa-voxceleb",
        savedir=str(BASE_DIR / "pretrained_models" / "spkrec-ecapa-voxceleb"),
        run_opts={"device": "cpu"},
        local_strategy=LocalStrategy.COPY
    )

    print("Loading Faster Whisper transcription model...")

    TRANSCRIPTION_MODEL = WhisperModel(
        "tiny.en",
        device="cpu",
        compute_type="int8"
    )

    print("CampusTick Voice AI models loaded successfully!")
    print("Voice profiles directory:", VOICE_PROFILES_DIR.resolve())


# --------------------------------------------------
# HOME AND HEALTH
# --------------------------------------------------

@app.get("/")
def home():
    return {"message": "CampusTick Voice AI is running!"}


@app.get("/health")
def health():
    return {
        "status": "healthy",
        "speaker_model_loaded": SPEAKER_MODEL is not None,
        "transcription_model_loaded": TRANSCRIPTION_MODEL is not None
    }


# --------------------------------------------------
# DECODE AUDIO
# --------------------------------------------------

def decode_audio(contents):
    try:
        container = av.open(io.BytesIO(contents))

        audio_stream = next(
            (
                stream for stream in container.streams
                if stream.type == "audio"
            ),
            None
        )

        if audio_stream is None:
            raise ValueError("No audio stream found")

        resampler = av.AudioResampler(
            format="fltp",
            layout="mono",
            rate=SAMPLE_RATE
        )

        audio_chunks = []

        for frame in container.decode(audio=audio_stream.index):
            converted_frames = resampler.resample(frame)

            for converted_frame in converted_frames:
                audio_chunks.append(
                    converted_frame.to_ndarray().reshape(-1)
                )

        for converted_frame in resampler.resample(None):
            audio_chunks.append(
                converted_frame.to_ndarray().reshape(-1)
            )

        if not audio_chunks:
            raise ValueError("No audio data could be decoded")

        signal = np.concatenate(audio_chunks).astype(np.float32)

        if not np.isfinite(signal).all():
            raise ValueError("Invalid audio data")

        return signal

    except Exception as error:
        raise ValueError(f"Could not decode audio: {error}")


# --------------------------------------------------
# CREATE SPEAKER EMBEDDING
# --------------------------------------------------

def create_embedding(contents, minimum_duration=3.0):

    if SPEAKER_MODEL is None:
        raise ValueError("Speaker recognition model is not loaded")

    signal = decode_audio(contents)

    duration = len(signal) / SAMPLE_RATE
    rms = float(np.sqrt(np.mean(signal ** 2)))

    if duration < minimum_duration:
        raise ValueError(
            f"Audio must be at least {minimum_duration} seconds. "
            f"Received: {duration:.2f} seconds"
        )

    if rms < 0.001:
        raise ValueError(
            f"Audio is too quiet. Audio volume: {rms:.6f}"
        )

    waveform = torch.tensor(
        signal,
        dtype=torch.float32
    ).unsqueeze(0)

    with torch.no_grad():
        embedding = SPEAKER_MODEL.encode_batch(
            waveform
        ).squeeze().cpu()

    embedding = torch.nn.functional.normalize(
        embedding,
        p=2,
        dim=0
    )

    return embedding, duration, rms


# --------------------------------------------------
# IDENTIFY SPEAKER
# --------------------------------------------------

def identify_speaker(embedding):

    profile_files = list(
        VOICE_PROFILES_DIR.glob("student_*.json")
    )

    if not profile_files:
        raise HTTPException(
            status_code=404,
            detail="No student voice profiles registered"
        )

    best_match = None
    best_similarity = -1.0
    all_scores = []

    for profile_path in profile_files:

        try:
            with open(profile_path, "r") as file:
                profile = json.load(file)

            registered = torch.tensor(
                profile["embedding"],
                dtype=torch.float32
            )

            if registered.shape != embedding.shape:
                print(
                    "Skipping profile with incorrect embedding size:",
                    profile_path.name,
                    registered.shape,
                    embedding.shape
                )
                continue

            registered = torch.nn.functional.normalize(
                registered,
                p=2,
                dim=0
            )

            similarity = torch.nn.functional.cosine_similarity(
                registered.unsqueeze(0),
                embedding.unsqueeze(0)
            ).item()

            all_scores.append({
                "student_id": profile["student_id"],
                "similarity": round(similarity, 4)
            })

            if similarity > best_similarity:
                best_similarity = similarity
                best_match = profile["student_id"]

        except (ValueError, KeyError, OSError, TypeError) as error:
            print(
                f"Skipping invalid profile {profile_path.name}: {error}"
            )

    matched = (
        best_match is not None
        and best_similarity >= SIMILARITY_THRESHOLD
    )

    return {
        "student_id": best_match if matched else None,
        "best_candidate_id": best_match,
        "similarity": round(best_similarity, 4),
        "threshold": SIMILARITY_THRESHOLD,
        "status": "match_found" if matched else "no_match",
        "all_scores": all_scores
    }


# --------------------------------------------------
# TRANSCRIBE AUDIO
# --------------------------------------------------

def transcribe_audio(signal):

    if TRANSCRIPTION_MODEL is None:
        raise ValueError("Speech transcription model is not loaded")

    segments, info = TRANSCRIPTION_MODEL.transcribe(
        signal,
        language="en",
        beam_size=1,
        vad_filter=False
    )

    transcript = " ".join(
        segment.text.strip()
        for segment in segments
    ).strip()

    return transcript


# --------------------------------------------------
# NORMALIZE TEXT
# --------------------------------------------------

def normalize_text(text):
    return re.sub(
        r"[^a-z\s]",
        "",
        text.lower()
    ).strip()


# --------------------------------------------------
# REGISTER STUDENT VOICE
# --------------------------------------------------

@app.post("/register-voice")
async def register_voice(
    student_id: int = Form(...),
    audio_files: List[UploadFile] = File(...)
):

    try:
        if student_id <= 0:
            raise HTTPException(
                status_code=400,
                detail="Invalid student ID"
            )

        if len(audio_files) < 2:
            raise HTTPException(
                status_code=400,
                detail="Please provide at least two voice samples"
            )

        profile_path = (
            VOICE_PROFILES_DIR / f"student_{student_id}.json"
        )

        if profile_path.exists():
            raise HTTPException(
                status_code=409,
                detail="Voice profile already exists for this student"
            )

        embeddings = []
        sample_details = []

        for audio in audio_files[:2]:

            contents = await audio.read()

            if not contents:
                raise HTTPException(
                    status_code=400,
                    detail="An audio sample is empty"
                )

            if len(contents) > MAX_AUDIO_SIZE:
                raise HTTPException(
                    status_code=413,
                    detail="Audio file is too large"
                )

            try:
                embedding, duration, rms = create_embedding(
                    contents,
                    minimum_duration=3.0
                )

                embeddings.append(embedding)

                sample_details.append({
                    "duration": round(duration, 2),
                    "volume": round(rms, 6)
                })

            except ValueError as error:
                raise HTTPException(
                    status_code=400,
                    detail=str(error)
                )

        average_embedding = torch.stack(
            embeddings
        ).mean(dim=0)

        average_embedding = torch.nn.functional.normalize(
            average_embedding,
            p=2,
            dim=0
        )

        profile = {
            "student_id": student_id,
            "embedding": average_embedding.tolist()
        }

        temporary_path = (
            VOICE_PROFILES_DIR / f"student_{student_id}.tmp"
        )

        with open(temporary_path, "w") as file:
            json.dump(profile, file)

        temporary_path.replace(profile_path)

        print(f"Voice registered for student {student_id}")
        print("Registration samples:", sample_details)

        return {
            "student_id": student_id,
            "status": "registered",
            "message": "Voice profile registered successfully",
            "samples": sample_details
        }

    except HTTPException:
        raise

    except Exception as error:
        print("REGISTRATION ERROR:", str(error))

        raise HTTPException(
            status_code=500,
            detail=str(error)
        )


# --------------------------------------------------
# VERIFY STUDENT VOICE
# --------------------------------------------------

@app.post("/verify-voice")
async def verify_voice(
    audio: UploadFile = File(...)
):

    try:
        contents = await audio.read()

        if not contents:
            raise HTTPException(
                status_code=400,
                detail="Audio file is empty"
            )

        if len(contents) > MAX_AUDIO_SIZE:
            raise HTTPException(
                status_code=413,
                detail="Audio file is too large"
            )

        embedding, duration, rms = create_embedding(
            contents,
            minimum_duration=3.0
        )

        result = identify_speaker(embedding)

        result["audio_duration"] = round(duration, 2)
        result["audio_volume"] = round(rms, 6)

        print("\n========== VOICE VERIFICATION ==========")
        print("Similarity scores:", result["all_scores"])
        print("Result:", result["status"])
        print("========================================\n")

        return result

    except HTTPException:
        raise

    except ValueError as error:
        raise HTTPException(
            status_code=400,
            detail=str(error)
        )

    except Exception as error:
        print("VERIFICATION ERROR:", str(error))

        raise HTTPException(
            status_code=500,
            detail=str(error)
        )


# --------------------------------------------------
# VOICE ATTENDANCE IDENTIFICATION
# --------------------------------------------------

@app.post("/voice-attendance/identify")
async def identify_voice_for_attendance(
    audio: UploadFile = File(...)
):

    try:
        contents = await audio.read()

        if not contents:
            raise HTTPException(
                status_code=400,
                detail="Audio file is empty"
            )

        if len(contents) > MAX_AUDIO_SIZE:
            raise HTTPException(
                status_code=413,
                detail="Audio file is too large"
            )

        signal = decode_audio(contents)

        duration = len(signal) / SAMPLE_RATE
        rms = float(np.sqrt(np.mean(signal ** 2)))

        print("\n========== VOICE DIAGNOSTICS ==========")
        print("Audio size:", len(contents))
        print("Audio duration:", round(duration, 2))
        print("Audio volume:", round(rms, 6))

        if duration < 2.0:
            print("RESULT: Audio too short")
            print("======================================\n")

            return {
                "status": "audio_too_short",
                "student_id": None,
                "audio_duration": round(duration, 2),
                "message": "Please speak for at least 2 seconds."
            }

        if rms < 0.001:
            print("RESULT: Audio too quiet")
            print("======================================\n")

            return {
                "status": "audio_too_quiet",
                "student_id": None,
                "audio_volume": round(rms, 6),
                "message": "Audio is too quiet. Please speak louder."
            }

        # ------------------------------------------
        # STEP 1: CHECK SPOKEN COMMAND
        # ------------------------------------------

        transcript = transcribe_audio(signal)
        normalized_transcript = normalize_text(transcript)

        print("Transcript:", transcript)
        print("Normalized transcript:", normalized_transcript)

        # Accept Present even if Whisper adds extra
        # words or repeats the word Present.
        spoken_words = normalized_transcript.split()

        if "present" not in spoken_words:

            print("RESULT: Invalid command")
            print("======================================\n")

            return {
                "status": "invalid_command",
                "student_id": None,
                "transcript": transcript,
                "message": "Please say Present clearly."
            }

        print("RESULT: Present command accepted")

        # ------------------------------------------
        # STEP 2: GENERATE SPEAKER EMBEDDING
        # ------------------------------------------

        if SPEAKER_MODEL is None:
            raise ValueError("Speaker recognition model is not loaded")

        waveform = torch.tensor(
            signal,
            dtype=torch.float32
        ).unsqueeze(0)

        with torch.no_grad():
            embedding = SPEAKER_MODEL.encode_batch(
                waveform
            ).squeeze().cpu()

        embedding = torch.nn.functional.normalize(
            embedding,
            p=2,
            dim=0
        )

        # ------------------------------------------
        # STEP 3: COMPARE REGISTERED VOICE PROFILES
        # ------------------------------------------

        result = identify_speaker(embedding)

        print("All similarity scores:", result["all_scores"])
        print("Best candidate:", result["best_candidate_id"])
        print("Best similarity:", result["similarity"])
        print("Required threshold:", result["threshold"])
        print("Match status:", result["status"])

        if result["status"] != "match_found":

            print("RESULT: UNKNOWN SPEAKER")
            print("======================================\n")

            return {
                "status": "unknown_speaker",
                "student_id": None,
                "best_candidate_id": result["best_candidate_id"],
                "transcript": transcript,
                "similarity": result["similarity"],
                "all_scores": result["all_scores"],
                "threshold": result["threshold"],
                "audio_duration": round(duration, 2),
                "audio_volume": round(rms, 6),
                "message": "Voice not recognized. Please try again."
            }

        # ------------------------------------------
        # STEP 4: STUDENT IDENTIFIED
        # ------------------------------------------

        print("RESULT: STUDENT IDENTIFIED")
        print("Student ID:", result["student_id"])
        print("======================================\n")

        return {
            "status": "identified",
            "student_id": result["student_id"],
            "transcript": transcript,
            "similarity": result["similarity"],
            "threshold": result["threshold"],
            "audio_duration": round(duration, 2),
            "audio_volume": round(rms, 6),
            "message": "Student voice identified successfully"
        }

    except HTTPException:
        raise

    except ValueError as error:
        print("AUDIO ERROR:", str(error))

        raise HTTPException(
            status_code=400,
            detail=str(error)
        )

    except Exception as error:
        print("VOICE IDENTIFICATION ERROR:", str(error))

        raise HTTPException(
            status_code=500,
            detail=str(error)
        )

