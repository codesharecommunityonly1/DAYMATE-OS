#!/usr/bin/env python3
"""Offline verification for dependency-free DAYMATE OS Rust core modules.

Runs formatting checks, Clippy with warnings denied, and tests for every Cargo
crate inside the code workspace. No network access and no dependency download
is performed.

On Windows hosts without Visual Studio Build Tools, Cargo's libtest executables
cannot be linked. In that case the crate's ``src/bin/selftest.rs`` is compiled
and linked by ``tools/windows_selftest.py`` using Rust's bundled lld and a
project-local startup shim. This is development tooling only.
"""

from __future__ import annotations

import argparse
import os
import shlex
import subprocess
import sys
from pathlib import Path

CODE_ROOT = Path(__file__).resolve().parents[1]
TOOLS = Path(__file__).resolve().parent
if str(TOOLS) not in sys.path:
    sys.path.insert(0, str(TOOLS))

from windows_selftest import run_core_selftest  # noqa: E402


def discover_crates() -> list[Path]:
    return sorted(
        manifest
        for manifest in CODE_ROOT.rglob("Cargo.toml")
        if "target" not in manifest.parts
    )


def run_command(command: list[str | Path]) -> bool:
    print(f"$ {shlex.join(str(part) for part in command)}")
    completed = subprocess.run(
        [str(part) for part in command],
        cwd=CODE_ROOT,
        text=True,
        capture_output=True,
        check=False,
    )
    if completed.stdout:
        print(completed.stdout.rstrip())
    if completed.stderr:
        print(completed.stderr.rstrip(), file=sys.stderr)
    print(f"exit_code={completed.returncode}")
    return completed.returncode == 0


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--no-clippy",
        action="store_true",
        help="skip Clippy (formatting and tests still run)",
    )
    args = parser.parse_args()

    crates = discover_crates()
    if not crates:
        print("No Cargo crates found inside the code workspace.", file=sys.stderr)
        return 1

    failures: list[tuple[Path, str]] = []
    for manifest in crates:
        crate = manifest.parent
        print(f"\n=== {crate.relative_to(CODE_ROOT)} ===")

        checks: list[tuple[str, list[str | Path]]] = [
            ("fmt", ["cargo", "fmt", "--manifest-path", manifest, "--check"]),
            (
                "rustfmt-tools",
                [
                    "rustfmt",
                    "--edition",
                    "2021",
                    "--check",
                    TOOLS / "windows_selftest_startup.rs",
                ],
            ),
        ]
        if not args.no_clippy:
            checks.append(
                (
                    "clippy",
                    [
                        "cargo",
                        "clippy",
                        "--manifest-path",
                        manifest,
                        "--offline",
                        "--all-targets",
                        "--",
                        "-D",
                        "warnings",
                    ],
                )
            )

        for name, command in checks:
            if not run_command(command):
                failures.append((crate, name))

        if os.name == "nt":
            print("\n--- test (Windows offline self-test) ---")
            if not run_core_selftest(crate):
                failures.append((crate, "test"))
        else:
            command = [
                "cargo",
                "test",
                "--manifest-path",
                manifest,
                "--offline",
            ]
            if not run_command(command):
                failures.append((crate, "test"))

    if failures:
        print("\nFAILED CHECKS:")
        for crate, name in failures:
            print(f"- {crate.relative_to(CODE_ROOT)}: {name}")
        return 1

    print("\nAll discovered core crates passed formatting, static analysis and tests.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
