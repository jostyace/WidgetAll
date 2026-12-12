package com.jostyace.widgetall.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jostyace.widgetall.core.Action
import com.jostyace.widgetall.core.ActionLog
import com.jostyace.widgetall.core.ActionStore
import com.jostyace.widgetall.core.Executor
import com.jostyace.widgetall.core.Privileges
import com.jostyace.widgetall.core.Step
import com.jostyace.widgetall.core.decodeSteps
import com.jostyace.widgetall.core.encodeSteps
import com.jostyace.widgetall.widget.ActionWidgetProvider
import java.util.UUID

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ActionStore.init(this)
        Privileges.refresh(this)
        setContent {
            WidgetAllTheme {
                Home(this)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        ActionStore.reload()
    }
}

/* ------------------------------------------------------------------ */
/* Pantalla principal                                                  */
/* ------------------------------------------------------------------ */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Home(context: Context) {
    var actions by remember { mutableStateOf(ActionStore.actions) }
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Action?>(null) }
    var deleting by remember { mutableStateOf<Action?>(null) }
    var showLog by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener: () -> Unit = { actions = ActionStore.actions }
        ActionStore.addListener(listener)
        onDispose { ActionStore.removeListener(listener) }
    }

    val storePath = ActionStore.file()?.absolutePath ?: "sin ruta"
    val storeError = ActionStore.lastError
    var status by remember { mutableStateOf(Privileges.describe(context)) }

    fun probeRoot() {
        Toast.makeText(context, "Solicitando root…", Toast.LENGTH_SHORT).show()
        Thread {
            val result = Privileges.probeRoot()
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                status = Privileges.describe(context)
                val text = if (result.ok) {
                    "root OK · ${result.output.trim().take(60)}"
                } else {
                    "sin root · ${result.output.trim().take(80)}"
                }
                Toast.makeText(context, text, Toast.LENGTH_LONG).show()
            }
        }.start()
    }

    fun reloadAll() {
        ActionStore.reload()
        actions = ActionStore.actions
        ActionWidgetProvider.updateAll(context)
    }

    fun runAction(action: Action) {
        val toggleOn = if (action.type == Action.Kind.TOGGLE) true else null
        Toast.makeText(context, "Ejecutando ${action.displayLabel()}…", Toast.LENGTH_SHORT).show()
        Executor.runAsync(context, action, toggleOn) { result ->
            val message = if (result.ok) {
                "OK · ${action.displayLabel()}"
            } else {
                "Error ${result.exitCode} · ${result.output.take(160)}"
            }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("WidgetAll", fontWeight = FontWeight.Bold)
                        Text(
                            text = status,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    TextButton(onClick = { showLog = true }) {
                        Text("Registro", fontSize = 12.sp)
                    }
                    IconButton(onClick = { reloadAll() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Recargar")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                editing = null
                showEditor = true
            }) {
                Icon(Icons.Filled.Add, contentDescription = "Nueva acción")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            StorageBanner(context)

            Text(
                text = "actions.json · ${actions.size} acciones",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            Text(
                text = storePath,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            if (storeError != null) {
                Text(
                    text = storeError,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 10.dp)
            ) {
                TextButton(
                    onClick = { probeRoot() },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("Probar root", fontSize = 11.sp)
                }
                TextButton(
                    onClick = { reloadAll() },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("Recargar JSON", fontSize = 11.sp)
                }
            }

            Spacer(Modifier.height(6.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (actions.isEmpty()) {
                    item {
                        Text(
                            "No hay acciones todavía. Usa el botón + para crear la primera.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(actions, key = { it.id }) { action ->
                    ActionCard(
                        action = action,
                        onRun = { runAction(action) },
                        onEdit = {
                            editing = action
                            showEditor = true
                        },
                        onDelete = { deleting = action }
                    )
                }
            }
        }
    }

    if (showEditor) {
        ActionEditorDialog(
            initial = editing,
            onDismiss = { showEditor = false },
            onSave = { updated ->
                val current = ActionStore.actions.toMutableList()
                val index = current.indexOfFirst { it.id == updated.id }
                if (index >= 0) current[index] = updated else current.add(updated)
                ActionStore.save(current)
                actions = ActionStore.actions
                ActionWidgetProvider.updateAll(context)
                showEditor = false
            }
        )
    }

    deleting?.let { target ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Borrar acción") },
            text = { Text("¿Eliminar «${target.displayLabel()}»? Los widgets que la usan quedarán sin acción.") },
            confirmButton = {
                TextButton(onClick = {
                    val remaining = ActionStore.actions.filterNot { it.id == target.id }
                    ActionStore.save(remaining)
                    actions = ActionStore.actions
                    ActionWidgetProvider.updateAll(context)
                    deleting = null
                }) {
                    Text("Borrar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text("Cancelar") }
            }
        )
    }

    if (showLog) {
        AlertDialog(
            onDismissRequest = { showLog = false },
            title = { Text("Registro") },
            text = {
                val lines = ActionLog.lines()
                if (lines.isEmpty()) {
                    Text("Sin ejecuciones todavía.")
                } else {
                    LazyColumn(modifier = Modifier.height(320.dp)) {
                        items(lines) { line ->
                            Text(
                                text = line,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLog = false }) { Text("Cerrar") }
            },
            dismissButton = {
                TextButton(onClick = { ActionLog.clear() }) { Text("Limpiar") }
            }
        )
    }
}

/* ------------------------------------------------------------------ */
/* Componentes                                                         */
/* ------------------------------------------------------------------ */

@Composable
private fun StorageBanner(context: Context) {
    if (Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager()) return
    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text(
                "Sin permiso de almacenamiento, actions.json vive dentro de la app.",
                fontSize = 12.sp
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = { requestAllFilesAccess(context) }) {
                Text("Dar acceso a archivos")
            }
        }
    }
}

private fun requestAllFilesAccess(context: Context) {
    if (Build.VERSION.SDK_INT < 30) return
    val intent = Intent(
        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
        Uri.parse("package:${context.packageName}")
    )
    runCatching { context.startActivity(intent) }.onFailure {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
        }
    }
}

@Composable
private fun ActionCard(
    action: Action,
    onRun: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = action.displayLabel(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Tag(if (action.type == Action.Kind.TOGGLE) "switch" else "botón")
            }
            if (action.description.isNotBlank()) {
                Text(
                    text = action.description,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Tag(action.privilege.name.lowercase())
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "id: ${action.id}",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                TextButton(onClick = onRun, contentPadding = PaddingValues(horizontal = 10.dp)) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.height(18.dp))
                    Text(if (action.type == Action.Kind.TOGGLE) " Activar" else " Ejecutar")
                }
                TextButton(onClick = onEdit, contentPadding = PaddingValues(horizontal = 10.dp)) {
                    Text("Editar")
                }
                TextButton(onClick = onDelete, contentPadding = PaddingValues(horizontal = 10.dp)) {
                    Text("Borrar", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun Tag(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/* ------------------------------------------------------------------ */
/* Editor                                                              */
/* ------------------------------------------------------------------ */

private val ICON_NAMES = listOf("bolt", "freeze", "fire", "server", "power")

private fun firstShellCommand(steps: List<Step>): String =
    steps.filterIsInstance<Step.Shell>().firstOrNull()?.cmd ?: ""

@Composable
private fun ActionEditorDialog(
    initial: Action?,
    onDismiss: () -> Unit,
    onSave: (Action) -> Unit
) {
    var label by remember { mutableStateOf(initial?.label ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var kind by remember { mutableStateOf(initial?.type ?: Action.Kind.BUTTON) }
    var privilege by remember { mutableStateOf(initial?.privilege ?: Action.Privilege.AUTO) }
    var icon by remember { mutableStateOf(initial?.icon ?: "bolt") }
    var command by remember { mutableStateOf(firstShellCommand(initial?.steps ?: emptyList())) }
    var onCommand by remember { mutableStateOf(firstShellCommand(initial?.onSteps ?: emptyList())) }
    var offCommand by remember { mutableStateOf(firstShellCommand(initial?.offSteps ?: emptyList())) }
    var advanced by remember { mutableStateOf(false) }
    var advancedText by remember {
        mutableStateOf(encodeSteps(initial?.steps ?: emptyList()))
    }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit() {
        if (label.isBlank()) {
            error = "La acción necesita un nombre."
            return
        }

        if (advanced) {
            val parsed = try {
                decodeSteps(advancedText)
            } catch (t: Throwable) {
                error = "JSON inválido: ${t.message?.take(140)}"
                return
            }
            if (parsed.isEmpty()) {
                error = "El JSON está vacío."
                return
            }
            val base = initial ?: Action(id = "a_" + UUID.randomUUID().toString().take(8))
            onSave(
                base.copy(
                    label = label.trim(),
                    description = description.trim(),
                    icon = icon,
                    type = Action.Kind.BUTTON,
                    privilege = privilege,
                    steps = parsed,
                    onSteps = emptyList(),
                    offSteps = emptyList()
                )
            )
            return
        }

        val id = initial?.id ?: ("a_" + UUID.randomUUID().toString().take(8))
        val base = initial ?: Action(id = id)

        val updated = if (kind == Action.Kind.BUTTON) {
            if (command.isBlank()) {
                error = "Escribe el comando a ejecutar."
                return
            }
            base.copy(
                id = id,
                label = label.trim(),
                description = description.trim(),
                icon = icon,
                type = Action.Kind.BUTTON,
                privilege = privilege,
                steps = listOf(Step.Shell(command.trim())),
                onSteps = emptyList(),
                offSteps = emptyList()
            )
        } else {
            if (onCommand.isBlank() || offCommand.isBlank()) {
                error = "Un switch necesita comando ON y OFF."
                return
            }
            base.copy(
                id = id,
                label = label.trim(),
                description = description.trim(),
                icon = icon,
                type = Action.Kind.TOGGLE,
                privilege = privilege,
                steps = emptyList(),
                onSteps = listOf(Step.Shell(onCommand.trim())),
                offSteps = listOf(Step.Shell(offCommand.trim()))
            )
        }
        onSave(updated)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nueva acción" else "Editar acción") },
        text = {
            Column(
                modifier = Modifier
                    .height(400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Tipo", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ChoiceRow(
                    options = listOf(Action.Kind.BUTTON, Action.Kind.TOGGLE),
                    selected = kind,
                    labels = { if (it == Action.Kind.BUTTON) "Botón" else "Switch" },
                    onSelect = {
                        kind = it
                        error = null
                    }
                )

                Text("Privilegios", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ChoiceRow(
                    options = listOf(
                        Action.Privilege.AUTO,
                        Action.Privilege.ROOT,
                        Action.Privilege.NONE
                    ),
                    selected = privilege,
                    labels = { it.name.lowercase() },
                    onSelect = { privilege = it }
                )

                Text("Icono", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ChoiceRow(
                    options = ICON_NAMES,
                    selected = icon,
                    labels = { it },
                    onSelect = { icon = it }
                )

                if (kind == Action.Kind.BUTTON) {
                    if (advanced) {
                        OutlinedTextField(
                            value = advancedText,
                            onValueChange = { advancedText = it },
                            label = { Text("steps JSON") },
                            minLines = 6,
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        OutlinedTextField(
                            value = command,
                            onValueChange = { command = it },
                            label = { Text("Comando shell") },
                            minLines = 2,
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    TextButton(onClick = {
                        advanced = !advanced
                        if (advanced) {
                            advancedText = encodeSteps(
                                initial?.steps ?: command.takeIf { it.isNotBlank() }
                                    ?.let { listOf(Step.Shell(it)) }
                                    ?: emptyList()
                            )
                        } else {
                            command = firstShellCommand(
                                runCatching { decodeSteps(advancedText) }.getOrDefault(emptyList())
                            )
                        }
                    }) {
                        Text(if (advanced) "Volver al modo simple" else "Modo JSON (varios pasos)")
                    }
                } else {
                    OutlinedTextField(
                        value = onCommand,
                        onValueChange = { onCommand = it },
                        label = { Text("Comando al activar (ON)") },
                        minLines = 2,
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = offCommand,
                        onValueChange = { offCommand = it },
                        label = { Text("Comando al desactivar (OFF)") },
                        minLines = 2,
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                error?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 11.sp
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { submit() }) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun <T> ChoiceRow(
    options: List<T>,
    selected: T,
    labels: (T) -> String,
    onSelect: (T) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState())
    ) {
        options.forEach { option ->
            val padding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            if (option == selected) {
                Button(onClick = { onSelect(option) }, contentPadding = padding) {
                    Text(labels(option), fontSize = 12.sp)
                }
            } else {
                OutlinedButton(onClick = { onSelect(option) }, contentPadding = padding) {
                    Text(labels(option), fontSize = 12.sp)
                }
            }
        }
    }
}
