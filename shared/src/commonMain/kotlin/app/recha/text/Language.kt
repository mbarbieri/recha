package app.recha.text

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Le lingue dell'app. I testi stanno nel codice, uno accanto all'altro nelle due lingue: [tr] per quelli da mostrare subito,
 * [en] per quelli che restano in memoria e vanno letti nella lingua del momento.
 */
enum class Language(val code: String) {
    ITALIAN("it"), ENGLISH("en");

    companion object {
        /** Quando cambia, le schermate si ridisegnano da sole. */
        var current by mutableStateOf(ITALIAN)

        /** La prima lingua del telefono che l'app conosce, altrimenti l'inglese. [phone] contiene codici come «it» o «it-IT». */
        fun of(phone: List<String>) = phone.firstNotNullOfOrNull { tag -> entries.firstOrNull { it.code == tag.take(2).lowercase() } } ?: ENGLISH
    }
}

/** La lingua scelta nelle Impostazioni. I nomi sono salvati: non vanno cambiati. */
enum class LanguageChoice(val language: Language?) { PHONE(null), ITALIAN(Language.ITALIAN), ENGLISH(Language.ENGLISH) }

fun tr(italian: String, english: String) = if (Language.current == Language.ITALIAN) italian else english

/** Un testo nelle due lingue. */
data class Words(val it: String, val en: String) {
    val text get() = tr(it, en)
}

infix fun String.en(english: String) = Words(this, english)

/** «1, 3 e 5» */
fun List<String>.joined() = if (size < 2) joinToString() else dropLast(1).joinToString(", ") + tr(" e ", " and ") + last()

/** Le virgolette usate nella lingua del momento. */
fun quoted(text: String) = tr("«$text»", "“$text”")

/** I numeri romani degli accordi e, in inglese, i nomi dei modi non cambiano mai. */
private val FIXED = Regex("^([IViv]+7?|Lydian|Mixolydian|Dorian|Phrygian|Locrian)\\b")

/** Un nome o un titolo dentro una frase, senza maiuscola iniziale. */
fun String.midSentence() = if (FIXED.containsMatchIn(this)) this else replaceFirstChar { it.lowercase() }
