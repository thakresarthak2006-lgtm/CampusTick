
import torch
import soundfile as sf
import json
from pathlib import Path
from speechbrain.inference.speaker import EncoderClassifier
from speechbrain.utils.fetching import LocalStrategy

print("Loading campustick speaker recognition model...")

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
        raise ValueError("Audio must be recorded at 16000 Hz.")

    if len(audio) / sample_rate < 3:
        raise ValueError("Recording must be at least 3 seconds.")

    if (audio ** 2).mean() ** 0.5 < 0.001:
        raise ValueError("Recording is too quiet.")

    waveform = torch.tensor(audio).unsqueeze(0)

    with torch.no_grad():
        embedding = classifier.encode_batch(waveform)

    return embedding.squeeze().cpu()

# Existing student voice recordings
files = ["voice_sample_1.wav", "voice_sample_2.wav"]

embeddings = []

for filename in files:
    print("Processing:", filename)
    embeddings.append(generate_embedding(filename))

# Average the two voice embeddings
student_embedding = torch.stack(embeddings).mean(dim=0)

# Normalize the final embedding
student_embedding = torch.nn.functional.normalize(
    student_embedding, p=2, dim=0
)

# Save the profile
Path("voice_profiles").mkdir(exist_ok=True)

profile = {
    "student_id": 1,
    "embedding": student_embedding.tolist()
}

with open("voice_profiles/student_1.json", "w") as file:
    json.dump(profile, file)

print("\nVoice profile registered successfully!")
print("Student ID: 1")
print("Embedding dimensions:", student_embedding.shape[0])
print("Saved: voice_profiles/student_1.json")
