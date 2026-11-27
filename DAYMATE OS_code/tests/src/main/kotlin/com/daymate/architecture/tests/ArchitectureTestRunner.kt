package com.daymate.architecture.tests

import com.daymate.accessibility.AccessibilityChange
import com.daymate.accessibility.AccessibilityPreferenceStore
import com.daymate.accessibility.AccessibilitySettingName
import com.daymate.apps.assistant.AssistantConversation
import com.daymate.apps.browser.BrowserDecision
import com.daymate.apps.browser.BrowserPolicy
import com.daymate.apps.files.FileQuery
import com.daymate.apps.files.FileScope
import com.daymate.apps.files.FileSort
import com.daymate.apps.notes.Note
import com.daymate.apps.notes.NoteStore
import com.daymate.apps.tasks.TaskItem
import com.daymate.apps.tasks.TaskState
import com.daymate.apps.tasks.TaskStore
import com.daymate.design.ContrastCalculator
import com.daymate.design.DesignTokens
import com.daymate.device.configuration.DeviceProfile
import com.daymate.graphics.AdaptiveLayoutPolicy
import com.daymate.graphics.WindowMetrics
import com.daymate.graphics.WindowSizeClass
import com.daymate.installer.InstallPlanner
import com.daymate.kernel.configuration.KernelConfigPolicy
import com.daymate.launcher.LauncherEntry
import com.daymate.launcher.LauncherModel
import com.daymate.recovery.RecoveryAction
import com.daymate.recovery.RecoveryActionPolicy
import com.daymate.security.AuditLog
import com.daymate.security.PrivacyBudget
import com.daymate.security.SecretRedactor
import com.daymate.services.ServiceCategory
import com.daymate.services.ServiceRegistry
import com.daymate.services.ServiceSpec
import com.daymate.settings.SettingsPreferences
import com.daymate.settings.SettingsStore
import com.daymate.shell.AdaptiveShell
import com.daymate.shell.AdaptiveShellLayout
import com.daymate.shell.ShellSurface
import com.daymate.platform.systemui.ConfirmationUiRequest
import com.daymate.platform.systemui.DaymateSystemStatus
import com.daymate.voice.asr.OfflineSpeechEngineRegistry
import com.daymate.voice.asr.SpeechEngineKind
import com.daymate.voice.asr.SpeechRecognitionAdapter
import com.daymate.voice.asr.SpeechRecognitionResult
import com.daymate.voice.asr.UnavailableSpeechRecognitionAdapter
import com.daymate.voice.audio.AudioFrame
import com.daymate.voice.context.VoiceActivation
import com.daymate.voice.context.VoiceActivationPolicy
import com.daymate.voice.context.VoiceContext
import com.daymate.voice.context.VoicePrivacyGuard
import com.daymate.voice.context.VoicePrivacyPolicy
import com.daymate.voice.language.LanguageDetector
import com.daymate.voice.nlu.IntentKind
import com.daymate.voice.nlu.RuleBasedIntentParser
import com.daymate.voice.pipeline.VoicePipeline
import com.daymate.voice.planner.ActionPlanner
import com.daymate.voice.safety.VoiceSafetyDecision
import com.daymate.voice.safety.VoiceSafetyGate
import com.daymate.voice.session.VoiceSessionController
import com.daymate.voice.session.VoiceSessionState
import com.daymate.voice.tts.UnavailableSpeechSynthesisAdapter
import com.daymate.voice.tts.Utterance
import com.daymate.voice.vad.EnergyVoiceActivityDetector
import com.daymate.voice.vad.VadDecision
import com.daymate.voice.wakeword.ThresholdWakeWordGate
import com.daymate.voice.wakeword.WakeWordConfig

private class Recorder {
    var checks = 0
        private set
    var failures = 0
        private set

    fun check(name: String, condition: Boolean) {
        checks++
        if (!condition) {
            failures++
            println("FAIL: $name")
        }
    }

