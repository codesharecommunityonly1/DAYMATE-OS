#!/usr/bin/env python3
"""Windows fallback runner for DAYMATE core self-tests.

The available Windows host has Rust but no Visual Studio C runtime import
libraries, so the standard libtest executables cannot be linked. This module:
  1. generates minimal import libraries from System32 DLL exports;
  2. compiles the project-local startup shim;
  3. compiles the crate library and self-test object without linking through Cargo;
  4. links them with Rust's bundled ``lld-link``;
  5. runs the resulting single-threaded self-test executable.

No dependency is downloaded and no machine-specific absolute path is stored.
This is development tooling only. It is not part of DAYMATE OS or AOSP.
"""

from __future__ import annotations

import json
import os
import shlex
import struct
import subprocess
import sys
from pathlib import Path

TOOLS = Path(__file__).resolve().parent
WORK = TOOLS / ".daymate_build"
STARTUP_SOURCE = TOOLS / "windows_selftest_startup.rs"
SYSTEM_DLLS = ("kernel32", "ntdll", "userenv", "ws2_32", "dbghelp", "msvcrt")


def _print_command(command: list[Path | str]) -> None:
    print(f"$ {shlex.join(str(part) for part in command)}")


def run(command: list[Path | str], *, cwd: Path | None = None) -> subprocess.CompletedProcess[str]:
    _print_command(command)
    completed = subprocess.run(
        [str(part) for part in command],
        cwd=cwd,
        text=True,
        capture_output=True,
        check=False,
    )
    if completed.stdout:
        print(completed.stdout.rstrip())
    if completed.stderr:
        print(completed.stderr.rstrip(), file=sys.stderr)
    print(f"exit_code={completed.returncode}")
    return completed


def rustc_sysroot() -> Path:
    output = subprocess.check_output(["rustc", "--print", "sysroot"], text=True)
    return Path(output.strip())


def host_triple() -> str:
    output = subprocess.check_output(["rustc", "-vV"], text=True)
    for line in output.splitlines():
        if line.strip().startswith("host:"):
            return line.split(":", 1)[1].strip()
    raise RuntimeError("could not determine rustc host triple")


def lld_link_path() -> Path:
    host = host_triple()
    if not host.startswith("x86_64-"):
        raise RuntimeError(f"self-test linker shim supports x86_64 hosts only, got {host}")
    candidate = (
        rustc_sysroot()
        / "lib"
        / "rustlib"
        / host
        / "bin"
        / "gcc-ld"
        / "lld-link.exe"
    )
    if not candidate.exists():
        raise RuntimeError(f"Rust-bundled lld-link.exe not found at {candidate}")
    return candidate


def package_name(manifest: Path) -> str:
    try:
        import tomllib
    except ModuleNotFoundError:  # pragma: no cover - Python 3.11+ ships tomllib
        text = manifest.read_text(encoding="utf-8")
        for line in text.splitlines():
            if line.strip().startswith("name"):
                return line.split("=", 1)[1].strip().strip('"')
        raise RuntimeError("could not read package name")
    with manifest.open("rb") as handle:
        return str(tomllib.load(handle)["package"]["name"])


def pe_export_names(path: Path) -> list[str]:
    """Read named exports from a PE DLL without external tools."""
    data = path.read_bytes()
    pe_offset = struct.unpack_from("<I", data, 0x3C)[0]
    if data[pe_offset : pe_offset + 4] != b"PE\0\0":
        raise ValueError(f"not a PE file: {path}")

    coff = pe_offset + 4
    number_of_sections = struct.unpack_from("<H", data, coff + 2)[0]
    size_of_optional_header = struct.unpack_from("<H", data, coff + 16)[0]
    optional = coff + 20
    magic = struct.unpack_from("<H", data, optional)[0]
    data_directories = optional + (112 if magic == 0x20B else 96)
    export_rva, _ = struct.unpack_from("<II", data, data_directories)

    sections: list[tuple[int, int, int, int]] = []
    section = optional + size_of_optional_header
    for _ in range(number_of_sections):
        virtual_size, virtual_address, raw_size, raw_pointer = struct.unpack_from(
            "<IIII", data, section + 8
        )
        sections.append((virtual_address, virtual_size, raw_pointer, raw_size))
        section += 40

    def rva_to_offset(rva: int) -> int:
        for virtual_address, virtual_size, raw_pointer, raw_size in sections:
            if virtual_address <= rva < virtual_address + max(virtual_size, raw_size):
                return raw_pointer + (rva - virtual_address)
        raise ValueError(f"unmapped RVA {rva} in {path}")

    export = rva_to_offset(export_rva)
    number_of_names = struct.unpack_from("<I", data, export + 24)[0]
    address_of_names = struct.unpack_from("<I", data, export + 32)[0]
    name_table = rva_to_offset(address_of_names)

    names: list[str] = []
    for index in range(number_of_names):
        name_rva = struct.unpack_from("<I", data, name_table + 4 * index)[0]
        offset = rva_to_offset(name_rva)
        end = data.index(b"\0", offset)
        names.append(data[offset:end].decode("ascii", "replace"))
    return names


