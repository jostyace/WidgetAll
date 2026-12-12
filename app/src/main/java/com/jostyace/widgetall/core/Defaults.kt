package com.jostyace.widgetall.core

/**
 * Acciones de arranque. Se escriben una sola vez en actions.json y a partir de
 * ahí el usuario (o OpenCode) las edita libremente.
 */
object Defaults {

    val json: String = """
{
  "version": 1,
  "actions": [
    {
      "id": "freeze_freefire",
      "label": "Congelar Free Fire",
      "icon": "freeze",
      "type": "BUTTON",
      "privilege": "AUTO",
      "description": "pm disable-user para el usuario 0 (persiste tras reiniciar).",
      "steps": [
        { "type": "shell", "cmd": "pm disable-user --user 0 com.dts.freefireth" },
        { "type": "toast", "text": "Free Fire congelado" }
      ]
    },
    {
      "id": "thaw_freefire",
      "label": "Descongelar Free Fire",
      "icon": "fire",
      "type": "BUTTON",
      "privilege": "AUTO",
      "steps": [
        { "type": "shell", "cmd": "pm enable com.dts.freefireth" },
        { "type": "toast", "text": "Free Fire descongelado" }
      ]
    },
    {
      "id": "kill_background",
      "label": "Matar apps en segundo plano",
      "icon": "power",
      "type": "BUTTON",
      "privilege": "AUTO",
      "description": "am kill-all: solo procesos en background, no toca el sistema.",
      "steps": [
        { "type": "shell", "cmd": "am kill-all" },
        { "type": "toast", "text": "Background limpio" }
      ]
    },
    {
      "id": "battery_status",
      "label": "Estado de batería",
      "icon": "bolt",
      "type": "BUTTON",
      "privilege": "AUTO",
      "steps": [
        { "type": "shell", "cmd": "dumpsys battery | grep -E \"level|status|temperature\"" }
      ]
    },
    {
      "id": "toggle_server",
      "label": "Servidor local",
      "icon": "server",
      "type": "TOGGLE",
      "privilege": "AUTO",
      "description": "Ejemplo de switch: arranca y detiene un proceso de fondo.",
      "onSteps": [
        { "type": "shell", "cmd": "nohup sh -c \"while true; do date >> /sdcard/WidgetAll/server.log; sleep 60; done\" >/dev/null 2>&1 &" },
        { "type": "toast", "text": "Servidor iniciado" }
      ],
      "offSteps": [
        { "type": "shell", "cmd": "pkill -f server.log; echo detenido" },
        { "type": "toast", "text": "Servidor detenido" }
      ]
    },
    {
      "id": "open_settings",
      "label": "Ajustes de Android",
      "icon": "power",
      "type": "BUTTON",
      "privilege": "AUTO",
      "steps": [
        { "type": "shell", "cmd": "am start -a android.settings.SETTINGS" }
      ]
    }
  ]
}
""".trimIndent()
}
