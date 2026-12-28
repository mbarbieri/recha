package app.recha.lesson

/**
 * La scelta dei file, che ogni dispositivo fa a modo suo. Il risultato arriva ad [AppViewModel] e non alla schermata:
 * su Android l'app può essere chiusa mentre si sceglie, e al ritorno la schermata non è più quella di prima.
 */
interface Files {
    /** Fa scegliere dove salvare i progressi, poi chiama [AppViewModel.onExported]. Se si rinuncia non succede niente. */
    fun export(name: String)

    /** Fa scegliere un file, poi chiama [AppViewModel.onFileRead]. Se si rinuncia non succede niente. */
    fun import()

    companion object {
        /** Un file di progressi è molto più piccolo: oltre questa misura non si legge nemmeno. */
        const val MAX_BYTES = 1_000_000

        val none = object : Files {
            override fun export(name: String) = Unit
            override fun import() = Unit
        }
    }
}
