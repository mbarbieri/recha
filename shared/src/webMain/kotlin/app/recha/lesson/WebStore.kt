package app.recha.lesson

import app.recha.Bridge

/** I progressi nello spazio del browser, sul dispositivo. */
class WebStore : Store {
    override fun contains(key: String) = Bridge.read(key) != null
    override fun getInt(key: String, default: Int) = Bridge.read(key)?.toIntOrNull() ?: default
    override fun getBoolean(key: String, default: Boolean) = Bridge.read(key)?.toBooleanStrictOrNull() ?: default
    override fun getString(key: String, default: String?) = Bridge.read(key) ?: default
    override fun getStringSet(key: String, default: Set<String>) = Bridge.read(key)?.split(",")?.filter { it.isNotEmpty() }?.toSet() ?: default
    override fun edit(changes: Store.Editor.() -> Unit) = Editor.changes()
    override fun phoneLanguages() = Bridge.languages().split(",")

    private object Editor : Store.Editor {
        override fun putInt(key: String, value: Int) = Bridge.write(key, value.toString())
        override fun putBoolean(key: String, value: Boolean) = Bridge.write(key, value.toString())
        override fun putString(key: String, value: String) = Bridge.write(key, value)
        override fun putStringSet(key: String, value: Set<String>) = Bridge.write(key, value.sorted().joinToString(","))
        override fun remove(key: String) = Bridge.remove(key)
    }
}
