package com.daymate.voice.planner

import com.daymate.voice.nlu.Intent
import com.daymate.voice.nlu.IntentKind

/**
 * Maps an intent into a typed action descriptor using canonical core action ids.
 *
 * Planning never executes an action. Unknown aliases, unknown commands and
 * settings mutation produce no executable plan.
 */
data class PlannedAction(
    val actionTypeId: String,
    val parameters: Map<String, String>,
)

object ActionPlanner {
    private const val CONFIDENCE_FLOOR = 0.60

    private val APP_PACKAGES = mapOf(
        "note" to "com.daymate.notes",
        "notes" to "com.daymate.notes",
        "task" to "com.daymate.tasks",
        "tasks" to "com.daymate.tasks",
        "file" to "com.daymate.files",
        "files" to "com.daymate.files",
    )

    private val MEDIA_COMMANDS = setOf("play", "pause", "next", "previous", "stop")

    private val SETTINGS_DESTINATIONS = setOf("about", "voice_assistant", "network", "display", "accessibility")

    fun plan(intent: Intent): PlannedAction? {
        if (intent.confidence < CONFIDENCE_FLOOR) return null
        return when (intent.kind) {
            IntentKind.CREATE_NOTE -> textPlan("create_note", intent)
            IntentKind.CREATE_REMINDER -> textPlan("set_reminder", intent)
            IntentKind.OPEN_APPLICATION -> {
                val alias = intent.slots["app"]?.lowercase()
                val packageName = APP_PACKAGES[alias] ?: return null
                PlannedAction("open_app", mapOf("packageName" to packageName))
            }

            IntentKind.MEDIA_CONTROL -> {
                val command = intent.slots["command"]?.lowercase() ?: return null
                if (command !in MEDIA_COMMANDS) return null
                PlannedAction("media_control", mapOf("command" to command))
            }

            IntentKind.OPEN_SETTINGS -> {
                val destination = intent.slots["destination"]?.lowercase() ?: return null
                if (destination !in SETTINGS_DESTINATIONS) return null
                PlannedAction("navigate_settings", mapOf("destination" to destination))
            }

            IntentKind.SETTINGS_CONTROL, IntentKind.UNSUPPORTED -> null
        }
    }

    private fun textPlan(actionTypeId: String, intent: Intent): PlannedAction? {
        val text = intent.slots["text"]?.takeIf { it.isNotBlank() } ?: return null
        return PlannedAction(actionTypeId, mapOf("text" to text))
    }
}
