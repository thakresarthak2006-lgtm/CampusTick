
import torch
import soundfile as sf
import json

from speechbrain.inference.speaker import EncoderClassifier
from speechbrain.utils.fetching import LocalStrategy

print("Loading campustick voice model...")

classifier = EncoderClassifier.from_hparams(
    source="speechbrain/spkrec-ecapa-voxceleb",
    savedir="pretrained_models/spkrec-ecapa-voxceleb",
    run_opts={"device": "cpu"},
    local_strategy=LocalStrategy.COPY
)

def generate_embedding(filename):
    audio, sample_rate = sf.read(filename, dtype="float32")

    if audio.ndim > 1:
        audio = audio.mean(axis=1)

    if sample_rate != 16000:
        raise ValueError("Audio must be 16000 Hz.")

    if len(audio) / sample_rate < 3:
        raise ValueError("Audio must be at least 3 seconds.")

    if (audio ** 2).mean() ** 0.5 < 0.001:
        raise ValueError("Audio is too quiet.")

    waveform = torch.tensor(audio).unsqueeze(0)

    with torch.no_grad():
        embedding = classifier.encode_batch(waveform)

    return embedding.squeeze().cpu()

# Load registered student profile
with open("voice_profiles/student_1.json", "r") as file:
    profile = json.load(file)

registered_embedding = torch.tensor(profile["embedding"])

# Record or use a new test recording
test_embedding = generate_embedding("voice_sample_1.wav")

# Compare voices
similarity = torch.nn.functional.cosine_similarity(
    registered_embedding.unsqueeze(0),
    test_embedding.unsqueeze(0)
)

print("\n========== VOICE VERIFICATION ==========")
print("Student ID:", profile["student_id"])
print("Similarity:", round(similarity.item(), 4))
print("========================================")
