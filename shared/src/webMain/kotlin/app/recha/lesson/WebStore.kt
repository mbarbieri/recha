package app.recha.lesson

import app.recha.Bridge

/** I progressi nello spazio del browser, sul dispositivo. */
class WebStore : TextStore() {
    override fun keys() = Bridge.keys().split("\n").filter { it.isNotEmpty() }.toSet()
    override fun read(key: String) = Bridge.read(key)
    override fun write(key: String, value: String) = Bridge.write(key, value)
    override fun remove(key: String) = Bridge.remove(key)
    override fun phoneLanguages() = Bridge.languages().split(",")
}
