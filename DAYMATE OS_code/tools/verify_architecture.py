#!/usr/bin/env python3
"""Offline verifier for DAYMATE platform-neutral architecture foundations.

Compiles every buildable Kotlin foundation outside daymate/core with an
already-cached Kotlin compiler, then runs the architecture test runner. No
network access, downloads, Gradle plugin resolution or Android SDK is used.
"""

from __future__ import annotations

import os
import shutil
import subprocess
import sys
from pathlib import Path

CODE_ROOT = Path(__file__).resolve().parent.parent
BUILD_ROOT = CODE_ROOT / "tools" / ".daymate_architecture_build"
CLASSES_DIR = BUILD_ROOT / "classes"

EXPECTED_KOTLIN_VERSION = "1.9.23"
TEST_MAIN_CLASS = "com.daymate.architecture.tests.ArchitectureTestRunnerKt"

SOURCE_ROOTS = [
    CODE_ROOT / "daymate" / "accessibility" / "src",
    CODE_ROOT / "daymate" / "design" / "src",
    CODE_ROOT / "daymate" / "launcher" / "src",
    CODE_ROOT / "daymate" / "services" / "src",
    CODE_ROOT / "daymate" / "settings" / "src",
    CODE_ROOT / "daymate" / "shell" / "src",
    CODE_ROOT / "daymate" / "systemui" / "src",
    CODE_ROOT / "voice" / "audio" / "src",
    CODE_ROOT / "voice" / "wakeword" / "src",
    CODE_ROOT / "voice" / "vad" / "src",
    CODE_ROOT / "voice" / "asr" / "src",
    CODE_ROOT / "voice" / "tts" / "src",
    CODE_ROOT / "voice" / "language" / "src",
    CODE_ROOT / "voice" / "context" / "src",
    CODE_ROOT / "voice" / "nlu" / "src",
    CODE_ROOT / "voice" / "planner" / "src",
    CODE_ROOT / "voice" / "pipeline" / "src",
    CODE_ROOT / "voice" / "safety" / "src",
    CODE_ROOT / "apps" / "assistant" / "src",
    CODE_ROOT / "apps" / "notes" / "src",
    CODE_ROOT / "apps" / "tasks" / "src",
    CODE_ROOT / "apps" / "files" / "src",
    CODE_ROOT / "apps" / "browser" / "src",
    CODE_ROOT / "device" / "configuration" / "src",
    CODE_ROOT / "kernel" / "configuration" / "src",
    CODE_ROOT / "graphics" / "src",
    CODE_ROOT / "security" / "src",
    CODE_ROOT / "installer" / "src",
    CODE_ROOT / "recovery" / "src",
    CODE_ROOT / "tests" / "src",
]


def fail(message: str) -> int:
    print(f"ERROR: {message}")
    return 1


def discover_kotlin_lib() -> Path | None:
    override = os.environ.get("DAYMATE_KOTLIN_LIB")
    if override:
        candidate = Path(override)
        if (candidate / f"kotlin-compiler-embeddable-{EXPECTED_KOTLIN_VERSION}.jar").is_file():
            return candidate
        return None

    gradle_root = Path.home() / ".gradle" / "wrapper" / "dists"
    if not gradle_root.is_dir():
        return None

    candidates: list[Path] = []
    for lib_dir in gradle_root.glob("gradle-*/**/lib"):
        compiler = lib_dir / f"kotlin-compiler-embeddable-{EXPECTED_KOTLIN_VERSION}.jar"
        stdlib = lib_dir / f"kotlin-stdlib-{EXPECTED_KOTLIN_VERSION}.jar"
        if compiler.is_file() and stdlib.is_file():
            candidates.append(lib_dir)

    if not candidates:
        return None

    def rank(path: Path) -> tuple[int, str]:
        return (0 if "gradle-8.9" in path.as_posix() else 1, path.as_posix())

    return sorted(candidates, key=rank)[0]


def run_step(name: str, command: list[str]) -> int:
    entrypoint = next(
        (part for part in command if "K2JVMCompiler" in part or TEST_MAIN_CLASS in part),
        "",
    )
    print(f"{name}: {Path(command[0]).name} {entrypoint} ... ({len(command)} arguments)")
    result = subprocess.run(command, capture_output=True, text=True)
    if result.stdout:
        print(result.stdout, end="" if result.stdout.endswith("\n") else "\n")
    if result.stderr:
        print(result.stderr, end="" if result.stderr.endswith("\n") else "\n", file=sys.stderr)
    print(f"{name}: exit_code={result.returncode}")
    return result.returncode


def main() -> int:
    java = shutil.which("java")
    if not java:
        return fail("java executable not found on PATH")

    lib_dir = discover_kotlin_lib()
    if lib_dir is None:
        return fail(
            f"cached Kotlin {EXPECTED_KOTLIN_VERSION} compiler not found; "
            "set DAYMATE_KOTLIN_LIB to a directory containing the Kotlin jars"
        )

    compiler_cp = os.pathsep.join(str(path) for path in sorted(lib_dir.glob("*.jar")))
    stdlib = lib_dir / f"kotlin-stdlib-{EXPECTED_KOTLIN_VERSION}.jar"

    sources: list[Path] = []
    missing = [str(root.relative_to(CODE_ROOT)) for root in SOURCE_ROOTS if not root.is_dir()]
    if missing:
        return fail("missing source roots: " + ", ".join(missing))
    for root in SOURCE_ROOTS:
        sources.extend(sorted(root.glob("**/*.kt")))
    sources = sorted(set(sources))
    if not sources:
        return fail("no Kotlin architecture sources found")

    if CLASSES_DIR.exists():
        shutil.rmtree(CLASSES_DIR)
    CLASSES_DIR.mkdir(parents=True)

    print(f"java: {java}")
    print(f"kotlin_lib: {lib_dir}")
    print(f"kotlin_stdlib: {stdlib}")
    print(f"sources: {len(sources)}")

    compile_command = [
        java,
        "-cp",
        compiler_cp,
        "org.jetbrains.kotlin.cli.jvm.K2JVMCompiler",
        "-no-stdlib",
        "-no-reflect",
        "-d",
        str(CLASSES_DIR),
        "-cp",
        str(stdlib),
        *(str(source) for source in sources),
    ]
    exit_code = run_step("kotlin_architecture_compile", compile_command)
    if exit_code != 0:
        return exit_code

    run_cp = os.pathsep.join([str(stdlib), str(CLASSES_DIR)])
    return run_step("kotlin_architecture_tests", [java, "-cp", run_cp, TEST_MAIN_CLASS])


if __name__ == "__main__":
    raise SystemExit(main())
