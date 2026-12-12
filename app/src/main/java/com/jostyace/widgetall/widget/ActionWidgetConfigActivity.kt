package com.jostyace.widgetall.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jostyace.widgetall.core.Action
import com.jostyace.widgetall.core.ActionStore
import com.jostyace.widgetall.ui.WidgetAllTheme

class ActionWidgetConfigActivity : ComponentActivity() {

    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)

        widgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        ActionStore.init(this)

        setContent {
            WidgetAllTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Picker(
                        actions = ActionStore.actions,
                        onPick = { bind(it) },
                        onCancel = { finish() }
                    )
                }
            }
        }
    }

    private fun bind(action: Action) {
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            WidgetPrefs.bind(this, widgetId, action.id)
            ActionWidgetProvider.refresh(this, widgetId)
        }
        setResult(
            RESULT_OK,
            Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        )
        finish()
    }

    @Composable
    private fun Picker(
        actions: List<Action>,
        onPick: (Action) -> Unit,
        onCancel: () -> Unit
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
            Text(
                text = "Elige la acción del widget",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Puedes crear más acciones desde la app y recargarlas sin reinstalar.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))

            if (actions.isEmpty()) {
                Text(
                    text = "Aún no hay acciones. Abre WidgetAll y crea la primera.",
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(actions, key = { it.id }) { action ->
                        OutlinedButton(
                            onClick = { onPick(action) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = action.displayLabel() +
                                    if (action.type == Action.Kind.TOGGLE) "  ·  switch" else ""
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Button(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
                Text("Cancelar")
            }
        }
    }
}
