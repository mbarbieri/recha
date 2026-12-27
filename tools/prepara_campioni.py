"""Prepara i campioni di pianoforte usati dall'app.

Uso: python3 prepara_campioni.py <cartella con i file .ogg> <cartella di uscita>

Da ogni registrazione ricava un file PCM mono a 16 bit, 44100 Hz, little endian:
taglia il silenzio iniziale, corregge l'intonazione al temperamento equabile
(la3 italiano = 440 Hz) e porta tutte le note allo stesso volume.
"""
import subprocess
import sys
from pathlib import Path

import numpy as np

RATE = 44100
SECONDS = 2.8
MAX_PEAK = 0.5
NOTES = {42: "F#2", 45: "A2", 48: "C3", 51: "D#3", 54: "F#3", 57: "A3", 60: "C4", 63: "D#4",
         66: "F#4", 69: "A4", 72: "C5", 75: "D#5", 78: "F#5", 81: "A5"}


def load(path):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", str(path), "-ac", "1", "-ar", str(RATE), "-f", "f32le", "-"],
                         check=True, capture_output=True).stdout
    return np.frombuffer(raw, dtype="<f4").astype(np.float64)


def cents_off(signal, midi):
    """Scarto in centesimi, misurato sul parziale più forte tra i primi due."""
    part = signal[int(0.1 * RATE):int(1.6 * RATE)]
    size = 1 << 19
    spectrum = np.abs(np.fft.rfft(part * np.hanning(len(part)), size))
    f0 = 440 * 2 ** ((midi - 69) / 12)
    best = None
    for harmonic in (1, 2):
        low, high = (int(f0 * harmonic * 2 ** (c / 1200) * size / RATE) for c in (-60, 60))
        peak = low + int(np.argmax(spectrum[low:high]))
        if best is None or spectrum[peak] > best[0]:
            best = (spectrum[peak], 1200 * np.log2(peak * RATE / size / (f0 * harmonic)))
    return best[1]


def save(signal, midi, target):
    """Taglia, accorda, porta al volume comune e scrive un campione."""
    target.mkdir(parents=True, exist_ok=True)
    start = int(np.argmax(np.abs(signal) > 0.02 * np.abs(signal).max()))
    signal = signal[max(0, start - 60):]
    cents = cents_off(signal, midi)
    length = int(SECONDS * RATE)
    positions = np.arange(length) * 2 ** (-cents / 1200)
    signal = np.interp(positions, np.arange(len(signal)), signal)
    signal *= 0.09 / np.sqrt(np.mean(signal[int(0.02 * RATE):int(0.7 * RATE)] ** 2))
    # Una corda pizzicata acuta ha un attacco molto più forte del resto: si abbassa quanto basta a non distorcere.
    signal *= min(1, MAX_PEAK / np.abs(signal).max())
    fade = int(0.4 * RATE)
    signal[-fade:] *= np.linspace(1, 0, fade) ** 2
    signal[:40] *= np.linspace(0, 1, 40)
    print(f"{target.name} {midi}: scarto {cents:+.1f}, residuo {cents_off(signal, midi):+.1f}, picco {np.abs(signal).max():.2f}")
    (target / f"{midi}.pcm").write_bytes((signal * 32767).astype("<i2").tobytes())


if __name__ == "__main__":
    for note, name in NOTES.items():
        save(load(Path(sys.argv[1]) / f"{name}v8.ogg"), note, Path(sys.argv[2]))
