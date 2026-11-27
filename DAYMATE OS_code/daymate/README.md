# DAYMATE platform-neutral foundations

Each subsystem directory holds independently understandable Kotlin models or
interfaces. None imports `android.*` APIs, because no AOSP source context exists
here.

- `core/`: preserved Rust crate and tested Kotlin Phase 1 typed-action core.
- `core-kotlin/`: preserved earlier Kotlin core implementation.
- `shell/`: adaptive surface layout and selection.
- `systemui/`: status and confirmation integration contract.
- `launcher/`: pinned entry model and bounded launcher state.
- `settings/`: language, push-to-talk, local-only and theme preferences.
- `services/`: service descriptor and registry for future platform mapping.
- `accessibility/`: large text, contrast, screen reader and touch-target policy.
- `design/`: design tokens and contrast calculation.

Android services, SystemUI contributions, launchers and settings UI must be
implemented inside an authorized AOSP checkout. See
`../documentation/INTEGRATION_BOUNDARIES.md`.
