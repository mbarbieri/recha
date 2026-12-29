package app.recha.lesson

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Tema chiaro o scuro, scelto nelle Impostazioni. I nomi sono salvati: non vanno cambiati.
 * Sul web li legge anche `index.html`, prima che l'app sia pronta.
 */
enum class Appearance(val dark: Boolean?) {
    PHONE(null), LIGHT(false), DARK(true);

    companion object {
        /** Quando cambia, le schermate si ridisegnano da sole. */
        var current by mutableStateOf(PHONE)
    }
}
