package com.daymate.security.privacy

data class DataRetentionPolicy(
    val category: String,
    val retentionMinutes: Int,
    val localOnly: Boolean,
) {
    init {
        require(category in setOf("audio", "transcript", "audit", "notes", "tasks")) {
            "unsupported data category"
        }
        require(retentionMinutes in 0..10_080) { "retention must be 0..10080 minutes" }
    }
}

object PrivacyGuard {
    fun allowsStorage(policy: DataRetentionPolicy): Boolean =
        policy.category != "audio" && policy.retentionMinutes >= 0

    fun phase1Policies(): List<DataRetentionPolicy> = listOf(
        DataRetentionPolicy("audio", 0, true),
        DataRetentionPolicy("transcript", 0, true),
        DataRetentionPolicy("audit", 10_080, true),
        DataRetentionPolicy("notes", 10_080, true),
        DataRetentionPolicy("tasks", 10_080, true),
    )
}
