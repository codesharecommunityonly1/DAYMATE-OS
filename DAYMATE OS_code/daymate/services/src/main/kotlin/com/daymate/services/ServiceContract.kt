package com.daymate.services

/**
 * Service descriptor used to plan future Android service integration.
 *
 * This is intentionally not an AIDL interface or an Android Service class.
 * It records the lifecycle contract that a future platform module must map to
 * a real, permission-checked component inside an authorized AOSP checkout.
 */
data class ServiceSpec(
    val id: String,
    val category: ServiceCategory,
    val restartPolicy: RestartPolicy,
    val exposedToOtherApps: Boolean,
) {
    init {
        require(id.matches(ID_PATTERN)) { "service id is malformed" }
        require(!exposedToOtherApps || category == ServiceCategory.BOUND) {
            "only bound services may be exposed to other apps"
        }
    }

    companion object {
        private val ID_PATTERN = Regex("^[a-z][a-z0-9_]{2,31}$")
    }
}

enum class ServiceCategory {
    BOUND,
    FOREGROUND,
    SYSTEM,
}

enum class RestartPolicy {
    NEVER,
    ON_TASK,
    ON_BOOT,
}

class ServiceRegistry {
    private val specs = LinkedHashMap<String, ServiceSpec>()

    fun register(spec: ServiceSpec): Boolean {
        if (specs.containsKey(spec.id)) return false
        specs[spec.id] = spec
        return true
    }

    fun all(): List<ServiceSpec> = specs.values.toList()
}
