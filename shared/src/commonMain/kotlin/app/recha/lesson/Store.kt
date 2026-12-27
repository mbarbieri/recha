package app.recha.lesson

/** Dove restano i progressi: le preferenze su Android, lo spazio del browser sul web. */
interface Store {
    fun contains(key: String): Boolean
    fun getInt(key: String, default: Int): Int
    fun getBoolean(key: String, default: Boolean): Boolean
    fun getString(key: String, default: String?): String?
    fun getStringSet(key: String, default: Set<String>): Set<String>
    fun edit(changes: Editor.() -> Unit)

    /** Le lingue scelte sul dispositivo, dalla preferita, come «it-IT». */
    fun phoneLanguages(): List<String>

    interface Editor {
        fun putInt(key: String, value: Int)
        fun putBoolean(key: String, value: Boolean)
        fun putString(key: String, value: String)
        fun putStringSet(key: String, value: Set<String>)
        fun remove(key: String)
    }
}
