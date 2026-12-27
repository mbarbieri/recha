"""Prepara i campioni della chitarra elettrica usata nel percorso blues.

Uso: python3 prepara_chitarra.py <cartella electric-guitar-FSBS-clean> <cartella assets>

Le registrazioni sono di FreePats, «Electric Guitar FSBS (clean)»: una Fender vera suonata attraverso un amplificatore,
di pubblico dominio (CC0). Si scaricano da https://github.com/freepats/electric-guitar-FSBS-clean.
Vengono accordate e portate allo stesso volume come quelle di pianoforte.
"""
import sys
from pathlib import Path

from prepara_campioni import load, save

# La nota e la corda di ogni registrazione. L'altezza è scritta anche in SampleRenderer.kt.
NOTES = {41: "F2_s1", 45: "A2_s2", 48: "C3_s2", 52: "E3_s3", 55: "G3_s4", 59: "B3_s5",
         64: "E4_s6", 67: "G4_s6", 71: "B4_s6", 74: "D5_s6", 77: "F5_s6"}

for note, name in NOTES.items():
    save(load(Path(sys.argv[1]) / "samples" / "bridge" / f"{name}_01.flac"), note, Path(sys.argv[2]) / "electric")
