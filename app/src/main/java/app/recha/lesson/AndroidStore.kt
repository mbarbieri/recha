package app.recha.lesson

import android.content.Context
import android.content.SharedPreferences

/** I progressi salvati dalle versioni precedenti stanno in «progressi»: il nome non va cambiato. */
class AndroidStore(context: Context) : Store {
    private val resources = context.resources
    private val preferences = context.getSharedPreferences("progressi", Context.MODE_PRIVATE)

    override fun keys() = preferences.all.keys.toSet()
    override fun contains(key: String) = preferences.contains(key)
    override fun getInt(key: String, default: Int) = preferences.getInt(key, default)
    override fun getBoolean(key: String, default: Boolean) = preferences.getBoolean(key, default)
    override fun getString(key: String, default: String?) = preferences.getString(key, default)
    override fun getStringSet(key: String, default: Set<String>) = preferences.getStringSet(key, null) ?: default
    override fun edit(changes: Store.Editor.() -> Unit) = preferences.edit().also { AndroidEditor(it).changes() }.apply()

    override fun phoneLanguages() = resources.configuration.locales.let { phone -> List(phone.size()) { phone[it].toLanguageTag() } }

    private class AndroidEditor(private val editor: SharedPreferences.Editor) : Store.Editor {
        override fun putInt(key: String, value: Int) { editor.putInt(key, value) }
        override fun putBoolean(key: String, value: Boolean) { editor.putBoolean(key, value) }
        override fun putString(key: String, value: String) { editor.putString(key, value) }
        override fun putStringSet(key: String, value: Set<String>) { editor.putStringSet(key, value) }
        override fun remove(key: String) { editor.remove(key) }
    }
}
