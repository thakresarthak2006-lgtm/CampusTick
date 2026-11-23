
import torch
import soundfile as sf
from speechbrain.inference.speaker import EncoderClassifier

print("Loading campustick speaker recognition model...")

classifier = EncoderClassifier.from_hparams(
    source="speechbrain/spkrec-ecapa-voxceleb",
    savedir="pretrained_models/spkrec-ecapa-voxceleb",
    run_opts={"device": "cpu"}
)

print("\nModel loaded successfully!")

def generate_embedding(filename):

    print(f"\nProcessing: {filename}")

    signal, sample_rate = sf.read(filename, dtype="float32")

    # Convert audio to mono if needed
    if signal.ndim > 1:
        signal = signal.mean(axis=1)

    # Convert NumPy audio to PyTorch tensor
    waveform = torch.tensor(signal).unsqueeze(0)

    # Generate speaker embedding
    embedding = classifier.encode_batch(waveform)

    print("Embedding shape:", embedding.shape)

    return embedding

# Generate embeddings for both recordings
embedding1 = generate_embedding("voice_sample_1.wav")
embedding2 = generate_embedding("voice_sample_2.wav")

# Calculate cosine similarity
similarity = torch.nn.functional.cosine_similarity(
    embedding1.reshape(1, -1),
    embedding2.reshape(1, -1)
)

print("\n================================")
print("       VOICE COMPARISON")
print("================================")

print("Similarity score:", round(similarity.item(), 4))

print("\nBoth voice embeddings generated successfully!")