    fun throws(name: String, block: () -> Unit) {
        checks++
        val threw = try {
            block()
            false
        } catch (_: IllegalArgumentException) {
            true
        }
        if (!threw) {
            failures++
            println("FAIL: $name")
        }
    }
}

private fun loudFrame(): AudioFrame = AudioFrame(
    sequence = 1,
    sampleRateHz = 16_000,
    channels = 1,
    samples = List(320) { Short.MAX_VALUE },
)

private fun quietFrame(): AudioFrame = AudioFrame(
    sequence = 2,
    sampleRateHz = 16_000,
    channels = 1,
    samples = List(320) { 0 },
)

/** Test-only transcript source; it does not perform recognition. */
private class FixedTranscriptAdapter(private val text: String) : SpeechRecognitionAdapter {
    override val id: String = "fixed-transcript-test"
    override val kind: SpeechEngineKind = SpeechEngineKind.TEST_ONLY

    override fun supports(languageTag: String): Boolean = languageTag in setOf("en", "en-IN", "hi", "hi-IN")

    override fun transcribe(frame: AudioFrame): SpeechRecognitionResult =
        SpeechRecognitionResult.Transcript(text, "en-IN")
}

fun main() {
    val r = Recorder()

    // Shell, launcher and SystemUI boundary
    r.check("default shell layout includes all surfaces", AdaptiveShellLayout.DEFAULT.surfaces.size == 6)
    r.check("explicit shell surface selected", AdaptiveShell.select(AdaptiveShellLayout.DEFAULT, ShellSurface.NOTES).surface == ShellSurface.NOTES)
    r.check("unknown shell surface falls back", AdaptiveShell.select(AdaptiveShellLayout.DEFAULT, null).surface == ShellSurface.ASSISTANT)
    r.throws("shell rejects duplicate surfaces") {
        AdaptiveShellLayout(listOf(ShellSurface.NOTES, ShellSurface.NOTES), ShellSurface.NOTES)
    }
    val launcher = LauncherModel(1)
    r.check("first launcher entry pinned", launcher.pin(LauncherEntry("com.daymate.notes", "Notes")))
    r.check("second launcher entry rejected", !launcher.pin(LauncherEntry("com.daymate.tasks", "Tasks")))
    r.check("launcher unpin succeeds", launcher.unpin("com.daymate.notes"))
    r.throws("launcher rejects malformed package") { LauncherEntry("notes", "Notes") }
    val status = DaymateSystemStatus(false, false, true, "Ready")
    r.check("SystemUI status accepts short text", status.statusText == "Ready")
    r.throws("SystemUI status rejects long text") {
        DaymateSystemStatus(false, false, true, "x".repeat(81))
    }
    r.throws("confirmation rejects blank token") { ConfirmationUiRequest("", "Continue?", 1L) }

    // Settings, accessibility and design
    val settings = SettingsStore()
    r.check("settings default is push-to-talk", settings.current().pushToTalkOnly)
    r.check("settings update applies", settings.update { it.copy(theme = com.daymate.settings.Theme.DARK) }.theme == com.daymate.settings.Theme.DARK)
    r.throws("settings rejects unsupported language") {
        settings.update { it.copy(languageTag = "fr") }
    }
    val a11y = AccessibilityPreferenceStore()
    r.check("accessibility default touch target", a11y.current().minimumTouchTargetDp == 48)
    r.check("accessibility change applies", a11y.apply(AccessibilityChange(AccessibilitySettingName.HIGH_CONTRAST, true)).highContrast)
    r.throws("accessibility rejects tiny touch target") {
        com.daymate.accessibility.AccessibilityPreferences(minimumTouchTargetDp = 16)
    }
    r.check("design contrast is finite", ContrastCalculator.contrastRatio(DesignTokens.SURFACE, DesignTokens.ON_SURFACE) > 4.5)
    r.throws("design rejects malformed color") { ContrastCalculator.contrastRatio("fff", "#FF000000") }

    // Services
    val services = ServiceRegistry()
    val bound = ServiceSpec("voice_service", ServiceCategory.BOUND, com.daymate.services.RestartPolicy.ON_BOOT, false)
    r.check("service registered", services.register(bound))
    r.check("duplicate service rejected", !services.register(bound))
    r.check("service registry contains one", services.all().size == 1)
    r.throws("exposed foreground service rejected") {
        ServiceSpec("bad_service", ServiceCategory.FOREGROUND, com.daymate.services.RestartPolicy.NEVER, true)
    }

    // Device, kernel, graphics, security, installer, recovery
    r.check("device baseline is frozen", DeviceProfile.FROZEN_BASELINE.apiLevel == 36)
    r.throws("device rejects non-x86_64") {
        DeviceProfile.FROZEN_BASELINE.copy(architecture = "arm64")
    }
    r.check("kernel policy accepts clean fragment", KernelConfigPolicy.validate(listOf("# comment", "CONFIG_X86_64=y")).isEmpty())
    r.check("kernel policy rejects SELinux disable", KernelConfigPolicy.validate(listOf("CONFIG_SECURITY_SELINUX_DISABLE=y")).size == 1)
    val metrics = WindowMetrics(1_400, 900, 1.0f)
    r.check("expanded window class", AdaptiveLayoutPolicy.sizeClass(metrics) == WindowSizeClass.EXPANDED)
    r.check("expanded window columns", AdaptiveLayoutPolicy.columns(metrics) == 3)
    r.check("compact window columns", AdaptiveLayoutPolicy.columns(WindowMetrics(500, 800, 1.0f)) == 1)
    r.throws("window rejects bad density") { WindowMetrics(800, 600, 0.1f) }
    r.check("phase 1 privacy is local only", PrivacyBudget.PHASE_1.localOnly)
    r.throws("privacy rejects audio retention") { PrivacyBudget.PHASE_1.copy(retainAudio = true) }
    val audit = AuditLog(2)
    audit.record("note.create", true)
    audit.record("reminder.create", false)
    audit.record("app.open", true)
    r.check("audit log bounded", audit.snapshot().size == 2)
    r.check("secret redacted", !SecretRedactor.redact("token=abcdef").contains("abcdef"))
    val installPlan = InstallPlanner.standardPlan("/dev/sdx")
    r.check("install plan requires confirmation", installPlan.requiresConfirmation())
    r.check("install plan has verification step", installPlan.steps.first().id == "verify-images")
    r.check("factory reset requires confirmation", RecoveryActionPolicy.requiresConfirmation(RecoveryAction.FACTORY_RESET))
    r.check("unverified update rejected", !RecoveryActionPolicy.isAllowed(RecoveryAction.APPLY_UPDATE, false))

    // Apps
    val notes = NoteStore()
    r.check("note saved", notes.save(Note("n1", "Idea", "Body", 1L)))
    r.check("duplicate note rejected", !notes.save(Note("n1", "Idea", "Body", 2L)))
    r.check("note found", notes.find("n1")?.title == "Idea")
    val tasks = TaskStore()
    tasks.add(TaskItem("t1", "Call", 1L))
    r.check("task transitions", tasks.transition("t1", TaskState.DONE))
    r.check("same task state rejected", !tasks.transition("t1", TaskState.DONE))
    val scope = FileScope("/sdcard/Daymate")
    r.check("file query matches", FileQuery(scope, "note", FileSort.NAME).matches("note.txt"))
    r.check("file query ignores case", FileQuery(scope, "NOTE", FileSort.NAME).matches("note.txt"))
    r.throws("file scope rejects traversal") { FileScope("/sdcard/../etc") }
    r.check("browser rejects external site", BrowserPolicy.decide("https://example.com") == BrowserDecision.REJECT)
    r.check("browser allows offline page", BrowserPolicy.decide("file:///sdcard/Daymate/index.html") == BrowserDecision.ALLOW_OFFLINE_PAGE)
    r.check("browser allows configured host", BrowserPolicy.decide("https://daymate.local") == BrowserDecision.ALLOW_HTTP)
    val conversation = AssistantConversation(2)
    conversation.add(false, "hello")
    conversation.add(true, "hi")
    conversation.add(false, "again")
    r.check("assistant conversation bounded", conversation.snapshot().size == 2)

    // Voice architecture
    r.throws("audio frame rejects mismatched samples") {
        AudioFrame(3, 16_000, 2, listOf(1, 2, 3))
    }
    val vad = EnergyVoiceActivityDetector()
    r.check("VAD detects loud frame", vad.detect(loudFrame()) == VadDecision.SPEECH)
    r.check("VAD detects silence", vad.detect(quietFrame()) == VadDecision.SILENCE)
    val gate = ThresholdWakeWordGate(WakeWordConfig("daymate", 16_000, 0.50))
    r.check("threshold gate accepts loud frame", gate.detect(loudFrame()).detected)
    r.check("threshold gate rejects silence", !gate.detect(quietFrame()).detected)
    r.throws("wake word rejects bad rate") { WakeWordConfig("daymate", 48_000, 0.5) }
    val registry = OfflineSpeechEngineRegistry()
    val unavailableAsr = UnavailableSpeechRecognitionAdapter()
    r.check("ASR adapter registered", registry.register(unavailableAsr))
    r.check("ASR duplicate rejected", !registry.register(unavailableAsr))
    r.check("ASR explicit unavailable", unavailableAsr.transcribe(loudFrame()) is SpeechRecognitionResult.Unavailable)
    r.check("ASR adapter is marked unavailable", unavailableAsr.kind == SpeechEngineKind.UNAVAILABLE)
    val unavailableTts = UnavailableSpeechSynthesisAdapter()
    r.check("TTS explicit unavailable", unavailableTts.synthesize(Utterance("Done", "en")) is com.daymate.voice.tts.SynthesisResult.Unavailable)
    r.throws("utterance rejects blank text") { Utterance(" ", "en") }
    val english = LanguageDetector.detect("open notes")
    r.check("English detected", english?.languageTag == "en-IN")
    val hindi = LanguageDetector.detect("नोट खोलो")
    r.check("Hindi detected", hindi?.languageTag == "hi-IN")
    r.check("unsupported language returns null", LanguageDetector.detect("xyzzy") == null)
    val noteIntent = RuleBasedIntentParser.parse("note buy milk", "en")
    r.check("note intent parsed", noteIntent.kind == IntentKind.CREATE_NOTE)
    val plan = ActionPlanner.plan(noteIntent)
    r.check("note action planned", plan?.actionTypeId == "create_note")
    r.check("unsupported intent has no plan", ActionPlanner.plan(RuleBasedIntentParser.parse("xyzzy", "en")) == null)
    val hinglishDetection = LanguageDetector.detect("nota banao milk")
    r.check(
        "Hinglish detection",
        hinglishDetection != null && hinglishDetection.languageTag == "en-IN" &&
            hinglishDetection.method == "hinglish_romanized",
    )
    val hinglishIntent = RuleBasedIntentParser.parse("nota banao milk", hinglishDetection!!.languageTag)
    r.check("Hinglish note intent parsed", hinglishIntent.kind == IntentKind.CREATE_NOTE)
    r.check("Hinglish note action planned", ActionPlanner.plan(hinglishIntent)?.actionTypeId == "create_note")
    val hindiReminder = RuleBasedIntentParser.parse("yaad dilao kal", "hi-IN")
    r.check("Hindi reminder intent parsed", hindiReminder.kind == IntentKind.CREATE_REMINDER)
    r.check("reminder requires confirmation", VoiceSafetyGate.evaluate(hindiReminder) is VoiceSafetyDecision.RequireConfirmation)
    val appIntent = RuleBasedIntentParser.parse("open notes", "en")
    r.check("open app action planned", ActionPlanner.plan(appIntent)?.parameters?.get("packageName") == "com.daymate.notes")
    val openSettings = RuleBasedIntentParser.parse("open settings", "en")
    r.check("settings navigation intent parsed", openSettings.kind == IntentKind.OPEN_SETTINGS)
    r.check("settings navigation planned", ActionPlanner.plan(openSettings)?.actionTypeId == "navigate_settings")
    r.check("settings mutation not planned", ActionPlanner.plan(
        RuleBasedIntentParser.parse("configure settings", "en"),
    ) == null)
    r.check("unsafe slot rejected", VoiceSafetyGate.evaluate(
        com.daymate.voice.nlu.Intent(
            IntentKind.CREATE_NOTE,
            "en",
            mapOf("text" to "run shell command"),
            0.9,
        ),
    ) is VoiceSafetyDecision.Reject)
    val context = VoiceContext(2)
    context.append(com.daymate.voice.context.TurnRole.USER, "open notes")
    context.append(com.daymate.voice.context.TurnRole.DAYMATE, "opening")
    context.append(com.daymate.voice.context.TurnRole.USER, "cancel")
    r.check("voice context bounded", context.snapshot().size == 2)
    r.check("voice context latest user text", context.latestUserText() == "cancel")
    val session = VoiceSessionController()
    r.check("session starts idle", session.state() == VoiceSessionState.IDLE)
    r.check("session starts listening", session.startListening())
    r.check("illegal transition rejected", session.complete() == false)
    val pipeline = VoicePipeline(unavailableAsr)
    val result = pipeline.process(loudFrame())
    r.check("pipeline reports unavailable engine", result.plannedAction == null && result.reason.contains("no local speech recognition engine"))
    r.check("pipeline fails session on unavailable engine", pipeline.sessionState() == VoiceSessionState.FAILED)

    r.check("push-to-talk is enabled by default", VoiceActivationPolicy.DEFAULT.allows(VoiceActivation.PUSH_TO_TALK))
    r.check("wake word is disabled by default", !VoiceActivationPolicy.DEFAULT.allows(VoiceActivation.WAKE_WORD))
    val enabledWakeWord = VoiceActivationPolicy(pushToTalkOnly = false, wakeWordEnabled = true)
    r.check("wake word requires explicit enablement", enabledWakeWord.allows(VoiceActivation.WAKE_WORD))
    r.check("local-only privacy policy accepted", VoicePrivacyGuard.accepts(VoicePrivacyPolicy.DEFAULT))
    r.check("audio retention policy rejected", !VoicePrivacyGuard.accepts(VoicePrivacyPolicy(retainAudio = true)))

    val activationPipeline = VoicePipeline(FixedTranscriptAdapter("note buy milk"))
    val blockedActivation = activationPipeline.process(loudFrame(), VoiceActivation.WAKE_WORD)
    r.check("disabled activation is fail-closed", blockedActivation.plannedAction == null && blockedActivation.reason.contains("disabled"))
    val transcriptPipeline = VoicePipeline(FixedTranscriptAdapter("note buy milk"))
    val typedTurn = transcriptPipeline.process(loudFrame())
    r.check("transcript pipeline produces typed plan", typedTurn.plannedAction?.actionTypeId == "create_note")
    r.check("transcript pipeline records safety allow", typedTurn.safetyDecision is VoiceSafetyDecision.Allow)
    val confirmationPipeline = VoicePipeline(FixedTranscriptAdapter("yaad dilao kal"))
    val confirmationTurn = confirmationPipeline.process(loudFrame())
    r.check("reminder turn waits for confirmation", confirmationTurn.plannedAction?.actionTypeId == "set_reminder")
    r.check("confirmation session state", confirmationPipeline.sessionState() == VoiceSessionState.AWAITING_CONFIRMATION)

    println("architecture checks: ${r.checks}, failures: ${r.failures}")
    if (r.failures > 0) throw IllegalStateException("${r.failures} architecture checks failed")
}
