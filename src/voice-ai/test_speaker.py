
import torch
from speechbrain.inference.speaker import EncoderClassifier
from speechbrain.utils.fetching import LocalStrategy

print("Loading campustick speaker recognition model...")

classifier = EncoderClassifier.from_hparams(
    source="speechbrain/spkrec-ecapa-voxceleb",
    savedir="pretrained_models/spkrec-ecapa-voxceleb",
    run_opts={"device": "cpu"},
    local_strategy=LocalStrategy.COPY
)

print("Model loaded successfully!")
print("Device: CPU")
print("Speaker recognition is ready!")
