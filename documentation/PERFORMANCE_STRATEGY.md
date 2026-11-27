# Performance Strategy

**Phase:** Phase 0 — measurement plan only  
**Date:** 2026-11-27  
**Status:** No performance test was run. No result or target is presented as measured.

## 1. Principle

DAYMATE must be lightweight, responsive, and stable. Performance claims require evidence from the selected hardware and build. No claim such as “fast”, “lag-free”, or “low RAM” is acceptable without a repeatable measurement.

This report defines the performance process before implementation begins.

## 2. Hardware context

The original development environment was suitable for light analysis and limited virtual-machine testing, but not for a comfortable full Android 16 platform build. Exact host specifications and hypervisor configuration are intentionally omitted from this public document.

The performance reference is the approved Linux build/VM environment and, later, the intended PC class. The original development environment is not the product hardware target.

## 3. Performance budget policy

The formal performance budget must be established after the first unmodified Android 16 baseline boots.

Process:

1. build unmodified baseline;
2. measure all metrics with a fixed script and environment;
3. record median and p95 over repeated runs;
4. define DAYMATE budget relative to that baseline;
5. compare every major DAYMATE build;
6. investigate and document regressions.

Candidate gate after baseline is established:

| Area | Candidate gate |
|---|---|
| Cold boot to shell ready | no more than +10% vs baseline |
| Shell app cold launch | no more than +10% vs baseline |
| Idle RAM | no more than +15% vs baseline |
| Idle CPU | no sustained increase that prevents idle |
| Voice activation latency | below agreed threshold after benchmark |
| ASR/TTS latency | below agreed threshold after benchmark |
| Image size | tracked; growth must be justified |

These are proposed gates, not measured results and not final until baseline data exists.

## 4. Lean OS product

Rules:

- start from a minimal AOSP product configuration;
- include only required DAYMATE system apps and services;
- exclude demos and unused preinstalled packages;
- avoid duplicate system components;
- avoid unnecessary background daemons;
- keep integrations modular;
- prefer platform APIs over large third-party frameworks;
- avoid unnecessary compatibility layers;
- do not remove essential Android framework components merely to reduce size.

Platform components that must remain functionally intact include ART, Binder, core framework services, package manager, activity/window management, input, audio, surface rendering, permissions, and SELinux.

## 5. Lightweight voice intelligence

Rules:

- deterministic local command engine for common commands;
- lightweight wake word, user-controlled;
- large models loaded only when needed;
- quantized models only after quality testing;
- release inference resources after use;
- streaming recognition where supported;
- never run multiple ASR engines simultaneously;
- no permanently loaded large LLM;
- advanced intelligence is optional, not required.

Recommended lifecycle:

```text
Boot: no ASR model loaded except optional wake word
Push-to-talk: load/activate ASR -> recognize -> release or park model according to policy
Wake word: lightweight detector only; activates full ASR on detection
TTS: load selected voice on demand; release after idle timeout
```

## 6. UI performance

Rules:

- use Jetpack Compose where appropriate;
- avoid unnecessary recomposition;
- use lazy lists for large collections;
- disable expensive blur/ Glass effects across whole interface;
- avoid continuously running animations;
- provide reduced-motion setting;
- avoid unnecessary background rendering;
- use hardware acceleration where supported;
- use window size classes instead of duplicated layout systems;
- test with keyboard, mouse, touch, and accessibility settings enabled.

Measurement:

- frame timeline / jank via Perfetto;
- cold and warm app launch traces;
- recomposition counts where instrumented;
- memory use across configuration changes.

## 7. Background execution

Rules:

- foreground service only when genuinely required;
- respect Android background execution limits;
- WorkManager for deferrable work;
- AlarmManager for time-sensitive reminders;
- avoid unnecessary wake locks;
- stop idle microphone listeners when disabled;
- make voice-service lifecycle explicit;
- cancel recognition when user stops or leaves the flow.

Service policy:

| Service | Foreground? | Reason |
|---|---|---|
| Voice service during active listening | Yes | User-visible microphone use |
| Wake word detector | Policy decision | Must be visible and user-controlled; measure idle cost |
| Task/reminder scheduling | No | Use alarms/WorkManager |
| Model manager download | User-visible progress | Only during user-approved download |
| Update manager | User-visible when active | Only during user-approved update |

## 8. Metrics to measure

### 8.1 Boot

- power-on to bootloader;
- bootloader to kernel;
- kernel to Android init;
- init to system server ready;
- system server ready to DAYMATE shell ready;
- first usable microphone control.

### 8.2 Memory

- idle total system RAM;
- per-process PSS;
- native heap;
- ART heap;
- model memory;
- memory after repeated voice sessions;
- low-memory killer events.

### 8.3 CPU

- idle CPU percentage;
- wake word CPU;
- ASR CPU;
- TTS CPU;
- UI rendering CPU;
- scheduler latency during voice interaction.

### 8.4 GPU / rendering

- frame timeline;
- dropped frames;
- GPU memory where available;
- renderer process CPU;
- effects cost;
- behavior with hardware acceleration disabled.

### 8.5 Voice

- push-to-talk press to capture start;
- end of speech to ASR final result;
- intent decision latency;
- TTS first-audio latency;
- false activation rate;
- missed activation rate;
- recognition latency with network disabled.

### 8.6 Storage

- system image size;
- vendor/model payload size;
- data partition growth after voice sessions;
- cache growth;
- update payload size.

### 8.7 Power

Power metrics are hardware-dependent. Measure only where the target device provides reliable battery/power data. Do not invent power numbers.

## 9. Tooling

Planned tools after approval:

| Tool | Purpose |
|---|---|
| Perfetto | Android/Linux system tracing, frame timeline, CPU scheduling, memory |
| `adb shell dumpsys` | Service state, memory, activity, power, audio |
| `adb shell top` / `ps` | Process CPU and memory snapshot |
| `free`, `vmstat`, `/proc/meminfo` | Linux-level memory/CPU context |
| simpleperf | Native and Java/Kotlin callstack sampling |
| Android Studio profilers | App-level CPU/memory profiling where available |
| logcat | Errors, lifecycle, service behavior |
| command fixture runner | Repeatable voice command tests |

Perfetto is the default Android tracing system and supports local, browser-based trace visualization and SQL analysis. Official source: <https://perfetto.dev/docs/>

## 10. Measurement procedure

Each benchmark run must record:

1. exact source tag and DAYMATE patch revisions;
2. kernel tag/config;
3. build variant;
4. VM or hardware profile;
5. RAM/CPU allocation;
6. network state;
7. accessibility settings;
8. language/locale;
9. model versions and checksums;
10. trace files or summarized results;
11. number of runs;
12. median and p95.

Minimum repeat count:

- boot: 5 runs after one warm-up;
- app launch: 10 runs;
- voice latency: 30 utterances per language/category;
- idle memory: 3 sessions of at least 10 minutes;
- false wake activation: at least 1 hour of silence/noise per configuration.

These counts are proposed and may be revised when test infrastructure exists.

## 11. Regression handling

When a regression is found:

1. capture the exact trace and environment;
2. identify root cause;
3. make a minimal fix;
4. re-run the failed benchmark;
5. run related benchmarks;
6. record result in the phase test report;
7. do not skip the gate.

## 12. Current status

No baseline exists yet. No boot time, RAM, CPU, GPU, voice latency, image size, or power result has been measured for DAYMATE OS.
