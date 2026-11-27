package com.daymate.build.iso

/**
 * Validates ISO inputs. It does not package an ISO.
 *
 * The plan rejects renamed images and missing boot components so a build
 * script cannot accidentally call a system.img a bootable ISO.
 */
data class IsoInput(
    val name: String,
    val fileName: String,
    val sha256: String,
)

class IsoBuildPlan(val inputs: List<IsoInput>) {
    init {
        require(inputs.isNotEmpty()) { "ISO inputs must not be empty" }
        require(inputs.map { it.name }.toSet().size == inputs.size) { "duplicate ISO input" }
        inputs.forEach {
            require(it.sha256.matches(Regex("^[0-9a-fA-F]{64}$"))) { "invalid SHA-256 for ${it.name}" }
        }
    }

    fun missingRequired(): List<String> {
        val names = inputs.map { it.name }.toSet()
        return (REQUIRED - names).sorted()
    }

    fun hasRenamedSystemImage(): Boolean = inputs.any {
        it.fileName.endsWith(".iso", ignoreCase = true) &&
            it.name.contains("system", ignoreCase = true)
    }

    companion object {
        val REQUIRED = setOf("kernel", "ramdisk", "system", "vendor", "efi", "installer")
    }
}
