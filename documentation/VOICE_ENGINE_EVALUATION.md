# Offline Voice Engine Evaluation

**Phase:** Phase 0 — evaluation only  
**Date:** 2026-11-27  
**Status:** No model, SDK, repository, or runtime was downloaded or installed. No accuracy or latency result is claimed.

## 1. Purpose

Evaluate candidate engines for DAYMATE's required voice pipeline:

```text
Microphone
  -> push-to-talk / local wake word
  -> voice activity detection
  -> offline ASR
  -> language detection
  -> local NLU
  -> safety validation
  -> Android action
  -> offline TTS
  -> visual and spoken response
```

The evaluation criteria are:

- fully offline operation;
- x86_64/Android compatibility;
- license suitability;
- model size and runtime memory;
- CPU cost;
- Hindi and English support;
- Hinglish/code-switching potential;
- streaming support;
- maintainability;
- ability to replace the engine later.

## 2. Recommended architecture decision

Use a **replaceable adapter architecture** and begin with a deterministic local command engine for common commands.

Recommended initial path:

| Pipeline stage | Initial recommendation |
|---|---|
| Activation | push-to-talk first; local wake word second |
| Wake word | sherpa-onnx KWS or openWakeWord, benchmark before choosing |
| VAD | Silero VAD via sherpa-onnx, or equivalent lightweight VAD |
| ASR | Vosk small models and/or sherpa-onnx streaming models |
| Language detection | locale selection first; spoken language ID via sherpa-onnx if needed |
| NLU | deterministic grammar/rule engine for core commands |
| TTS | eSpeak NG as small fallback; sherpa-onnx/Piper-class voices evaluated for quality |
| Hinglish | separate evaluation; no support claim until tested |

Do not permanently load a large ASR model, LLM, or TTS model. Load models only when the feature is active and release resources when idle.

## 3. Candidate matrix

Licenses reported here are from official repository/README/LICENSE pages reviewed in Phase 0. Model licenses must still be checked per artifact before download or bundling.

| Component | Candidate | Upstream license | Offline | x86_64 / Android fit | Strength | Concern |
|---|---|---|---|---|---|---|
| Wake word | openWakeWord | Apache 2.0 | Yes | ONNX/TFLite runtime; Android integration must be engineered | Custom wake word training; small models | Python-first project; pretrained words may be English-focused |
| Wake word / KWS | sherpa-onnx keyword spotting | Apache 2.0 | Yes | Android x64 supported | One framework for KWS, VAD, ASR, TTS, language ID | Model license varies; false-activation testing required |
| VAD | Silero VAD / sherpa-onnx VAD | MIT for Silero repo license; sherpa-onnx Apache 2.0 | Yes | Android x64 supported | Lightweight and widely used | Must benchmark on target CPU and noisy audio |
| ASR | Vosk | Engine Apache 2.0; model licenses vary | Yes | Android and x86 support documented | Small models ~40 MB; Hindi and English small models listed | Runtime memory around 300 MB for small models; accuracy not yet validated |
| ASR / TTS / language ID / VAD | sherpa-onnx | Apache 2.0 | Yes | Android x64 and Linux x86_64 supported | Unified local toolkit; streaming and non-streaming ASR | Many model choices; integration complexity; per-model licenses |
| ASR | whisper.cpp | MIT; model license must be verified per artifact | Yes | x86 AVX and quantization support | High transcription quality potential | CPU-heavy; likely too heavy for always-on core path |
| TTS | eSpeak NG | GPL-3.0 | Yes | Android/Linux support | Compact; 100+ languages; good accessibility fallback | Robotic quality; GPL obligations |
| TTS | Piper current OHF repo | GPL-3.0; voice licenses vary | Yes | Local neural TTS; C/C++ and other bindings | Better naturalness than formant synthesis | GPL and voice-specific licensing; integration review required |
| NLU | deterministic grammar/rules | DAYMATE-created code; no external model license | Yes | Excellent | Predictable, fast, safe | Limited to defined commands and phrases |
| Optional NLU/LLM | compact local model | Depends on model | Yes | Possible but hardware-dependent | Better flexible language understanding | High RAM/CPU; not core path |

## 4. Engine notes

### 4.1 openWakeWord

Official repository: <https://github.com/dscripka/openWakeWord>  
License reviewed: Apache License 2.0.

Findings:

- open-source wake word/phrase detection framework;
- supports pretrained models and custom model training;
- uses ONNX Runtime and TFLite runtimes;
- suitable in principle for local wake-word detection;
- Android integration is not automatic and must be engineered;
- custom Hindi wake word requires training and false-activation testing.

Decision: shortlist for evaluation, not yet selected.

### 4.2 sherpa-onnx

Official repository: <https://github.com/k2-fsa/sherpa-onnx>  
License reviewed: Apache 2.0.

Findings:

- offline speech-to-text, text-to-speech, VAD, keyword spotting, spoken language identification, and more;
- Android x64 support is documented;
- C++, C, Java, Kotlin, Python, and other bindings are available;
- supports streaming and non-streaming ASR;
- uses ONNX models with per-model licenses.

Decision: strongest unified candidate for a replaceable speech adapter. Evaluate Hindi/English models and resource use before selecting.

### 4.3 Vosk

Official repository: <https://github.com/alphacep/vosk-api>  
Model list: <https://alphacephei.com/vosk/models>  
Engine license reviewed: Apache 2.0.

Findings from official model list:

