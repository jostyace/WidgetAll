# WidgetAll

App Android para crear **widgets y acciones ilimitadas** (botones y switches) que ejecutan
lo que tú definas: comandos shell, congelar apps, matar background, correr servidores,
abrir intents… Las instrucciones viven en un JSON editable, así que se pueden crear,
ampliar y modificar **sin recompilar**, desde la app o desde una sesión de OpenCode.

---

## Estado actual (M1)

- Motor de acciones con pasos (`shell`, `toast`, `wait`).
- Store JSON en `/storage/emulated/0/WidgetAll/actions.json` con **recarga en caliente**
  (`FileObserver`): editas el archivo y los widgets se actualizan solos.
- Widgets **ilimitados**: un único `AppWidgetProvider` + actividad de configuración.
  Cada instancia se vincula a una acción y guarda su estado ON/OFF.
- Botones y switches (comando ON / comando OFF).
- Ejecución con **root real** (`su -c`) con fallback al sandbox de la app.
- Editor integrado (nombre, tipo, privilegio, icono, comando) + modo JSON avanzado.
- Registro de auditoría en memoria y en `files/logs/actions.log`.
- CI en GitHub Actions: compila, corre tests y publica el APK (y Release en tags `v*`).

Pendiente: backend **Shizuku** (M3), pool de **Quick Settings tiles** (M2), presets
root avanzados (M4) y puente de chat con OpenCode (M5).

---

## Formato de una acción

```json
{
  "id": "freeze_freefire",
  "label": "Congelar Free Fire",
  "icon": "freeze",
  "type": "BUTTON",
  "privilege": "AUTO",
  "description": "pm disable-user para el usuario 0",
  "steps": [
    { "type": "shell", "cmd": "pm disable-user --user 0 com.dts.freefireth" },
    { "type": "toast", "text": "Free Fire congelado" }
  ]
}
```

Campos:

| Campo | Valores |
|---|---|
| `type` | `BUTTON` (usa `steps`) · `TOGGLE` (usa `onSteps` / `offSteps`) |
| `privilege` | `AUTO` · `ROOT` · `SHELL` · `NONE` |
| `icon` | `bolt` · `freeze` · `fire` · `server` · `power` |
| pasos | `shell` (`cmd`, `timeoutSec`) · `toast` (`text`) · `wait` (`ms`) |

`AUTO` intenta root primero y degrada al sandbox si no hay `su`.

---

## Arquitectura

```
actions.json  ──(FileObserver)──►  ActionStore  ──►  UI (Compose) / Widgets
                                        │
                                        ▼
                                    Executor  ──►  Privileges
                                                     ├─ root: su -c
                                                     ├─ Shizuku (M3)
                                                     └─ sandbox: sh
```

- `core/Models.kt` — modelo serializable (kotlinx.serialization).
- `core/ActionStore.kt` — lectura/escritura + hot reload.
- `core/Executor.kt` — recorre los pasos, acumula salida y registra.
- `core/Privileges.kt` — detección y ejecución con privilegios.
- `widget/` — provider genérico, renderer, config y receiver de click.
- `ui/` — pantalla principal y editor.

---

## Build

### GitHub Actions (recomendado)

Cada push a `main` genera el APK como artifact. Un tag `v*` crea un Release:

```bash
git tag v0.1.0 && git push origin v0.1.0
```

### Instalar en el teléfono

```bash
curl -L -o WidgetAll.apk <url-del-asset>
rish -c "pm install -r /sdcard/Download/WidgetAll.apk"
# o desde el navegador
xdg-open <url-del-release>
```

### Local

Requiere JDK 17 y Android SDK 35. El wrapper no está commiteado; usa Gradle 8.9:

```bash
gradle :app:assembleDebug
```

---

## Cómo trabajar con OpenCode

1. La app crea `/storage/emulated/0/WidgetAll/actions.json`.
2. Abre una sesión de OpenCode y pide: *«agrega una acción que congele com.x y otra que
   arranque un servidor en 8080»*.
3. Guarda el archivo: la app recarga y los widgets ya ejecutan lo nuevo.

No hace falta reinstalar ni recompilar para añadir acciones.

---

## Seguridad

Matar procesos indiscriminadamente puede inutilizar el teléfono. Reglas del proyecto:

- Nunca tocar `system_server`, `zygote`, `surfaceflinger`, `com.android.systemui`,
  el launcher ni `com.android.phone` (denylist en M4).
- Preferir **congelar** (`pm disable-user`) antes que matar.
- `am kill-all` solo afecta procesos en background.
- Cada ejecución queda registrada con backend, exit code y salida.

---

## Roadmap

| Fase | Contenido |
|---|---|
| M0 | Repo, Gradle, CI con APK ✅ |
| M1 | Motor de acciones + store JSON + widgets ✅ |
| M2 | Pool de Quick Settings tiles + mapeo |
| M3 | Backend Shizuku + permisos por acción |
| M4 | Denylist, dry-run, watchdog, presets root, import/export |
| M5 | Puente OpenCode (deep-link y chat opcional) |

Distribución por GitHub Releases: una app con root / `MANAGE_EXTERNAL_STORAGE`
no es apta para Google Play.
