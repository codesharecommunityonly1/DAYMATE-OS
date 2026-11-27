package com.daymate.installer.bootconfiguration

import com.daymate.boot.bootconfiguration.BootEntry

/** Boot entry builder used after a verified install. No firmware is touched here. */
class InstalledBootConfig(private val installedKernel: String, private val installedRamdisk: String) {
    fun buildEntry(timeoutSeconds: Int = 10): BootEntry = BootEntry(
        id = "daymate_installed",
        label = "DAYMATE OS",
        kernelPath = installedKernel,
        ramdiskPath = installedRamdisk,
        timeoutSeconds = timeoutSeconds,
    )
}
