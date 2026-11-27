package com.daymate.boot.kernelboot

/** Kernel command-line guardrails for the x86_64 target. */
object KernelCommandLine {
    private const val APPROVED_INIT = "init=/init"
    private val FORBIDDEN = setOf("selinux=0", "enforcing=0", "androidboot.selinux=permissive")

    fun validate(commandLine: String): List<String> {
        val errors = mutableListOf<String>()
        val tokens = commandLine.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return listOf("kernel command line must not be empty")

        tokens.forEach { token ->
            if (token.lowercase() in FORBIDDEN) errors.add("forbidden token: $token")
        }

        val initTokens = tokens.filter { it.startsWith("init=") }
        if (initTokens.size > 1) errors.add("duplicate init path")
        initTokens.forEach { token ->
            if (token != APPROVED_INIT) {
                errors.add("unexpected init path: $token")
            }
        }
        return errors
    }

    fun hasConsole(tokens: List<String>): Boolean = tokens.any { it.startsWith("console=") }
}
