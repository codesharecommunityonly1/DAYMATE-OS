package com.daymate.security.selinux

/** Enforcing-state guardrail. This does not read or write real SELinux state. */
object SeLinuxGuard {
    enum class Mode {
        ENFORCING,
        PERMISSIVE,
        DISABLED,
    }

    fun isAcceptable(mode: Mode): Boolean = mode == Mode.ENFORCING

    fun detectUnsafeProperty(value: String): Boolean =
        value.equals("permissive", ignoreCase = true) ||
            value == "0" ||
            value.equals("disabled", ignoreCase = true)
}
