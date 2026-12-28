package app.recha.lesson

/** Dove restano i progressi: le preferenze su Android, lo spazio del browser sul web. */
interface Store {
    fun keys(): Set<String>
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

/** Un posto che conserva solo testi, come lo spazio del browser. */
abstract class TextStore : Store {
    protected abstract fun read(key: String): String?
    protected abstract fun write(key: String, value: String)
    protected abstract fun remove(key: String)

    override fun contains(key: String) = read(key) != null
    override fun getInt(key: String, default: Int) = read(key)?.toIntOrNull() ?: default
    override fun getBoolean(key: String, default: Boolean) = read(key)?.toBooleanStrictOrNull() ?: default
    override fun getString(key: String, default: String?) = read(key) ?: default
    override fun getStringSet(key: String, default: Set<String>) = read(key)?.split(",")?.filter { it.isNotEmpty() }?.toSet() ?: default
    override fun edit(changes: Store.Editor.() -> Unit) = editor.changes()

    private val editor = object : Store.Editor {
        override fun putInt(key: String, value: Int) = write(key, value.toString())
        override fun putBoolean(key: String, value: Boolean) = write(key, value.toString())
        override fun putString(key: String, value: String) = write(key, value)
        override fun putStringSet(key: String, value: Set<String>) = write(key, value.sorted().joinToString(","))
        override fun remove(key: String) = this@TextStore.remove(key)
    }
}
