# daymate-core

Real, dependency-free Rust implementation of the DAYMATE core contract layer.

This crate is **not** an operating system, Android application or launcher. It is the independently testable foundation that a later AOSP-integrated DAYMATE system service will call.

## Implemented responsibilities

| Module | Responsibility |
|---|---|
| `action` | Closed set of typed actions, strict input validation, risk classification, request identifiers and confirmation identifiers |
| `policy` | Allow-list rules, requester restrictions, confirmation requirement, timeout bounds and evaluation without execution |
| `config` | Strict, dependency-free JSON parser and validated policy configuration loader |
| `audit` | Privacy-preserving decision events with bounded, sanitized reason text |
| `service` | Facade that evaluates a request and records the decision |
| `error` | Typed, payload-free error values |

## Safety properties

- Natural language cannot invent an action. Only variants of `Action` exist.
- No shell command execution, dynamic code execution or network access exists in this crate.
- No credentials, tokens, signing keys or certificates are generated.
- Audit events store identifiers only; command text and note content are never logged.
- Policy is allow-list based; missing rules produce `UnknownAction`.
- Consequential actions require a confirmation identifier before they can be allowed.

## Verification

From the project root:

```powershell
python "DAYMATE OS_code/tools/verify_core.py"
```

The verification script runs formatting checks, Clippy with warnings denied, and offline unit/integration tests. It never downloads dependencies because the crate has none.

## Integration boundary

A future platform layer must still:

1. provide Android permission checks and Binder/AIDL contracts;
2. execute actions through Android APIs, never through arbitrary shell commands;
3. present confirmation UI and produce confirmation identifiers;
4. enforce timeouts and cancellation at the service layer;
5. integrate audit events with the platform logging policy;
6. compile into an AOSP product only after a Linux build host is authorized.

Those steps are not implemented here and are not claimed as complete.
