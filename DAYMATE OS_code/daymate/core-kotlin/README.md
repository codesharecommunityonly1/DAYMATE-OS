# DAYMATE Core Kotlin

Standalone Kotlin/JVM implementation of the DAYMATE decision layer. It is not an Android app, AOSP module or SystemUI component.

## What is implemented

- closed typed action set: open app, create note, set reminder, media control, accessibility change, speak, cancel;
- allow-list policy for package names, requester types, language tags, text length and reminder delays;
- internal capability checks through an adapter interface;
- explicit confirmation challenges, approval, rejection and cancellation;
- confirmation timeout and invalid/duplicate token handling;
- safe dispatcher boundary with success/failure states;
- dependency-free strict JSON policy loading with duplicate-key and unknown-key rejection;
- payload-free audit events;
- 31 standalone behavioural checks.

No arbitrary shell execution, network access or Android API call exists in this module.

## Layout

```text
src/main/kotlin/com/daymate/core/       # actions, policy, validation, engine, config parser
src/test/kotlin/com/daymate/core/tests/
build.gradle.kts
settings.gradle.kts
```

## Build and test

In a normal environment with resolvable Kotlin plugin metadata:

```powershell
gradle -p 'DAYMATE OS_code\daymate\core-kotlin' daymateCoreTests
```

On this host, Gradle is blocked by offline-cache metadata gaps. Use the verified offline compiler path from the project root:

```powershell
python "DAYMATE OS_code\tools\verify_kotlin_core.py"
```

The offline verifier uses an already-cached Kotlin 1.9.23 compiler and writes generated classes to `tools/.kotlin_build/`.

## Future integration boundary

A future Android 16 service must provide concrete implementations of `CapabilityStatus`, `SafeActionDispatcher` and `ConfirmationTokenGenerator`, plus real confirmation UI and permissions. This module deliberately does not grant permissions or execute actions against Android APIs.
