# Voice architecture

This directory contains platform-neutral contracts and deterministic logic for
the DAYMATE voice path. It does **not** contain speech models, engines, audio
hardware access or recorded audio.

| Module | Purpose | Implemented |
|---|---|---|
| `audio/` | Bounded PCM frame model and capture/render interfaces | Models and interfaces |
| `wakeword/` | Engine-independent wake word contract and threshold test gate | Contract only; no model |
| `vad/` | Voice activity detection boundary and energy test detector | Deterministic helper |
| `asr/` | Offline ASR adapter registry and explicit unavailable adapter | Contract only; no engine |
| `tts/` | Local speech synthesis boundary and unavailable adapter | Contract only; no engine |
| `language/` | English, Hindi and romanised Hinglish deterministic detection | Heuristic, not trained LID |
| `context/` | Voice activation/privacy policy, bounded conversation and session state | Implemented |
| `nlu/` | Typed intents and rule-based English/Hindi/Hinglish parser | Deterministic parser, not trained NLU |
| `planner/` | Intent to canonical typed action mapping | Implemented; no execution |
| `safety/` | Fail-closed language, confidence, slot and intent gate | Implemented |
| `pipeline/` | End-to-end local turn wiring | Implemented with injected adapters |
| `integration/` | Deterministic voice-to-core bridge | Implemented; canonical core only |

Phase 1 activation is push-to-talk only. Local wake word requires explicit
enablement and an approved model, and remains `BLOCKED BY APPROVAL`. The default
privacy policy is local-only with no audio or transcript retention.

`VoicePipeline` produces a typed `PlannedAction` plus the originating `Intent`
and safety decision; it never executes an action. `VoiceCoreBridge` maps only
closed planner descriptors to canonical `daymate/core` typed actions, requires
touch/system approval for consequential actions, and never bypasses receipt or
confirmation authorities.

The unavailable ASR adapter returns an explicit unavailable result. No transcript
is fabricated from audio frames. Real engines, models, microphones and speakers
are not part of this repository.

Verify with `python "DAYMATE OS_code\build\verify_all.py"` from the workspace
root. Passing offline checks do not claim engine, Android runtime or hardware
behavior.
