@file:OptIn(ExperimentalWasmJsInterop::class)

package app.recha

import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsAny
import kotlin.js.JsName
import org.khronos.webgl.Float32Array

/** Ciò che sa fare solo il browser: sta in `resources/ponte.js`. */
@JsName("ponte")
external object Bridge : JsAny {
    /** I campioni a 44.100 Hz tra -1 e 1, o null se il file non si può caricare. */
    fun loadSample(path: String, done: (Float32Array?) -> Unit)
    fun play(samples: Float32Array)

    /** Secondi già usciti dall'altoparlante, negativi se non sta suonando niente. */
    fun position(): Double
    fun stop()

    fun openMicrophone(done: (Boolean) -> Unit)

    /** Riempie [window] con gli ultimi campioni sentiti, a 44.100 Hz. */
    fun readMicrophone(window: Float32Array)
    fun closeMicrophone()

    /** Fa salvare un file di testo. Se si rinuncia, [done] non viene chiamata. */
    fun saveFile(name: String, text: String, done: (Boolean) -> Unit)

    /** Fa scegliere un file e ne passa il testo, o null se è più grande di [limit] byte o non si legge. */
    fun openFile(limit: Int, done: (String?) -> Unit)

    /** I progressi portati dal vecchio indirizzo, nel formato del file, o null se non ce ne sono di nuovi. */
    fun arrived(): String?

    /** I progressi arrivati sono stati presi o rifiutati: non vanno proposti di nuovo. */
    fun settled()

    /** I nomi di tutti i valori salvati, uno per riga. */
    fun keys(): String
    fun read(key: String): String?
    fun write(key: String, value: String)
    fun remove(key: String)

    /** Vero se qualche valore non si è potuto salvare e resta solo in memoria. */
    fun cannotSave(): Boolean

    /** Accende o spegne le statistiche di Umami, qui e nelle pagine del sito. */
    fun setStatistics(on: Boolean)

    /** Un evento per Umami. [track] vuoto e [stage] 0 vogliono dire che non c'è un percorso o un livello preciso. */
    fun sendStatistic(name: String, kind: String, track: String, stage: Int)

    /** Le lingue del browser, separate da virgole. */
    fun languages(): String
    fun setLanguage(code: String)

    /** Il colore della pagina intorno all'app e della barra del browser. */
    fun setDark(dark: Boolean)
    fun uptimeMillis(): Double
    fun onVisible(changed: (Boolean) -> Unit)
    fun onBack(pressed: () -> Unit)

    /** Prepara il browser a segnalare il prossimo «indietro» invece di uscire. */
    fun holdBack()

    /** Non c'è più niente da chiudere: il prossimo «indietro» esce dall'app. */
    fun releaseBack()

    /** Vero in Safari su iPhone e iPad, prima di aggiungere Recha alla schermata Home. */
    fun needsInstall(): Boolean
    /** Lo spazio della barra in fondo allo schermo degli iPhone, in punti. */
    fun bottomInset(): Double
    fun ready()
}
