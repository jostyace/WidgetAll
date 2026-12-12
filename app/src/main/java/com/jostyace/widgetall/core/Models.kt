package com.jostyace.widgetall.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Una acción es una lista ordenada de pasos. Todo se serializa a JSON para que
 * se pueda editar desde la app o desde OpenCode sin recompilar.
 */
@Serializable
data class Action(
    val id: String,
    val label: String = "",
    val icon: String = "bolt",
    val type: Kind = Kind.BUTTON,
    val privilege: Privilege = Privilege.AUTO,
    val description: String = "",
    val steps: List<Step> = emptyList(),
    val onSteps: List<Step> = emptyList(),
    val offSteps: List<Step> = emptyList()
) {

    @Serializable
    enum class Kind { BUTTON, TOGGLE }

    @Serializable
    enum class Privilege { AUTO, ROOT, SHELL, NONE }

    fun displayLabel(): String = label.ifBlank { id }

    /** Devuelve los pasos a ejecutar según el tipo de acción y su estado actual. */
    fun stepsFor(toggleOn: Boolean?): List<Step> = when (type) {
        Kind.BUTTON -> steps
        Kind.TOGGLE -> if (toggleOn == true) onSteps else offSteps
    }
}

/** Un paso atómico del motor de acciones. */
@Serializable
sealed class Step {

    @Serializable
    @SerialName("shell")
    data class Shell(
        val cmd: String,
        val timeoutSec: Int = 20
    ) : Step()

    @Serializable
    @SerialName("toast")
    data class ToastStep(val text: String) : Step()

    @Serializable
    @SerialName("wait")
    data class Wait(val ms: Long = 300L) : Step()
}

@Serializable
data class ActionFile(
    val version: Int = 1,
    val actions: List<Action> = emptyList()
)

val ActionJson: Json = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
    encodeDefaults = true
    classDiscriminator = "type"
}

fun encodeActionFile(actions: List<Action>): String = ActionJson.encodeToString(ActionFile(1, actions))

fun decodeActionFile(text: String): List<Action> = ActionJson.decodeFromString<ActionFile>(text).actions

fun encodeSteps(steps: List<Step>): String = ActionJson.encodeToString(steps)

fun decodeSteps(text: String): List<Step> = ActionJson.decodeFromString(text)
