package com.jostyace.widgetall.core

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast

/** Ejecuta los pasos de una acción en el hilo actual (siempre en background). */
object Executor {

    private const val TAG = "WidgetAll"

    fun run(context: Context, action: Action, toggleOn: Boolean?): ExecResult {
        val steps = action.stepsFor(toggleOn)
        if (steps.isEmpty()) {
            val result = ExecResult(-1, "La acción no tiene pasos", "none")
            ActionLog.record(context, action, result, toggleOn)
            return result
        }

        val output = StringBuilder()
        var exit = 0
        var backend = "none"

        for (step in steps) {
            when (step) {
                is Step.Shell -> {
                    val result = Privileges.runShell(step.cmd, step.timeoutSec, action.privilege)
                    backend = result.backend
                    if (result.output.isNotBlank()) output.append(result.output.trim()).append('\n')
                    if (result.exitCode != 0) exit = result.exitCode
                }

                is Step.ToastStep -> toast(context, step.text)

                is Step.Wait -> {
                    runCatching { Thread.sleep(step.ms.coerceAtLeast(0L)) }
                }
            }
        }

        val final = ExecResult(exit, output.toString().trim(), backend)
        ActionLog.record(context, action, final, toggleOn)
        Log.d(TAG, "run ${action.id} -> exit=$exit backend=$backend")
        return final
    }

    fun runAsync(context: Context, action: Action, toggleOn: Boolean?, onDone: (ExecResult) -> Unit = {}) {
        Thread {
            val result = run(context, action, toggleOn)
            Handler(Looper.getMainLooper()).post { onDone(result) }
        }.start()
    }

    private fun toast(context: Context, text: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context.applicationContext, text, Toast.LENGTH_SHORT).show()
        }
    }
}
