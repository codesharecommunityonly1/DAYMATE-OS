package com.daymate.reference.core

/** Internal capability identifiers used by the core before Android integration. */
enum class Capability(val id: String) {
    OPEN_APP("open_app"),
    WRITE_NOTES("write_notes"),
    WRITE_TASKS("write_tasks"),
    CONTROL_MEDIA("control_media"),
    CHANGE_ACCESSIBILITY("change_accessibility"),
    SPEAK("speak"),
}

/**
 * Abstraction for a future platform permission check.
 *
 * This is not an Android API and does not grant anything. It only reports what
 * an already-authenticated caller may do, so the core remains testable offline.
 */
interface CapabilityStatus {
    fun grants(requester: Requester, capability: Capability): Boolean
}