def generate_import_libraries(lld: Path) -> bool:
    system_root = Path(os.environ.get("SystemRoot", r"C:\Windows"))
    system32 = system_root / "System32"
    success = True

    for dll in SYSTEM_DLLS:
        dll_path = system32 / f"{dll}.dll"
        if not dll_path.exists():
            print(f"Missing system DLL: {dll_path}", file=sys.stderr)
            success = False
            continue

        names = pe_export_names(dll_path)
        definition = WORK / f"{dll}.def"
        library = WORK / f"{dll}.lib"
        lines = [f"LIBRARY {dll}", "EXPORTS"]
        lines.extend(f"  {name}={dll.upper()}.{name}" for name in names)
        definition.write_text("\n".join(lines) + "\n", encoding="ascii", errors="ignore")

        completed = subprocess.run(
            [
                str(lld),
                "/NOLOGO",
                "/LIB",
                f"/DEF:{definition}",
                f"/OUT:{library}",
                "/MACHINE:X64",
            ],
            text=True,
            capture_output=True,
            check=False,
        )
        print(f"generated {library.name}: {len(names)} exports, exit_code={completed.returncode}")
        if completed.returncode != 0:
            print(completed.stderr.rstrip(), file=sys.stderr)
            success = False
    return success


def cargo_library_artifact(manifest: Path) -> Path:
    rust_name = package_name(manifest).replace("-", "_")
    completed = run(
        [
            "cargo",
            "build",
            "--manifest-path",
            manifest,
            "--lib",
            "--offline",
            "--message-format=json",
        ],
        cwd=manifest.parent,
    )
    if completed.returncode != 0:
        raise RuntimeError("cargo library build failed")

    prefix = f"lib{rust_name}-"
    for line in completed.stdout.splitlines():
        if not line.startswith("{"):
            continue
        try:
            message = json.loads(line)
        except json.JSONDecodeError:
            continue
        if message.get("reason") != "compiler-artifact":
            continue
        kinds = message.get("target", {}).get("kind", [])
        if "lib" not in kinds:
            continue
        for filename in message.get("filenames", []):
            candidate = Path(filename)
            if candidate.suffix != ".rlib" or not candidate.name.startswith(prefix):
                continue
            return (manifest.parent / candidate).resolve() if not candidate.is_absolute() else candidate

    deps = manifest.parent / "target" / "debug" / "deps"
    fallback = sorted(
        (path for path in deps.glob(f"{prefix}*.rlib")),
        key=lambda path: path.stat().st_mtime,
        reverse=True,
    )
    if fallback:
        return fallback[0]
    raise RuntimeError(f"could not locate built rlib for {rust_name}")


def run_core_selftest(crate: Path) -> bool:
    if os.name != "nt":
        print("Windows self-test runner invoked on a non-Windows host.", file=sys.stderr)
        return False

    manifest = crate / "Cargo.toml"
    selftest_source = crate / "src" / "bin" / "selftest.rs"
    if not selftest_source.exists():
        print(f"No self-test binary at {selftest_source}", file=sys.stderr)
        return False
    if not STARTUP_SOURCE.exists():
        print(f"Missing startup shim at {STARTUP_SOURCE}", file=sys.stderr)
        return False

    WORK.mkdir(parents=True, exist_ok=True)
    lld = lld_link_path()
    sysroot = rustc_sysroot()
    host = host_triple()

    print("\n--- Windows offline self-test link setup ---")
    if not generate_import_libraries(lld):
        return False

    try:
        rlib = cargo_library_artifact(manifest)
    except RuntimeError as error:
        print(str(error), file=sys.stderr)
        return False

    rust_name = package_name(manifest).replace("-", "_")
    selftest_object = WORK / f"{rust_name}_selftest.o"
    startup_object = WORK / "windows_selftest_startup.o"
    executable = WORK / f"{rust_name}_selftest.exe"

    compile_selftest = run(
        [
            "rustc",
            "--edition",
            "2021",
            "--crate-name",
            f"{rust_name}_selftest",
            "--crate-type",
            "bin",
            "--emit",
            "obj",
            "--out-dir",
            WORK,
            selftest_source,
            f"--extern",
            f"{rust_name}={rlib}",
            "-L",
            f"dependency={rlib.parent}",
            "-D",
            "warnings",
        ]
    )
    if compile_selftest.returncode != 0:
        return False

    compile_startup = run(
        [
            "rustc",
            "--edition",
            "2021",
            "--crate-name",
            "windows_selftest_startup",
            "--crate-type",
            "lib",
            "--emit",
            "obj",
            "--out-dir",
            WORK,
            STARTUP_SOURCE,
            "-D",
            "warnings",
        ]
    )
    if compile_startup.returncode != 0:
        return False

    std_libs = sorted((sysroot / "lib" / "rustlib" / host / "lib").glob("*.rlib"))
    import_libs = [WORK / f"{dll}.lib" for dll in SYSTEM_DLLS]
    inputs = [selftest_object, startup_object, rlib, *std_libs, *import_libs]
    if not all(path.exists() for path in inputs):
        missing = [str(path) for path in inputs if not path.exists()]
        print(f"Missing link inputs: {missing}", file=sys.stderr)
        return False

    response = WORK / "selftest_link.rsp"
    response.write_text(
        "\n".join(f'"{path}"' for path in inputs) + "\n", encoding="utf-8"
    )
    executable.unlink(missing_ok=True)

    link = run(
        [
            lld,
            "/NOLOGO",
            "/errorlimit:0",
            "/subsystem:console",
            "/MACHINE:X64",
            f"/OUT:{executable}",
            f"/LIBPATH:{WORK}",
            f"@{response}",
        ]
    )
    if link.returncode != 0 or not executable.exists():
        return False

    execution = run([executable])
    combined = f"{execution.stdout}\n{execution.stderr}"
    if execution.returncode != 0 or "0 failures" not in combined:
        print("Self-test did not report zero failures.", file=sys.stderr)
        return False
    return True
