# Recia

App Android per allenare l'orecchio relativo. Questo è il primo prototipo: tre esercizi dei livelli 1 e 2.

- **Che forma ha?** Tre note: la melodia sale, scende, sale e scende, scende e sale?
- **Che numero è?** Cadenza I–IV–V–I, poi una nota: è 1, 3 o 5?
- **Ricostruisci.** Cadenza, poi una breve melodia da rimettere in ordine.

## Compilare

Servono JDK 17 o successivo e Android SDK 36. Android Studio apre direttamente questa cartella.

    ./gradlew :app:assembleRelease      # APK in app/build/outputs/apk/release
    ./gradlew :app:testDebugUnitTest    # test; le schermate finiscono in app/build/schermate

## Com'è fatto

- `music/`: gradi, melodie, cadenze. Per passare dai numeri a do, mi, sol si cambia `DegreeNames.current`.
- `audio/`: `PianoRenderer` crea l'audio dai campioni, `Player` lo riproduce e dice quale nota sta suonando.
- `exercise/`: generazione delle domande e spiegazioni degli errori.
- `lesson/`: struttura della lezione, gradini, giorni di fila.
- Una risposta si conferma toccandola. Se è giusta si passa da soli alla domanda dopo (`CONFIRMATION_MILLIS`), se è sbagliata si resta a confrontare.
- `ui/`: schermate in Jetpack Compose.
- `tools/prepara_campioni.py`: rigenera i campioni di pianoforte in `assets/piano`.

`app/prototipo.keystore` è una chiave di prova con password pubblica: serve ad aggiornare il prototipo
senza disinstallarlo. Per pubblicare l'app va creata una chiave privata, fuori dal codice.

## Crediti

- Pianoforte: Salamander Grand Piano V3 di Alexander Holm, [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/).
  Campioni accorciati, accordati e portati allo stesso volume.
- Caratteri: Fredoka e Figtree, SIL Open Font License 1.1 (testi in `licenze/`).