- small English US model: `vosk-model-small-en-us-0.15`, 40 MB, Apache 2.0;
- small Hindi model: `vosk-model-small-hi-0.22`, 42 MB, Apache 2.0;
- larger Hindi model: `vosk-model-hi-0.22`, 1.5 GB, Apache 2.0;
- small Indian English model: `vosk-model-small-en-in-0.4`, 36 MB, Apache 2.0;
- small models are recommended for mobile/desktop and typically require about 300 MB runtime memory;
- big models can require up to 16 GB and are unsuitable for DAYMATE's lightweight target.

Important: published word error rates are not guarantees for DAYMATE users, microphones, accents, noise, or Hindi/English code-switching.

Decision: shortlist small Apache 2.0 models for benchmark. Do not bundle large server models.

### 4.4 Silero VAD

Official repository: <https://github.com/snakers4/silero-vad>  
License reviewed: MIT.

Findings:

- lightweight voice activity detection is available;
- sherpa-onnx documents Silero VAD support;
- useful to prevent ASR from processing silence and noise.

Decision: shortlist as VAD layer. Measure false trigger and missed speech rates.

### 4.5 whisper.cpp

Official repository: <https://github.com/ggml-org/whisper.cpp>  
License reviewed: MIT.

Findings:

- C/C++ Whisper inference;
- x86 AVX support and integer quantization;
- suitable for local transcription experiments;
- may be CPU and memory heavy compared with small command-recognition models.

Decision: optional benchmark only. Do not make it mandatory for core voice commands.

### 4.6 eSpeak NG

Official repository: <https://github.com/espeak-ng/espeak-ng>  
License reviewed: GPL-3.0.

Findings:

- compact formant-synthesis TTS;
- supports more than 100 languages and accents;
- suitable for accessibility fallback where naturalness is less important than size and language availability.

Decision: shortlist as lightweight fallback only after license review is accepted.

### 4.7 Piper

Current official repository: <https://github.com/OHF-Voice/piper1-gpl>  
License reviewed: GPL-3.0. Voice licenses vary.

Findings:

- fast local neural text-to-speech;
- uses eSpeak NG for phonemization;
- voice quality generally better than formant synthesis;
- GPL obligations and individual voice licenses require review.

Decision: evaluate only if legal review accepts GPL-3.0 in the product distribution model.

## 5. Hindi, English, and Hinglish

### 5.1 English

English has the broadest model availability. Use small English models for benchmark first.

### 5.2 Hindi

Vosk lists Apache 2.0 Hindi models. sherpa-onnx also supports many local ASR/TTS models, but specific Hindi model licensing and quality must be verified individually.

Hindi support is not accepted until:

- recognition fixtures pass;
- TTS output is intelligible;
- Devanagari and romanized Hindi inputs are handled where intended;
- microphone and noise cases are tested.

### 5.3 Hinglish and code-switching

Hinglish must be evaluated separately. It is a code-switching problem, not merely Hindi plus English.

Risks:

- mixed script input;
- romanized Hindi;
- English verbs with Hindi grammar;
- confidence estimation failure;
- incorrect intent matching.

Initial approach:

1. keep Hinglish out of the core release claim;
2. collect a command fixture set;
3. test whether Hindi and English ASR models can be routed or combined;
4. evaluate deterministic phrase patterns for common mixed commands;
5. only claim support after measurable pass criteria are agreed.

## 6. Validation plan

No performance or accuracy numbers are claimed in Phase 0. The following metrics will be measured after approval.

### 6.1 Command fixture set

Create separate fixtures for:

- English;
- Hindi;
- Hinglish;
- noisy environment;
- different microphones;
- different accents;
- low-confidence commands;
- cancellation phrases;
- confirmation responses.

Initial command categories:

- open app;
- create note;
- create reminder;
- set alarm;
- create task;
- read notification;
- prepare message;
- open settings;
- control media.

### 6.2 Metrics

| Metric | Why it matters |
|---|---|
| Word error rate | ASR transcription quality |
| Intent accuracy | Whether the command is understood |
| False activation rate per hour | Wake-word privacy and usability |
| Missed activation rate | Wake-word reliability |
| Push-to-talk to capture latency | Responsiveness |
| ASR final latency | Responsiveness |
| TTS first-audio latency | Response feel |
| Peak RSS during recognition | Lightweight requirement |
| CPU load during recognition | Lightweight requirement |
| Idle CPU with wake word enabled | Power and performance |
| Model size on disk | Image size |
| Offline behavior with network disabled | Offline-first requirement |

### 6.3 Test environment

- approved Android 16 x86_64 virtual-device baseline;
- network disabled;
- cold start and warm start;
- repeated runs with median and p95 reported;
- trace captured with Perfetto where available.

## 7. Safety integration

The voice engine never directly performs an action. It produces a candidate intent with a confidence value. The action engine then:

1. validates the intent against the typed allow-list;
2. checks Android permissions;
3. checks user confirmation for consequential actions;
4. asks a clarification question when confidence is low;
5. executes only approved actions;
6. reports visible and spoken result.

This prevents a recognition error from silently sending a message, deleting a file, or making a call.

## 8. Wispr Flow boundary

Wispr Flow may be used for development dictation where appropriate. Its MCP connector is not an embeddable offline ASR engine and is not an API for dictation history. No Wispr Flow configuration was modified. Do not claim Wispr Flow as part of DAYMATE OS's offline speech stack unless a separate approved integration is designed and tested.

## 9. Current recommendation

Proceed later with a benchmark-only spike after approval:

1. add adapter interfaces, no external engine dependency;
2. benchmark Vosk small English/Hindi and sherpa-onnx candidates;
3. benchmark wake word using sherpa-onnx KWS and openWakeWord;
4. benchmark eSpeak NG fallback and one neural TTS candidate;
5. test deterministic NLU before considering any model-based NLU;
6. select engines based on measured accuracy, latency, RAM, CPU, and license fit.

No engine is finally selected in Phase 0.
