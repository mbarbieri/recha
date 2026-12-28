"""Converte in FLAC, senza perdita, i suoni dell'app Android per la versione web. Richiede soundfile e numpy."""
from pathlib import Path

import numpy as np
import soundfile

ROOT = Path(__file__).parent.parent
SOURCE = ROOT / "app/src/main/assets"
TARGET = ROOT / "shared/src/webMain/resources/suoni"

for sample in sorted(SOURCE.glob("*/*.pcm")):
    out = TARGET / sample.parent.name / f"{sample.stem}.flac"
    out.parent.mkdir(parents=True, exist_ok=True)
    soundfile.write(out, np.fromfile(sample, "<i2"), 44_100, format="FLAC", subtype="PCM_16")
