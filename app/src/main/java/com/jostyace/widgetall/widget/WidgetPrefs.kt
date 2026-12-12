package com.jostyace.widgetall.widget

import android.content.Context
import android.content.SharedPreferences

/** Vincula cada instancia de widget con una acción y guarda su estado on/off. */
object WidgetPrefs {

    private const val PREFS = "widgetall_instances"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun bind(context: Context, widgetId: Int, actionId: String) {
        prefs(context).edit()
            .putString("action_$widgetId", actionId)
            .putBoolean("state_$widgetId", false)
            .apply()
    }

    fun actionId(context: Context, widgetId: Int): String? =
        prefs(context).getString("action_$widgetId", null)

    fun state(context: Context, widgetId: Int): Boolean =
        prefs(context).getBoolean("state_$widgetId", false)

    fun setState(context: Context, widgetId: Int, value: Boolean) {
        prefs(context).edit().putBoolean("state_$widgetId", value).apply()
    }

    fun clear(context: Context, widgetId: Int) {
        prefs(context).edit()
            .remove("action_$widgetId")
            .remove("state_$widgetId")
            .apply()
    }
}
