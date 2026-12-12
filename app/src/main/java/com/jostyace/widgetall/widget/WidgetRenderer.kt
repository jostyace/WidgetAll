package com.jostyace.widgetall.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.jostyace.widgetall.R
import com.jostyace.widgetall.core.Action
import com.jostyace.widgetall.core.ActionStore

/** Construye las vistas del widget. Un único provider sirve instancias ilimitadas. */
object WidgetRenderer {

    fun iconFor(name: String): Int = when (name) {
        "freeze" -> R.drawable.ic_freeze
        "fire" -> R.drawable.ic_fire
        "server" -> R.drawable.ic_server
        "power" -> R.drawable.ic_power
        else -> R.drawable.ic_bolt
    }

    fun render(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val actionId = WidgetPrefs.actionId(context, widgetId)
        val action = ActionStore.find(actionId)
        val isToggle = action?.type == Action.Kind.TOGGLE
        val isOn = WidgetPrefs.state(context, widgetId)

        val layout = when {
            action == null -> R.layout.widget_button
            isToggle && isOn -> R.layout.widget_toggle_on
            isToggle -> R.layout.widget_toggle_off
            else -> R.layout.widget_button
        }

        val views = RemoteViews(context.packageName, layout)
        views.setTextViewText(
            R.id.widget_label,
            action?.displayLabel() ?: context.getString(R.string.widget_configure)
        )
        views.setImageViewResource(R.id.widget_icon, iconFor(action?.icon ?: "bolt"))
        if (isToggle) {
            views.setTextViewText(
                R.id.widget_state,
                context.getString(if (isOn) R.string.state_on else R.string.state_off)
            )
        }

        views.setOnClickPendingIntent(R.id.widget_root, clickIntent(context, actionId, widgetId))
        manager.updateAppWidget(widgetId, views)
    }

    private fun clickIntent(context: Context, actionId: String?, widgetId: Int): PendingIntent {
        val intent = Intent(context, RunReceiver::class.java).apply {
            putExtra(RunReceiver.EXTRA_ACTION_ID, actionId)
            putExtra(RunReceiver.EXTRA_WIDGET_ID, widgetId)
        }
        var flags = PendingIntent.FLAG_UPDATE_CURRENT
        if (Build.VERSION.SDK_INT >= 23) flags = flags or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, widgetId, intent, flags)
    }

    fun allWidgetIds(context: Context): IntArray =
        AppWidgetManager.getInstance(context).getAppWidgetIds(
            ComponentName(context, ActionWidgetProvider::class.java)
        )
}
