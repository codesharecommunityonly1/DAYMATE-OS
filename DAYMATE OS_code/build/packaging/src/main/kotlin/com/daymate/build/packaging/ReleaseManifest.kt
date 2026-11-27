package com.daymate.build.packaging

data class ReleaseArtifact(
    val name: String,
    val path: String,
    val sha256: String,
) {
    init {
        require(name.isNotBlank() && path.isNotBlank()) { "artifact name and path are required" }
        require(sha256.matches(Regex("^[0-9a-fA-F]{64}$"))) { "artifact must have a SHA-256 digest" }
    }
}

class ReleaseManifest(val version: String, val artifacts: List<ReleaseArtifact>) {
    init {
        require(version.matches(Regex("^\\d+\\.\\d+\\.\\d+$"))) { "version must be MAJOR.MINOR.PATCH" }
        require(artifacts.isNotEmpty()) { "release manifest must contain artifacts" }
        require(artifacts.map { it.name }.toSet().size == artifacts.size) { "duplicate artifact" }
    }

    fun find(name: String): ReleaseArtifact? = artifacts.firstOrNull { it.name == name }
}
