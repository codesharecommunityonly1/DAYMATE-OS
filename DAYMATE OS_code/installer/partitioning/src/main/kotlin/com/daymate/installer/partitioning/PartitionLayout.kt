package com.daymate.installer.partitioning

data class Partition(
    val name: String,
    val startSector: Long,
    val sectorCount: Long,
    val filesystem: String,
) {
    init {
        require(name in ALLOWED_NAMES) { "unexpected partition name: $name" }
        require(startSector >= 0L && sectorCount > 0L) { "partition bounds are invalid" }
        require(filesystem in setOf("ext4", "erofs", "vfat")) { "unsupported filesystem" }
    }

    companion object {
        val ALLOWED_NAMES = setOf("boot", "system", "vendor", "userdata", "efi", "recovery")
    }
}

class PartitionLayout(val partitions: List<Partition>) {
    init {
        require(partitions.isNotEmpty()) { "layout must not be empty" }
        require(partitions.map { it.name }.toSet().size == partitions.size) { "duplicate partition" }
        val sorted = partitions.sortedBy { it.startSector }
        sorted.zipWithNext().forEach { (first, second) ->
            require(first.startSector + first.sectorCount <= second.startSector) {
                "partitions overlap: ${first.name}, ${second.name}"
            }
        }
    }

    fun requiresDestructiveWrite(): Boolean = partitions.any { it.name in setOf("userdata", "system", "efi") }
}
