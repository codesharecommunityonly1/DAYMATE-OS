package com.daymate.build.validation

enum class ReleaseGate {
    SOURCE,
    CORE_COMPILE,
    APP_INTEGRATION,
    VOICE_ENGINE,
    SECURITY,
    AOSP_BUILD,
    BOOT,
    INSTALLER,
    ISO,
    FINAL_VERIFICATION,
}

data class GateEvidence(
    val gate: ReleaseGate,
    val evidence: String,
    val verified: Boolean,
)

object ReleaseGateEvaluator {
    fun status(evidence: Collection<GateEvidence>): Map<ReleaseGate, String> {
        val byGate = evidence.associateBy { it.gate }
        return ReleaseGate.entries.associateWith { gate ->
            val entry = byGate[gate]
            when {
                entry == null -> "NOT VERIFIED"
                !entry.verified -> "BLOCKED"
                entry.evidence.isBlank() -> "BLOCKED"
                else -> "PASSED"
            }
        }
    }

    fun allPassed(status: Map<ReleaseGate, String>): Boolean =
        status.values.all { it == "PASSED" }
}
