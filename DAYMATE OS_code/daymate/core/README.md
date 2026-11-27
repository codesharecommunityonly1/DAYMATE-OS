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

---

## Kotlin DAYMATE Core (Phase 1 deliverable)

This directory now contains two independent implementations that share the same
decision-layer boundary:

- the original dependency-free Rust crate described above (`Cargo.toml`, `src/*.rs`);
- the Phase 1 Kotlin/JVM module required by the current implementation prompt
  (`build.gradle.kts`, `settings.gradle.kts`, `src/main/kotlin/`, `src/test/kotlin/`).

The original Rust README was preserved before this section was added as
`README.rust-backup.md`. Nothing from the Rust crate was removed.

### Kotlin module layout

```text
build.gradle.kts
settings.gradle.kts
src/main/kotlin/com/daymate/core/    # typed models, registry, validator, safety, dispatcher, context, facade
src/test/kotlin/com/daymate/core/tests/CoreTestRunner.kt
```

### Kotlin components

| Component | Responsibility |
|---|---|
| `Models.kt` | `DaymateAction`, `ActionCategory`, `ActionParameters`, `ActionResult`, `ActionStatus`, `ActionError`, `UserConfirmation`, `PermissionRequirement`, `ExecutionContext` and supporting typed values |
| `ActionRegistry.kt` | Typed action definitions, unique ids, duplicate rejection, capability metadata, discovery, safe settings navigation and reserved dangerous action |
| `ActionValidator.kt` | Required/type/value validation, allow-list checks, permission checks and canonical receipt requests |
| `TrustAuthorities.kt` | Single receipt and confirmation authorities, deny-all defaults, expiry and one-time consumption |
| `SafetyController.kt` | Risk classification and delegation of confirmation issue/consume/cancel/expiry to `ConfirmationAuthority` |
| `ActionDispatcher.kt` | Registered-handler dispatch, canonical receipt consumption, status tracking and contained handler errors |
| `TypedHandlers.kt` | Typed parameter adapter that re-checks `ParameterKind` before invoking a closed callback |
| `CoreConfiguration.kt` / `Json.kt` | Strict JSON, schema version 1, closed keys and atomic last-good configuration snapshots |
| `ContextManager.kt` | In-memory session, conversation, language, pending action and expiration state |
| `DaymateCore.kt` | facade joining the components into a local submit/confirm/cancel flow |

No arbitrary shell command, script path, process launcher, network call, Android
fake API, cloud database, credential or secret is present in the Kotlin module.

### Kotlin build and test

With normal Gradle dependency resolution:

```powershell
gradle --no-daemon -p 'DAYMATE OS_code\daymate\core' daymateCoreTests
```

On this host Gradle cannot resolve the Kotlin plugin marker in offline mode.
The verified path uses the already-cached Kotlin 1.9.23 compiler:

```powershell
python "DAYMATE OS_code\tools\verify_daymate_core.py"
```

That command compiles all Kotlin sources and runs `CoreTestRunner`. The last
executed run reported `sources: 12`, `kotlin_compile: exit_code=0`,
`kotlin_core_tests: exit_code=0` and `39 checks, 0 failures`.

### Usage sketch

```kotlin
val capabilities = object : CapabilityProvider {
    override fun grants(requester: Requester, capability: Capability) = true
}
val core = DaymateCore(
    capabilities = capabilities,
    tokenGenerator = object : ConfirmationTokenGenerator {
        override fun next(requestId: String, sequence: Long) = "token-$sequence"
    },
)
core.registerHandler(object : ActionHandler {
    override val typeId = DaymateActionTypes.CREATE_NOTE
    override fun handle(action: DaymateAction, context: ExecutionContext) =
        ActionResult(action.requestId, action.typeId, ActionStatus.SUCCEEDED)
})
```

A real platform layer must replace those test adapters with permission-checked
handlers and real confirmation UI. That integration is intentionally not
claimed as complete.
