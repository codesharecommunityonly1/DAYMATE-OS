#!/usr/bin/env python3
"""Run every locally available DAYMATE verifier and summarize results."""

from __future__ import annotations

import subprocess
import sys
from pathlib import Path

CODE_ROOT = Path(__file__).resolve().parent.parent

VERIFIERS = [
    ("system", CODE_ROOT / "tools" / "verify_system.py"),
    ("architecture", CODE_ROOT / "tools" / "verify_architecture.py"),
    ("daymate_core", CODE_ROOT / "tools" / "verify_daymate_core.py"),
    ("kotlin_core", CODE_ROOT / "tools" / "verify_kotlin_core.py"),
    ("rust_core", CODE_ROOT / "tools" / "verify_core.py"),
]


def main() -> int:
    results: list[tuple[str, int]] = []
    for name, script in VERIFIERS:
        print(f"\n=== {name}: {script.relative_to(CODE_ROOT)} ===")
        if not script.is_file():
            print(f"ERROR: missing verifier {script}")
            results.append((name, 1))
            continue
        completed = subprocess.run([sys.executable, str(script)], cwd=CODE_ROOT.parent)
        results.append((name, completed.returncode))

    print("\n=== summary ===")
    for name, code in results:
        print(f"{name}: {'PASS' if code == 0 else 'FAIL'} (exit_code={code})")
    return 0 if all(code == 0 for _, code in results) else 1


if __name__ == "__main__":
    raise SystemExit(main())
