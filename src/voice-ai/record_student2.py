
import sounddevice as sd
import soundfile as sf

SAMPLE_RATE = 16000
DURATION = 8

for i in range(1, 3):
    input(f"\nPress ENTER to record Student 2 sample {i}...")

    print("Recording... Speak naturally for 8 seconds.")

    audio = sd.rec(
        int(DURATION * SAMPLE_RATE),
        samplerate=SAMPLE_RATE,
        channels=1,
        dtype="float32"
    )

    sd.wait()

    filename = f"student2_sample_{i}.wav"

    sf.write(filename, audio, SAMPLE_RATE)

    print("Saved:", filename)

print("\nStudent 2 recordings completed!")
