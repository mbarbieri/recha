package app.recha.lesson

import app.recha.Bridge

class WebFiles(private val model: AppViewModel) : Files {
    override fun export(name: String) = Bridge.saveFile(name, model.backup().text, model::onExported)
    override fun import() = Bridge.openFile(Files.MAX_BYTES, model::onFileRead)
}
