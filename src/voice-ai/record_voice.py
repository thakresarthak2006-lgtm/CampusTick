
import sounddevice as sd
import soundfile as sf
import time

SAMPLE_RATE = 16000
DURATION = 8

def record_sample(filename):
    print("\nGet ready to speak...")
    time.sleep(2)

    print("Recording started! Speak naturally for 8 seconds.")

    audio = sd.rec(
        int(DURATION * SAMPLE_RATE),
        samplerate=SAMPLE_RATE,
        channels=1,
        dtype="float32"
    )

    sd.wait()

    sf.write(filename, audio, SAMPLE_RATE)

    print(f"Saved successfully: {filename}")


print("================================")
print("   campustick Voice Recording")
print("================================")

record_sample("voice_sample_1.wav")

input("\nPress ENTER when ready for the second recording...")

record_sample("voice_sample_2.wav")

print("\nBoth voice samples recorded successfully!")
