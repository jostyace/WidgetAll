package com.jostyace.widgetall.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import com.jostyace.widgetall.core.Action
import com.jostyace.widgetall.core.ActionLog
import com.jostyace.widgetall.core.ActionStore
import com.jostyace.widgetall.core.Executor

/** Punto de entrada cuando se toca un widget. */
class RunReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val widgetId = intent.getIntExtra(EXTRA_WIDGET_ID, -1)
        val actionId = intent.getStringExtra(EXTRA_ACTION_ID)
        val action = ActionStore.find(actionId)

        if (action == null) {
            openConfig(context, widgetId)
            return
        }

        val pending = goAsync()
        Thread {
            try {
                val target = if (action.type == Action.Kind.TOGGLE) {
                    !WidgetPrefs.state(context, widgetId)
                } else {
                    null
                }
                val result = Executor.run(context, action, target)
                if (action.type == Action.Kind.TOGGLE && widgetId > 0) {
                    WidgetPrefs.setState(context, widgetId, target == true)
                }
                ActionWidgetProvider.refresh(context, widgetId)
                if (!result.ok) {
                    Handler(Looper.getMainLooper()).post {
                        Toast.makeText(
                            context.applicationContext,
                            "Error: ${result.output.take(120)}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            } catch (t: Throwable) {
                Log.e(TAG, "run failed", t)
                ActionLog.recordMessage(context, "fallo ejecutando ${action.id}: ${t.message}")
            } finally {
                pending.finish()
            }
        }.start()
    }

    private fun openConfig(context: Context, widgetId: Int) {
        val intent = Intent(context, ActionWidgetConfigActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (widgetId > 0) putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        }
        runCatching { context.startActivity(intent) }
    }

    companion object {
        const val TAG = "WidgetAll"
        const val EXTRA_ACTION_ID = "action_id"
        const val EXTRA_WIDGET_ID = "widget_id"
    }
}
