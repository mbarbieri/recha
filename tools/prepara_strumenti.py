"""Prepara i campioni di chitarra, vibrafono e clarinetto della sessione quotidiana.

Uso: python3 prepara_strumenti.py <FluidR3_GM.sf2> <cartella assets>

Serve fluidsynth. Suona ogni nota con la raccolta di suoni FluidR3 (licenza MIT) e la prepara
come i campioni di pianoforte: stessa intonazione, stessa durata, stesso volume.
"""
import struct
import subprocess
import sys
import tempfile
from pathlib import Path

from prepara_campioni import load, save

# Numero dello strumento nello standard General MIDI, contando da zero.
PROGRAMS = {"guitar": 24, "vibraphone": 11, "clarinet": 71}
NOTES = range(42, 85, 6)


def midi_file(program, note):
    """Una sola nota tenuta quattro secondi: 480 impulsi per battito, 120 battiti al minuto."""
    held = bytes([0x9E, 0x00])  # 3840 impulsi
    events = bytes([0, 0xC0, program, 0, 0x90, note, 90]) + held + bytes([0x80, note, 0, 0, 0xFF, 0x2F, 0])
    return b"MThd" + struct.pack(">IHHH", 6, 0, 1, 480) + b"MTrk" + struct.pack(">I", len(events)) + events


for name, program in PROGRAMS.items():
    for note in NOTES:
        with tempfile.TemporaryDirectory() as folder:
            source, audio = Path(folder) / "nota.mid", Path(folder) / "nota.wav"
            source.write_bytes(midi_file(program, note))
            subprocess.run(["fluidsynth", "-ni", "-R", "0", "-C", "0", "-g", "0.8", "-r", "44100", "-F", audio, sys.argv[1], source],
                           check=True, capture_output=True)
            save(load(audio), note, Path(sys.argv[2]) / name)
