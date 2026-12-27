# Recia

App Android per allenare l'orecchio relativo. La versione 0.10 contiene tutti gli otto livelli del percorso: 1 (Suoni), 2 (Casa), 3 (Primi gradi), 4 (Scala maggiore), 5 (Intervalli), 6 (Accordi), 7 (Minore e colori) e 8 (Musica reale). Chi li finisce trova la sessione quotidiana.

- **Lezione di oggi:** 12 domande scelte in base ai progressi. Prima il ripasso, poi un esercizio nuovo, poi domande miste.
- **Sfida del giorno:** cinque domande sugli esercizi già incontrati, una volta al giorno.
- **Ripassi:** un'abilità acquisita torna dopo 1, 3, 7, 14 e 30 giorni; un errore la riporta al giorno dopo.
- **Test iniziale:** facoltativo, 12 domande all'ultimo gradino di un livello. Con 10 giuste il livello si salta e si prova il successivo;
  al terzo errore il test finisce. Le abilità saltate tornano nei ripassi.
- **Sessione quotidiana:** dopo il livello 8, 12 domande nuove ogni giorno: quattro di ripasso, quattro sul tema della settimana,
  due miste e due di musica reale. Strumento e tonalità cambiano sempre. Ogni tema ha quattro gradini di difficoltà (più veloce, più lungo):
  si sale dopo tre risposte giuste di fila, si scende a ogni errore. In fondo al Percorso si può provare senza toccare i progressi.
- **Serie di giorni:** basta la lezione o la sfida, e un giorno di riposo a settimana non la interrompe.

Alcuni esercizi:

- **Che forma ha?** Tre note: la melodia sale, scende, sale e scende, scende e sale?
- **Che numero è?** Cadenza I–IV–V–I, poi una nota: è 1, 3 o 5?
- **Ricostruisci.** Cadenza, poi una breve melodia da rimettere in ordine.
- **Da 1 a 5.** Cadenza, poi una nota: quale dei primi cinque gradi della scala è?
- **Batti il ritmo.** Una battuta di semiminime e crome da ripetere toccando lo schermo. Conta il rapporto tra i tocchi, non la velocità.
- **Quale nota manca?** Cadenza, poi una scala che salta un grado: quale?
- **Ricostruisci la melodia.** Cadenza, poi da tre a cinque note su tutta la scala, da riscrivere con le tessere da 1 a 7.
- **Intervalli in salita, in discesa, insieme.** Due note: seconda, terza, quinta? All'inizio aiutano delle canzoni di riferimento.
- **Segui la voce alta, segui il basso.** Due accordi: la voce indicata sale, resta o scende?
- **Quale accordo è?** Cadenza, poi un accordo: I, IV o V?
- **Ricostruisci il giro.** Cadenza, poi tre o quattro accordi da rimettere in fila seguendo il basso.
- **Completa il giro.** Quattro accordi, in maggiore o in minore: ne manca uno, quale?
- **Tra un grado e l'altro.** Cadenza, poi una nota fuori scala: è il ♭3, il ♯4 o il ♭7?
- **Dove va casa?** La musica cambia tonalità: su quale grado della vecchia scala è la casa nuova?
- **Trascrivi il frammento.** Da cinque a otto note di una melodia celebre, da scrivere con i numeri.

## Compilare

Servono JDK 17 o successivo e Android SDK 36. Android Studio apre direttamente questa cartella.

    ./gradlew :app:assembleRelease      # APK in app/build/outputs/apk/release
    ./gradlew :app:testDebugUnitTest    # test; le schermate finiscono in app/build/schermate

## Com'è fatto

- `music/`: gradi, melodie, cadenze, ritmi, accordi, intervalli con le loro canzoni, melodie celebri da trascrivere (`Phrase.kt`). Tutti i brani sono di pubblico dominio. Per passare dai numeri a do, mi, sol si cambia `DegreeNames.current`.
- `audio/`: `SampleRenderer` crea l'audio dai campioni, `Player` lo riproduce e dice quale nota sta suonando.
- `exercise/`: elenco degli esercizi (le domande dei livelli 7 e 8 sono in `MinorQuestions.kt` e `RealMusicQuestions.kt`), generazione delle domande e spiegazioni degli errori.
- `lesson/`: `LessonPlan` sceglie che cosa fare oggi, `Progress` salva gradini, ripassi e giorni.
- `lesson/DailySession.kt`: temi, difficoltà e domande della sessione quotidiana.
- `audio/Microphone.kt`: altezza della voce per «Canta casa». L'audio non viene salvato.
- Una risposta si conferma toccandola. Se è giusta si passa da soli alla domanda dopo (`CONFIRMATION_MILLIS`), se è sbagliata si resta a confrontare.
- `ui/`: schermate in Jetpack Compose.
- `tools/prepara_campioni.py`: rigenera i campioni di pianoforte in `assets/piano`. `tools/prepara_strumenti.py` fa lo stesso con chitarra, vibrafono e clarinetto.

`app/prototipo.keystore` è una chiave di prova con password pubblica: serve ad aggiornare il prototipo
senza disinstallarlo. Per pubblicare l'app va creata una chiave privata, fuori dal codice.

## Crediti

- Pianoforte: Salamander Grand Piano V3 di Alexander Holm, [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/).
  Campioni accorciati, accordati e portati allo stesso volume.
- Chitarra, vibrafono e clarinetto: FluidR3 di Frank Wen, licenza MIT (testo in `licenze/`), suonati con fluidsynth e preparati allo stesso modo.
- Caratteri: Fredoka e Figtree, SIL Open Font License 1.1 (testi in `licenze/`).
