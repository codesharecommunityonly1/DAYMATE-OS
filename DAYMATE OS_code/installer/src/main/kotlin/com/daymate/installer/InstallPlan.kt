package com.daymate.installer

/**
 * Declarative install plan for a future approved installer.
 *
 * No partition is mounted, written or erased by this code. The platform layer
 * must require explicit user confirmation and verified images before acting.
 */
data class InstallStep(
    val id: String,
    val description: String,
    val destructive: Boolean,
)

data class InstallPlan(
    val targetDevice: String,
    val steps: List<InstallStep>,
) {
    init {
        require(targetDevice.isNotBlank()) { "target device must not be blank" }
        require(steps.isNotEmpty()) { "install plan must contain steps" }
        require(steps.map { it.id }.toSet().size == steps.size) { "install step duplicated" }
    }

    fun requiresConfirmation(): Boolean = steps.any { it.destructive }
}

object InstallPlanner {
    fun standardPlan(targetDevice: String): InstallPlan = InstallPlan(
        targetDevice = targetDevice,
        steps = listOf(
            InstallStep("verify-images", "Verify signed image checksums", false),
            InstallStep("unpack", "Unpack approved images to a staging area", false),
            InstallStep("write-partitions", "Write verified images to target partitions", true),
            InstallStep("reboot", "Reboot into the installed system", false),
        ),
    )
}
