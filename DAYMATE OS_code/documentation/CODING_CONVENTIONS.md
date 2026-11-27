# Coding conventions

**Date:** 2026-11-27  
**Applies to:** all implementation files inside `DAYMATE OS_code`.

## General rules

1. Keep all source, scripts, configurations and code assets inside `DAYMATE OS_code`.
2. Do not create credentials, keys, certificates, tokens, signing material or placeholder secrets.
3. Do not download dependencies, sources, tools or models without explicit approval.
4. Do not claim an OS build, boot, ISO or Android integration unless it was actually performed and verified.
5. Keep architecture and decision documents in the project-level `documentation/` directory.
6. Keep code status and development conventions in `DAYMATE OS_code/documentation/`.

## Rust core rules

- Use Rust 2021 edition.
- Keep `daymate-core` dependency-free and platform-independent.
- Do not add shell execution, arbitrary command execution, dynamic code loading or network access.
- Keep the `Action` enum closed. A new capability requires a code change, a policy rule and tests.
- Validate every typed parameter at the boundary.
- Treat missing policy rules as denial or `UnknownAction`, never as implicit allowance.
- Store only identifiers and decisions in audit events. Never store command text, note content or confirmation identifiers.
- Use `Result<T>` from `daymate_core::error`; include enough context to diagnose without leaking payloads.
- Prefer `Default` implementations over inherent `default()` methods.

## Kotlin core rules

- Use the closed sealed `Action` model. A new capability requires a code change, policy review and tests.
- Keep `daymate-core-kotlin` JVM-only and dependency-free apart from the Kotlin standard library.
- Do not add shell execution, arbitrary command execution, dynamic code loading or network access.
- Validate every request at the boundary using `ActionValidator`.
- Missing allow-list entries, capabilities or confirmations are denials, never implicit grants.
- Confirmation tokens are non-secret correlation identifiers. Never treat them as authentication secrets.
- Audit events must contain only action type identifiers, decisions and reason codes. Never store note text, reminder text, speech text, language input payloads or confirmation tokens.
- Configuration JSON is strict: reject unknown keys, duplicate keys, duplicate array values, wrong types and unknown enum identifiers. `DaymatePolicy` remains the final numeric-range authority.
- Platform permissions, secure token generation and confirmation UI belong in a future Android integration layer, not in this module.

## Formatting and static analysis

Before reporting any change as complete:

```powershell
python "DAYMATE OS_code\tools\verify_core.py"
python "DAYMATE OS_code\tools\verify_kotlin_core.py"
```

The scripts must pass:

- `cargo fmt --check` for every crate;
- `rustfmt --check` for project-local Rust tooling;
- `cargo clippy --offline --all-targets -- -D warnings`;
- the crate's test path, using the Windows offline self-test fallback on this host;
- Kotlin source compilation and all standalone Kotlin behavioural checks via the cached offline compiler.

If a check cannot run, report `BLOCKED` with the exact reason. Do not report it as passed.

## Tests

- Add behavioural checks to `src/bin/selftest.rs` when adding or changing core behaviour.
- Mirror those checks in `tests/policy_integration.rs` for hosts with a working libtest linker.
- Include negative tests: invalid input, disallowed requester, missing confirmation, duplicate rules and payload leakage.
- Record exact command output and exit codes in implementation documentation.

## Windows test shim rules

- `tools/windows_selftest.py` and `tools/windows_selftest_startup.rs` are development tooling only.
- They must discover tool paths at runtime; no user-specific absolute path may be committed.
- They must not install software or modify system state.
- Generated artifacts must stay under `tools/.daymate_build/` and remain Git-ignored.
- The shim is not product code and must never be included in an Android or AOSP build.

## Future platform layers

When Android integration becomes authorized:

- expose core decisions through explicit typed interfaces;
- execute actions only through Android APIs with appropriate permissions;
- present confirmation UI outside the core crate;
- enforce timeout and cancellation at the service boundary;
- preserve the audit privacy rules;
- review and record every dependency and license before inclusion.
