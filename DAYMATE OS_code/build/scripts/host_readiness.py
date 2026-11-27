#!/usr/bin/env python3
"""Read-only AOSP build-host readiness report.

This script never installs packages, downloads sources, mounts disks, starts
VMs or modifies the host. It prints a JSON report suitable for release notes.
"""

from __future__ import annotations

import json
import os
import platform
import shutil
import subprocess
import sys
from pathlib import Path

MIN_RAM_GB = 64
MIN_FREE_DISK_GB = 400


def gib(bytes_value: int) -> float:
    return round(bytes_value / (1024 ** 3), 2)


def linux_memory_gib() -> float | None:
    meminfo = Path("/proc/meminfo")
    if not meminfo.is_file():
        return None
    for line in meminfo.read_text(encoding="utf-8").splitlines():
        if line.startswith("MemTotal:"):
            return round(int(line.split()[1]) / (1024 ** 2), 2)
    return None


def free_disk_gib(path: Path) -> float | None:
    try:
        usage = shutil.disk_usage(path)
    except OSError:
        return None
    return gib(usage.free)


def tool_versions() -> dict[str, str | None]:
    versions: dict[str, str | None] = {}
    for tool in ("git", "python3", "java", "javac", "repo", "clang", "lld", "adb", "fastboot"):
        path = shutil.which(tool)
        if path is None:
            versions[tool] = None
            continue
        try:
            result = subprocess.run(
                [path, "--version"], capture_output=True, text=True, timeout=15
            )
            first = (result.stdout or result.stderr).splitlines()
            versions[tool] = first[0] if first else "available"
        except (OSError, subprocess.SubprocessError):
            versions[tool] = "available"
    return versions


def kvm_available() -> bool:
    return Path("/dev/kvm").exists()


def build_report(root: Path) -> dict[str, object]:
    system = platform.system()
    memory = linux_memory_gib()
    disk = free_disk_gib(root)
    tools = tool_versions()
    checks = {
        "linux_host": system == "Linux",
        "x86_64_host": platform.machine() in {"x86_64", "AMD64"},
        "ram_64gb_or_more": memory is not None and memory >= MIN_RAM_GB,
        "free_disk_400gb_or_more": disk is not None and disk >= MIN_FREE_DISK_GB,
        "repo_available": tools.get("repo") is not None,
        "jdk_available": tools.get("java") is not None and tools.get("javac") is not None,
        "kvm_available": kvm_available(),
        "android_sdk_tools_available": tools.get("adb") is not None and tools.get("fastboot") is not None,
    }
    ready = checks["linux_host"] and checks["x86_64_host"] and checks["ram_64gb_or_more"] and checks["free_disk_400gb_or_more"] and checks["repo_available"] and checks["jdk_available"]
    return {
        "host": {
            "system": system,
            "release": platform.release(),
            "machine": platform.machine(),
            "processor": platform.processor(),
            "ram_gib": memory,
            "free_disk_gib_on_project_root": disk,
            "cwd": str(root),
        },
        "tools": tools,
        "kvm_available": kvm_available(),
        "checks": checks,
        "full_build_ready": ready,
        "cuttlefish_ready": ready and checks["kvm_available"],
        "decision": "PROCEED_WITH_HOST_APPROVAL" if ready else "DO_NOT_START_FULL_AOSP_BUILD",
        "note": "Read-only check. No AOSP sync, install, VM change or disk operation was performed.",
    }


def main() -> int:
    root = Path(os.environ.get("DAYMATE_PROJECT_ROOT", Path.cwd())).resolve()
    print(json.dumps(build_report(root), indent=2, sort_keys=True))
    return 0 if build_report(root)["full_build_ready"] else 2


if __name__ == "__main__":
    raise SystemExit(main())
