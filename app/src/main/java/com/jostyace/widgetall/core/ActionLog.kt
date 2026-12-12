package com.jostyace.widgetall.core

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Registro en memoria + archivo para auditar cada ejecución. */
object ActionLog {

    private const val MAX_IN_MEMORY = 200
    private val recent = ArrayDeque<String>()

    @Synchronized
    fun record(context: Context, action: Action, result: ExecResult, toggleOn: Boolean?) {
        val suffix = if (action.type == Action.Kind.TOGGLE) " state=${if (toggleOn == true) "ON" else "OFF"}" else ""
        val compact = result.output.trim().replace('\n', ' ').take(400)
        val line = "${stamp()} [${result.backend}] exit=${result.exitCode} ${action.displayLabel()}$suffix :: $compact"
        recent.addFirst(line)
        while (recent.size > MAX_IN_MEMORY) recent.removeLast()
        runCatching {
            val file = File(context.filesDir, "logs/actions.log")
            file.parentFile?.mkdirs()
            file.appendText(line + "\n")
        }
    }

    @Synchronized
    fun recordMessage(context: Context, message: String) {
        val line = "${stamp()} [info] $message"
        recent.addFirst(line)
        while (recent.size > MAX_IN_MEMORY) recent.removeLast()
        runCatching {
            val file = File(context.filesDir, "logs/actions.log")
            file.parentFile?.mkdirs()
            file.appendText(line + "\n")
        }
    }

    @Synchronized
    fun lines(): List<String> = recent.toList()

    @Synchronized
    fun clear() {
        recent.clear()
    }

    private fun stamp(): String =
        SimpleDateFormat("MM-dd HH:mm:ss", Locale.US).format(Date())
}
