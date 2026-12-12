package com.jostyace.widgetall.core

import android.content.Context
import android.os.FileObserver
import android.util.Log
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Fuente única de verdad: un archivo actions.json en almacenamiento compartido
 * que la app observa y recarga en caliente. Se puede editar desde la app o
 * desde OpenCode (misma carpeta, mismo git).
 */
object ActionStore {

    private const val TAG = "WidgetAll"
    private const val FILE_NAME = "actions.json"

    @Volatile
    var actions: List<Action> = emptyList()
        private set

    @Volatile
    var storeDir: File? = null
        private set

    @Volatile
    var lastError: String? = null
        private set

    private var context: Context? = null
    private var observer: FileObserver? = null
    private val listeners = CopyOnWriteArrayList<() -> Unit>()

    fun init(context: Context) {
        val app = context.applicationContext
        this.context = app
        if (storeDir == null) {
            storeDir = Privileges.scriptDir(app)
        }
        ensureSeedFile()
        load()
        startWatch()
    }

    fun reload(): Boolean {
        val changed = load()
        notifyListeners()
        return changed
    }

    fun find(id: String?): Action? = actions.firstOrNull { it.id == id }

    fun save(newActions: List<Action>) {
        actions = newActions
        writeFile()
        notifyListeners()
    }

    fun addListener(listener: () -> Unit) {
        listeners.addIfAbsent(listener)
    }

    fun removeListener(listener: () -> Unit) {
        listeners.remove(listener)
    }

    fun file(): File? = storeDir?.let { File(it, FILE_NAME) }

    private fun ensureSeedFile() {
        val target = file() ?: return
        if (!target.exists()) {
            runCatching {
                target.parentFile?.mkdirs()
                target.writeText(Defaults.json)
            }.onFailure { lastError = "No se pudo crear actions.json: ${it.message}" }
        }
    }

    private fun load(): Boolean {
        val target = file() ?: return false
        if (!target.exists()) {
            ensureSeedFile()
        }
        return runCatching {
            val text = target.readText()
            if (text.isBlank()) {
                actions = emptyList()
                lastError = "actions.json vacío"
                notifyListeners()
                return true
            }
            val parsed = decodeActionFile(text)
            val changed = parsed != actions
            actions = parsed
            lastError = null
            if (changed) notifyListeners()
            changed
        }.onFailure {
            lastError = "JSON inválido: ${it.message?.take(200)}"
            Log.e(TAG, "load failed", it)
        }.getOrDefault(false)
    }

    private fun writeFile() {
        val target = file() ?: return
        runCatching {
            target.parentFile?.mkdirs()
            target.writeText(encodeActionFile(actions))
            lastError = null
        }.onFailure { lastError = "No se pudo guardar: ${it.message}" }
    }

    @Suppress("DEPRECATION")
    private fun startWatch() {
        val dir = storeDir ?: return
        observer?.stopWatching()
        observer = object : FileObserver(
            dir.absolutePath,
            CREATE or MODIFY or CLOSE_WRITE or MOVED_TO or DELETE
        ) {
            override fun onEvent(event: Int, path: String?) {
                if (path == null || path.endsWith(FILE_NAME)) {
                    Log.d(TAG, "file event $event on $path")
                    reload()
                }
            }
        }.also { it.startWatching() }
    }

    private fun notifyListeners() {
        listeners.forEach { listener ->
            runCatching { listener() }
        }
    }
}
