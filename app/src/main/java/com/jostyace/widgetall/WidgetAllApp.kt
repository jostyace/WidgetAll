package com.jostyace.widgetall

import android.app.Application
import com.jostyace.widgetall.core.ActionStore
import com.jostyace.widgetall.core.Privileges
import com.jostyace.widgetall.widget.ActionWidgetProvider

class WidgetAllApp : Application() {

    override fun onCreate() {
        super.onCreate()
        ActionStore.init(this)
        Privileges.refresh(this)
        ActionStore.addListener { ActionWidgetProvider.updateAll(this) }
    }
}
