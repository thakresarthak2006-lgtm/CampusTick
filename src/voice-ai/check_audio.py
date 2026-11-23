
import soundfile as sf
import numpy as np

files = [
    "voice_sample_1.wav",
    "voice_sample_2.wav"
]

for filename in files:
    audio, sample_rate = sf.read(filename)

    print("\nFile:", filename)
    print("Sample rate:", sample_rate)
    print("Duration:", round(len(audio) / sample_rate, 2), "seconds")
    print("Maximum volume:", round(float(np.max(np.abs(audio))), 4))
    print("Average volume:", round(float(np.sqrt(np.mean(audio ** 2))), 4))
