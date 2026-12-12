package com.jostyace.widgetall.core

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import java.io.File
import java.util.concurrent.TimeUnit

data class ExecResult(
    val exitCode: Int,
    val output: String,
    val backend: String
) {
    val ok: Boolean get() = exitCode == 0
}

/**
 * Capa de privilegios. M1 implementa root real y sandbox de app.
 * El backend de Shizuku (uid 2000) se conecta en M3 sobre esta misma interfaz.
 */
object Privileges {

    private const val SHIZUKU_PKG = "moe.shizuku.privileged.api"

    @Volatile
    private var rootChecked: Boolean = false

    @Volatile
    private var rootAvailable: Boolean = false

    @Volatile
    private var shizukuChecked: Boolean = false

    @Volatile
    private var shizukuAvailable: Boolean = false

    fun hasRoot(): Boolean {
        if (rootChecked) return rootAvailable
        synchronized(this) {
            if (!rootChecked) {
                rootAvailable = commandExists("su")
                rootChecked = true
            }
        }
        return rootAvailable
    }

    /**
     * Fuerza una comprobación real de root: ejecuta `su -c id`, lo que hace que
     * Magisk/KernelSU muestre el diálogo de concesión si aún no lo ha hecho.
     */
    fun probeRoot(): ExecResult {
        val result = exec(listOf("su", "-c", "id"), 25, "root")
        if (result.ok) {
            rootChecked = true
            rootAvailable = true
        }
        return result
    }

    fun hasShizuku(context: Context): Boolean {
        if (shizukuChecked) return shizukuAvailable
        synchronized(this) {
            if (!shizukuChecked) {
                shizukuAvailable = try {
                    context.packageManager.getPackageInfo(SHIZUKU_PKG, 0)
                    true
                } catch (_: PackageManager.NameNotFoundException) {
                    false
                }
                shizukuChecked = true
            }
        }
        return shizukuAvailable
    }

    fun refresh(context: Context) {
        rootChecked = false
        shizukuChecked = false
        hasRoot()
        hasShizuku(context)
    }

    fun describe(context: Context): String {
        val mode = when {
            hasRoot() && hasShizuku(context) -> "root + Shizuku"
            hasRoot() -> "root (su)"
            hasShizuku(context) -> "Shizuku detectado (backend en M3)"
            else -> "sandbox (uid app)"
        }
        val storage = if (Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager()) {
            "almacenamiento compartido"
        } else {
            "almacenamiento privado"
        }
        return "$mode · $storage"
    }

    /**
     * Ejecuta un comando shell. Usa root cuando la acción lo pide (o AUTO con root
     * disponible); si no, cae al sandbox de la app.
     */
    fun runShell(cmd: String, timeoutSec: Int, privilege: Action.Privilege): ExecResult {
        val wantsRoot = when (privilege) {
            Action.Privilege.ROOT, Action.Privilege.AUTO -> true
            else -> false
        }
        if (wantsRoot && hasRoot()) {
            val rootResult = exec(listOf("su", "-c", cmd), timeoutSec, "root")
            if (rootResult.ok || !looksLikeDenied(rootResult.output)) return rootResult
        }
        return exec(listOf("sh", "-c", cmd), timeoutSec, "app")
    }

    private fun looksLikeDenied(output: String): Boolean {
        val lower = output.lowercase()
        return lower.contains("permission denied") || lower.contains("not allowed")
    }

    private fun commandExists(bin: String): Boolean =
        exec(listOf("sh", "-c", "command -v $bin"), 3, "probe").output.isNotBlank()

    private fun exec(argv: List<String>, timeoutSec: Int, backend: String): ExecResult {
        return try {
            val process = ProcessBuilder(argv).redirectErrorStream(true).start()
            val buffer = StringBuilder()
            val reader = Thread {
                try {
                    process.inputStream.bufferedReader().use { r -> buffer.append(r.readText()) }
                } catch (_: Throwable) {
                    // el proceso puede morir mientras leemos
                }
            }
            reader.start()
            val finished = process.waitFor(timeoutSec.coerceAtLeast(1).toLong(), TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                reader.join(1000)
                ExecResult(-1, buffer.toString() + "\n[timeout ${timeoutSec}s]", backend)
            } else {
                reader.join(2000)
                ExecResult(process.exitValue(), buffer.toString(), backend)
            }
        } catch (t: Throwable) {
            ExecResult(-1, "ERROR: ${t.message}", backend)
        }
    }

    /** Ruta de trabajo preferida para scripts: almacenamiento compartido o privado. */
    fun scriptDir(context: Context): File {
        val external = File("/storage/emulated/0/WidgetAll")
        val canUseExternal = Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager()
        if (canUseExternal) {
            runCatching {
                if (!external.exists()) external.mkdirs()
                if (external.isDirectory && external.canWrite()) return external
            }
        }
        return File(context.filesDir, "WidgetAll").also { it.mkdirs() }
    }
}
