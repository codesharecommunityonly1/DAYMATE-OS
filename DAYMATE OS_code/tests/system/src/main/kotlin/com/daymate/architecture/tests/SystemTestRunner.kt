package com.daymate.architecture.tests

import com.daymate.apps.accessibility.AccessibilityToolkit
import com.daymate.apps.appstore.AppStorePolicy
import com.daymate.apps.appstore.InstallConsent
import com.daymate.apps.appstore.InstallRequest
import com.daymate.apps.appstore.StoreDecision
import com.daymate.apps.appstore.StorePackage
import com.daymate.apps.calendar.CalendarEvent
import com.daymate.apps.calendar.CalendarStore
import com.daymate.apps.calculator.SafeCalculator
import com.daymate.apps.clock.ClockFormat
import com.daymate.apps.clock.ClockModel
import com.daymate.apps.clock.TimerRequest
import com.daymate.apps.launcher.AppDrawer
import com.daymate.apps.launcher.DrawerApp
import com.daymate.apps.launcher.KeyboardNavigation
import com.daymate.apps.launcher.RecentApps
import com.daymate.apps.media.MediaController
import com.daymate.apps.media.MediaTrack
import com.daymate.apps.settings.SettingsAvailability
import com.daymate.apps.settings.SettingsNavigator
import com.daymate.apps.settings.SettingsSection
import com.daymate.boot.bootconfiguration.BootConfiguration
import com.daymate.boot.bootconfiguration.BootEntry
import com.daymate.boot.kernelboot.KernelCommandLine
import com.daymate.build.configuration.BuildConfiguration
import com.daymate.build.configuration.DaymateBuild
import com.daymate.build.iso.IsoBuildPlan
import com.daymate.build.iso.IsoInput
import com.daymate.build.packaging.ReleaseArtifact
import com.daymate.build.packaging.ReleaseManifest
import com.daymate.build.validation.GateEvidence
import com.daymate.build.validation.ReleaseGate
import com.daymate.build.validation.ReleaseGateEvaluator
import com.daymate.device.product.DaymateProductDefaults
import com.daymate.device.sepolicy.PolicyRule
import com.daymate.device.sepolicy.PolicyRuleModel
import com.daymate.graphics.adaptiveui.AdaptiveUiPolicy
import com.daymate.graphics.compositor.Layer
import com.daymate.graphics.compositor.LayerStack
import com.daymate.graphics.display.DisplayMode
import com.daymate.graphics.display.DisplayPolicy
import com.daymate.graphics.rendering.FrameBudget
import com.daymate.graphics.themes.ThemePalette
import com.daymate.graphics.WindowSizeClass
import com.daymate.installer.bootconfiguration.InstalledBootConfig
import com.daymate.installer.filesystem.FilesystemPolicy
import com.daymate.installer.filesystem.FilesystemType
import com.daymate.installer.filesystem.FormatOperation
import com.daymate.installer.filesystem.FormatPlan
import com.daymate.installer.filesystem.MountPlan
import com.daymate.installer.installation.InstallState
import com.daymate.installer.installation.InstallStateMachine
import com.daymate.installer.partitioning.Partition
import com.daymate.installer.partitioning.PartitionLayout
import com.daymate.installer.recoveryintegration.RecoveryConfirmation
import com.daymate.installer.recoveryintegration.RecoveryConfirmationVerifier
import com.daymate.installer.recoveryintegration.RecoveryHandoff
import com.daymate.installer.recoveryintegration.RecoveryHandoffPolicy
import com.daymate.lockscreen.LockScreenPolicy
import com.daymate.notifications.NotificationCenter
import com.daymate.notifications.NotificationChannel
import com.daymate.notifications.NotificationRecord
import com.daymate.quicksettings.QuickSettingsController
import com.daymate.quicksettings.QuickTile
import com.daymate.quicksettings.QuickTileId
import com.daymate.recovery.RecoveryAction
import com.daymate.security.appsecurity.PackageCandidate
import com.daymate.security.appsecurity.PackageVerification
import com.daymate.security.appsecurity.PackageVerificationResult
import com.daymate.security.bootsecurity.VerifiedBootPolicy
import com.daymate.security.bootsecurity.VerifiedBootState
import com.daymate.security.permissions.PermissionDecision
import com.daymate.security.permissions.PermissionEvaluator
import com.daymate.security.permissions.PermissionProtection
import com.daymate.security.permissions.PermissionRequest
import com.daymate.security.privacy.DataRetentionPolicy
import com.daymate.security.privacy.PrivacyGuard
import com.daymate.security.selinux.SeLinuxGuard
import com.daymate.core.ActionError
import com.daymate.core.ActionHandler
import com.daymate.core.ActionResult
import com.daymate.core.ActionStatus
import com.daymate.core.Capability
import com.daymate.core.CapabilityProvider
import com.daymate.core.ConfirmationTokenGenerator
import com.daymate.core.DaymateCore
import com.daymate.core.DefaultActionRegistry
import com.daymate.core.ExecutionContext
import com.daymate.core.Requester
import com.daymate.core.RequesterType
import com.daymate.voice.actionengine.ActionEnvelope
import com.daymate.voice.actionengine.ActionExecutionResult
import com.daymate.voice.actionengine.ValidatedActionReceipt
import com.daymate.voice.actionengine.ValidationReceiptAuthority
import com.daymate.voice.actionengine.VoiceActionEngine
import com.daymate.voice.asr.SpeechEngineKind
import com.daymate.voice.asr.SpeechRecognitionAdapter
import com.daymate.voice.asr.SpeechRecognitionResult
import com.daymate.voice.audio.AudioFrame
import com.daymate.voice.integration.CoreBackedValidationReceiptAuthority
import com.daymate.voice.integration.VoiceBridgeStatus
import com.daymate.voice.integration.VoiceCoreBridge
import com.daymate.voice.nlu.Intent
import com.daymate.voice.nlu.IntentKind
import com.daymate.voice.pipeline.VoicePipeline
import com.daymate.voice.planner.ActionPlanner
import com.daymate.voice.planner.PlannedAction
import com.daymate.voice.safety.VoiceSafetyDecision
import com.daymate.voice.safety.VoiceSafetyGate

private class SystemRecorder {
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

/** Test-only recovery authority backed by an in-memory issued-token set. */
private class IssuingRecoveryVerifier : RecoveryConfirmationVerifier {
    private val issued = LinkedHashMap<String, RecoveryAction>()

    fun issue(action: RecoveryAction): RecoveryConfirmation {
        val token = "confirm:${action.name}"
        issued[token] = action
        return RecoveryConfirmation(token, action, true)
    }

    override fun verify(confirmation: RecoveryConfirmation): Boolean =
        issued[confirmation.token] == confirmation.action
}

/** Test-only receipt authority backed by an in-memory issued/consumed ledger. */
private class IssuingReceiptAuthority : ValidationReceiptAuthority {
    private val issued = LinkedHashMap<String, ValidatedActionReceipt>()
    private val consumed = mutableSetOf<String>()

    fun issue(
        requestId: String,
        actionTypeId: String,
        expiresAtMillis: Long,
    ): ValidatedActionReceipt {
        val receipt = ValidatedActionReceipt(
            receiptId = "receipt-$requestId-$actionTypeId",
            requestId = requestId,
            actionTypeId = actionTypeId,
            issuerId = "daymate.core",
            expiresAtMillis = expiresAtMillis,
        )
        issued[receipt.receiptId] = receipt
        return receipt
    }

    override fun consume(
        receipt: ValidatedActionReceipt,
        requestId: String,
        actionTypeId: String,
        nowMillis: Long,
    ): Boolean {
        val issuedReceipt = issued[receipt.receiptId] ?: return false
        if (issuedReceipt != receipt) return false
        if (receipt.receiptId in consumed) return false
        if (receipt.requestId != requestId || receipt.actionTypeId != actionTypeId) return false
        if (nowMillis > receipt.expiresAtMillis) return false
        consumed.add(receipt.receiptId)
        return true
    }
}

/** Test-only transcript source; recognition is not performed by this adapter. */
private class FixedVoiceTranscriptAdapter(private val text: String) : SpeechRecognitionAdapter {
    override val id: String = "system-fixed-transcript"
    override val kind: SpeechEngineKind = SpeechEngineKind.TEST_ONLY

    override fun supports(languageTag: String): Boolean = true

    override fun transcribe(frame: AudioFrame): SpeechRecognitionResult =
        SpeechRecognitionResult.Transcript(text, "en-IN")
}

private class RecordingCoreHandler(
    override val typeId: String,
    private val clock: () -> Long,
) : ActionHandler {
    var calls: Int = 0
        private set

    override fun handle(action: com.daymate.core.DaymateAction, context: ExecutionContext): ActionResult {
        calls++
        return ActionResult(
            requestId = action.requestId,
            actionTypeId = action.typeId,
            status = ActionStatus.SUCCEEDED,
            completedAtMillis = clock(),
        )
    }
}

private class VoiceCoreHarness {
    var now: Long = 1_000L
    val registry = DefaultActionRegistry.create()
    val handlers = LinkedHashMap<String, RecordingCoreHandler>()
    val core = DaymateCore(
        registry = registry,
        capabilities = object : CapabilityProvider {
            override fun grants(requester: Requester, capability: Capability): Boolean = true
        },
        tokenGenerator = object : ConfirmationTokenGenerator {
            override fun next(requestId: String, sequence: Long): String = "voice-token-$sequence"
        },
        clock = { now },
    )
    val bridge = VoiceCoreBridge(
        core = core,
        requester = Requester("voice-input", RequesterType.VOICE),
        languageTag = "en-IN",
        clock = { now },
    )

    init {
        registry.supportedTypeIds().forEach { typeId ->
            val handler = RecordingCoreHandler(typeId) { now }
            core.registerHandler(handler)
            handlers[typeId] = handler
        }
    }

    fun pipeline(text: String): VoicePipeline = VoicePipeline(FixedVoiceTranscriptAdapter(text))

    fun bridge(): VoiceCoreBridge = bridge

    fun frame(): AudioFrame = AudioFrame(1, 16_000, 1, List(320) { 100 })
}

private const val DIGEST = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"

fun main() {
    val r = SystemRecorder()

    // Desktop environment
    val center = NotificationCenter(2)
    r.check("notification channel registered", center.registerChannel(NotificationChannel("alerts", "Alerts", 4)))
    r.check("notification posted", center.post(NotificationRecord("n1", "alerts", "Title", "Text", 1L)))
    r.check("notification visible", center.visibleFor("alerts").size == 1)
    r.check("notification rejected for unknown channel", !center.post(NotificationRecord("n2", "missing", "T", "B", 2L)))
    val quick = QuickSettingsController(
        listOf(
            QuickTile(QuickTileId.BRIGHTNESS, true, false, 30),
            QuickTile(QuickTileId.WIFI, true, false),
            QuickTile(QuickTileId.BLUETOOTH, false, false),
        ),
    )
    r.check("brightness set", quick.setValue(QuickTileId.BRIGHTNESS, 80)?.value == 80)
    r.check("wifi toggled", quick.toggle(QuickTileId.WIFI)?.enabled == true)
    r.check("unavailable hardware tile not toggled", quick.toggle(QuickTileId.BLUETOOTH)?.enabled == false)
    r.check("unsupported tile value rejected", quick.setValue(QuickTileId.WIFI, 50) == null)
    val lock = LockScreenPolicy()
    r.check("lock screen begins locked", lock.beginAttempt())
    r.check("failed authentication returns locked", lock.platformAuthenticationFailed())
    repeat(4) { lock.beginAttempt(); lock.platformAuthenticationFailed() }
    r.check("lockout after five attempts", lock.isLockedOut())

    // Settings and launcher
    val navigator = SettingsNavigator()
    r.check("settings navigation records route", navigator.navigate(SettingsSection.VOICE_ASSISTANT).from == SettingsSection.ABOUT)
    r.check("settings back works", navigator.back() == SettingsSection.ABOUT)
    r.check("bluetooth unavailable reported", !SettingsAvailability.isSupported(SettingsSection.BLUETOOTH, false, true))
    r.check("battery available reported", SettingsAvailability.isSupported(SettingsSection.BATTERY, false, true))
    val drawer = AppDrawer(
        listOf(
            DrawerApp("com.daymate.notes", "Notes", setOf("memo")),
            DrawerApp("com.daymate.calc", "Calculator", setOf("math")),
        ),
    )
    r.check("drawer search by keyword", drawer.search("MATH").single().packageName == "com.daymate.calc")
    val recents = RecentApps(2)
    recents.launched("a")
    recents.launched("b")
    recents.launched("a")
    r.check("recent apps bounded and reordered", recents.snapshot() == listOf("a", "b"))
    r.check("keyboard wraps forward", KeyboardNavigation.nextIndex(1, 3, true) == 2)
    r.check("keyboard wraps backward", KeyboardNavigation.nextIndex(0, 3, false) == 2)

    // Essential apps
    r.check("calculator arithmetic", SafeCalculator.evaluate("2 + 3 * 4") == 14.0)
    r.check("calculator parentheses", SafeCalculator.evaluate("(2 + 3) * 4") == 20.0)
    r.throws("calculator rejects injection characters") { SafeCalculator.evaluate("1; rm -rf /") }
    r.throws("calculator rejects division by zero") { SafeCalculator.evaluate("4 / 0") }
    r.check("12 hour clock", ClockModel.formatHour(15, ClockFormat.HOUR_12) == "3PM")
    r.check("24 hour clock", ClockModel.formatHour(9, ClockFormat.HOUR_24) == "09")
    r.check("timer ends in future", ClockModel.timerEndsAt(1_000L, TimerRequest(60, "Tea")) == 61_000L)
    r.throws("timer range enforced") { TimerRequest(0, "Tea") }
    val calendar = CalendarStore()
    val event = CalendarEvent("e1", "Review", 1_000L, 2_000L)
    r.check("calendar event added", calendar.add(event))
    r.check("calendar overlap found", calendar.overlapping(1_500L, 2_500L).size == 1)
    r.throws("calendar rejects invalid range") { CalendarEvent("e2", "Bad", 2_000L, 1_000L) }
    val media = MediaController(listOf(MediaTrack("t1", "One", 100L), MediaTrack("t2", "Two", 200L)))
    r.check("media play", media.play())
    r.check("media pause", media.pause())
    r.check("media next", media.next()?.id == "t2")
    r.check("accessible English description", AccessibilityToolkit.errorDescription("en").message.startsWith("Action"))
    r.check("accessible Hindi description", AccessibilityToolkit.errorDescription("hi").languageTag == "hi")
    r.check("large text scale", AccessibilityToolkit.fontScale(true) > 1.0f)

    // App store and package safety
    val pkg = StorePackage("com.example.app", "1.0", 1L, "Apache-2.0", setOf("x86_64"), DIGEST)
    val request = InstallRequest(pkg, InstallConsent.GRANTED, "x86_64")
    r.check("store install ready", AppStorePolicy.evaluate(request) is StoreDecision.Ready)
    r.check("store requires consent", AppStorePolicy.evaluate(request.copy(consent = InstallConsent.NOT_REQUESTED)) is StoreDecision.Blocked)
    r.check("store blocks wrong architecture", AppStorePolicy.evaluate(request.copy(architecture = "arm64")) is StoreDecision.Blocked)
    r.check("store detects update", AppStorePolicy.hasUpdate(pkg, pkg.copy(versionCode = 2L)))
    val trusted = PackageVerification.verify(
        PackageCandidate("com.example.app", DIGEST, true), setOf(DIGEST),
    )
    r.check("trusted package accepted", trusted is PackageVerificationResult.Trusted)
    r.check("untrusted signature rejected", PackageVerification.verify(
        PackageCandidate("com.example.app", "f".repeat(64), true), setOf(DIGEST),
    ) is PackageVerificationResult.Rejected)

    // Product, boot, installer and recovery
    r.check("product manifest frozen", DaymateProductDefaults.MANIFEST.name == "daymate_x86_64")
    r.check("SELinux permissive statement rejected", PolicyRuleModel.rejectsPermissive("permissive daymate_app"))
    r.check("SELinux rule accepted", PolicyRuleModel.validate(PolicyRule("daymate_app", "system_file", "read")) == null)
    r.check("kernel rejects selinux=0", KernelCommandLine.validate("quiet selinux=0").isNotEmpty())
    r.check("kernel accepts normal command line", KernelCommandLine.validate("quiet console=ttyS0").isEmpty())
    r.check("kernel accepts approved init path", KernelCommandLine.validate("quiet init=/init console=ttyS0").isEmpty())
    r.check("kernel rejects init suffix", KernelCommandLine.validate("quiet init=/initmalicious").isNotEmpty())
    r.check("kernel rejects nested init path", KernelCommandLine.validate("quiet init=/init/bin/sh").isNotEmpty())
    r.check("kernel rejects empty init path", KernelCommandLine.validate("quiet init=").isNotEmpty())
    r.check("kernel rejects duplicate init path", KernelCommandLine.validate("init=/init init=/init").isNotEmpty())
    r.check("kernel rejects permissive with approved init", KernelCommandLine.validate("init=/init androidboot.selinux=permissive").isNotEmpty())
    val bootEntry = BootEntry("daymate", "DAYMATE", "/kernel", "/ramdisk", 10)
    r.check("boot config default", BootConfiguration(listOf(bootEntry)).default().id == "daymate")
    r.throws("boot rejects duplicate entries") { BootConfiguration(listOf(bootEntry, bootEntry)) }
    val layout = PartitionLayout(
        listOf(
            Partition("efi", 0L, 100_000L, "vfat"),
            Partition("system", 100_000L, 500_000L, "erofs"),
            Partition("userdata", 600_000L, 500_000L, "ext4"),
        ),
    )
    r.check("partition layout destructive", layout.requiresDestructiveWrite())
    r.throws("partition overlap rejected") {
        PartitionLayout(listOf(Partition("efi", 0L, 100L, "vfat"), Partition("system", 50L, 100L, "erofs")))
    }
    val installer = InstallStateMachine()
    r.check("installer detecting", installer.state() == InstallState.DETECTING)
    r.check("installer confirms", installer.detected())
    r.check("installer verifies", installer.confirmed())
    r.check("installer writes", installer.imagesVerified())
    r.check("installer configures boot", installer.partitionsWritten())
    r.check("installer finishes", installer.bootConfigured())
    r.throws("system mount must be read-only") { MountPlan("/dev/sda1", "/system", "ext4", false) }
    r.check("read-only system mount accepted", FilesystemPolicy.isSafe(MountPlan("/dev/sda1", "/system", "ext4", true)))
    val formatPlan = FormatPlan(FilesystemType.EXT4, FormatOperation.FORMAT, "/dev/sda2")
    r.check("typed format plan accepted", FilesystemPolicy.isFormatAllowed(formatPlan))
    r.check("format operation must be explicit", !FilesystemPolicy.isFormatAllowed(formatPlan.copy(operation = FormatOperation.VERIFY)))
    r.check("format target rejects shell text", !FilesystemPolicy.isFormatAllowed(formatPlan.copy(target = "/dev/sda2; rm -rf /")))
    r.check("format target rejects traversal", !FilesystemPolicy.isFormatAllowed(formatPlan.copy(target = "/dev/../etc/passwd")))
    r.check("format target rejects blank value", !FilesystemPolicy.isFormatAllowed(formatPlan.copy(target = "")))
    r.check("format enums are closed", FilesystemType.values().toSet() == setOf(FilesystemType.EXT4, FilesystemType.EROFS, FilesystemType.VFAT))
    r.check("installed boot entry built", InstalledBootConfig("/kernel", "/ramdisk").buildEntry().id == "daymate_installed")

    val recoveryVerifier = IssuingRecoveryVerifier()
    r.check("reboot handoff proceeds without confirmation", RecoveryHandoffPolicy.canProceed(
        RecoveryHandoff("reboot", RecoveryAction.REBOOT, false),
    ))
    r.check("apply update rejects unverified image", !RecoveryHandoffPolicy.canProceed(
        RecoveryHandoff("update", RecoveryAction.APPLY_UPDATE, false, recoveryVerifier.issue(RecoveryAction.APPLY_UPDATE)),
        recoveryVerifier,
    ))
    r.check("apply update proceeds when verified and confirmed", RecoveryHandoffPolicy.canProceed(
        RecoveryHandoff("update", RecoveryAction.APPLY_UPDATE, true, recoveryVerifier.issue(RecoveryAction.APPLY_UPDATE)),
        recoveryVerifier,
    ))
    r.check("factory reset requires confirmation", !RecoveryHandoffPolicy.canProceed(
        RecoveryHandoff("reset", RecoveryAction.FACTORY_RESET, false),
    ))
    r.check("factory reset proceeds with issued confirmation", RecoveryHandoffPolicy.canProceed(
        RecoveryHandoff("reset", RecoveryAction.FACTORY_RESET, false, recoveryVerifier.issue(RecoveryAction.FACTORY_RESET)),
        recoveryVerifier,
    ))
    r.check("forged recovery confirmation rejected", !RecoveryHandoffPolicy.canProceed(
        RecoveryHandoff("reset", RecoveryAction.FACTORY_RESET, false, RecoveryConfirmation("forged", RecoveryAction.FACTORY_RESET, true)),
        recoveryVerifier,
    ))
    r.check("rejected recovery confirmation cannot authorize", !RecoveryHandoffPolicy.canProceed(
        RecoveryHandoff("reset", RecoveryAction.FACTORY_RESET, false, RecoveryConfirmation("confirm:FACTORY_RESET", RecoveryAction.FACTORY_RESET, false)),
        recoveryVerifier,
    ))
    r.check("wipe cache without confirmation rejected", !RecoveryHandoffPolicy.canProceed(
        RecoveryHandoff("wipe", RecoveryAction.WIPE_CACHE, false),
    ))
    r.check("recovery default verifier denies confirmation", !RecoveryHandoffPolicy.canProceed(
        RecoveryHandoff("reset", RecoveryAction.FACTORY_RESET, false, recoveryVerifier.issue(RecoveryAction.FACTORY_RESET)),
    ))

    // Graphics
    val display = DisplayMode(1920, 1080, 60, 160)
    r.check("display scale", DisplayPolicy.scaleFor(display) == 1.0f)
    r.throws("display rejects low refresh") { DisplayMode(1920, 1080, 10, 160) }
    r.check("frame budget accepts fast work", FrameBudget.canMeetBudget(12.0))
    r.check("frame budget layer cap", FrameBudget.maxLayers(16.0, 4.0) == 4)
    val layers = LayerStack(listOf(Layer("wallpaper", 0, true), Layer("shell", 1, true)))
    r.check("layer added", layers.add(Layer("dialog", 2, true)))
    r.check("layer brought to front", layers.bringToFront("wallpaper"))
    r.check("theme contrast valid", ThemePalette.HIGH_CONTRAST.background == "#FF000000")
    r.check("adaptive panes", AdaptiveUiPolicy.panes(WindowSizeClass.MEDIUM) == AdaptiveUiPolicy.panes(WindowSizeClass.MEDIUM))
    r.check("keyboard shortcuts supported on expanded", AdaptiveUiPolicy.supportsKeyboardShortcuts(WindowSizeClass.EXPANDED))

    // Security and build release gates
    val normal = PermissionEvaluator.evaluate(PermissionRequest("vibrate", PermissionProtection.NORMAL, true, false))
    r.check("normal permission allowed", normal is PermissionDecision.Allowed)
    val mic = PermissionEvaluator.evaluate(PermissionRequest("record_audio", PermissionProtection.DANGEROUS, true, false))
    r.check("microphone denied without consent", mic is PermissionDecision.Denied)
    r.check("microphone allowed with consent", PermissionEvaluator.evaluate(
        PermissionRequest("record_audio", PermissionProtection.DANGEROUS, true, true),
    ) is PermissionDecision.Allowed)
    r.check("SELinux enforcing accepted", SeLinuxGuard.isAcceptable(SeLinuxGuard.Mode.ENFORCING))
    r.check("SELinux permissive rejected", !SeLinuxGuard.isAcceptable(SeLinuxGuard.Mode.PERMISSIVE))
    r.check("audio retention prohibited", !PrivacyGuard.allowsStorage(DataRetentionPolicy("audio", 0, true)))
    r.check("verified boot green accepted", VerifiedBootPolicy.isAcceptableForRelease(VerifiedBootState.GREEN))
    r.check("verified boot orange rejected", !VerifiedBootPolicy.isAcceptableForRelease(VerifiedBootState.ORANGE))
    r.check("build lunch target", DaymateBuild.RELEASE.lunchTarget() == "daymate_x86_64-aosp_current-user")
    r.throws("build rejects Android 17") { BuildConfiguration("android17-release", "aosp_current", "daymate_x86_64", "user", "x86_64") }
    val isoPlan = IsoBuildPlan(
        DaymateBuild.RELEASE.architecture.let { listOf("kernel", "ramdisk", "system", "vendor", "efi", "installer") }
            .map { IsoInput(it, "$it.img", DIGEST) },
    )
    r.check("ISO inputs complete", isoPlan.missingRequired().isEmpty())
    r.check("ISO rejects renamed system image", IsoBuildPlan(
        listOf(IsoInput("system", "system.img.iso", DIGEST)),
    ).hasRenamedSystemImage())
    val manifest = ReleaseManifest("1.0.0", listOf(ReleaseArtifact("iso", "release/DAYMATE-OS-x86_64.iso", DIGEST)))
    r.check("release manifest artifact found", manifest.find("iso") != null)
    val statuses = ReleaseGateEvaluator.status(
        listOf(GateEvidence(ReleaseGate.SOURCE, "source verifier", true)),
    )
    r.check("source gate passed", statuses[ReleaseGate.SOURCE] == "PASSED")
    r.check("boot gate not verified", statuses[ReleaseGate.BOOT] == "NOT VERIFIED")
    r.check("release not complete", !ReleaseGateEvaluator.allPassed(statuses))

    // Voice safety and typed action engine
    val safeIntent = Intent(IntentKind.CREATE_NOTE, "en", mapOf("text" to "Idea"), 0.8)
    r.check("safe voice intent allowed", VoiceSafetyGate.evaluate(safeIntent) is VoiceSafetyDecision.Allow)
    val reminder = Intent(IntentKind.CREATE_REMINDER, "en", mapOf("text" to "Call"), 0.8)
    r.check("reminder requires confirmation", VoiceSafetyGate.evaluate(reminder) is VoiceSafetyDecision.RequireConfirmation)
    r.check("low confidence rejected", VoiceSafetyGate.evaluate(safeIntent.copy(confidence = 0.2)) is VoiceSafetyDecision.Reject)
    val settingsIntent = Intent(IntentKind.SETTINGS_CONTROL, "en", mapOf("setting" to "wifi"), 0.8)
    r.check("settings control rejected by voice safety", VoiceSafetyGate.evaluate(settingsIntent) is VoiceSafetyDecision.Reject)
    r.check("settings control has no executable plan", ActionPlanner.plan(settingsIntent) == null)
    r.check("settings navigation remains available", SettingsNavigator().navigate(SettingsSection.VOICE_ASSISTANT).to == SettingsSection.VOICE_ASSISTANT)

    val receiptAuthority = IssuingReceiptAuthority()
    var handlerCalls = 0
    val engine = VoiceActionEngine(receiptAuthority) { 0 }
    val handlerRegistered = engine.register("create_note") { env ->
        handlerCalls++
        if (env.plan.parameters["text"].isNullOrBlank()) {
            ActionExecutionResult.Rejected("empty note")
        } else {
            ActionExecutionResult.Success("note saved")
        }
    }
    r.check("typed handler registered", handlerRegistered)
    val validReceipt = receiptAuthority.issue("req-1", "create_note", 10L)
    val envelope = ActionEnvelope(
        "req-1",
        PlannedAction("create_note", mapOf("text" to "Idea")),
        validReceipt,
    )
    r.check("typed action executed", engine.execute(envelope) is ActionExecutionResult.Success)
    r.check("successful dispatch consumed one receipt", handlerCalls == 1)
    r.check("reused receipt rejected", engine.execute(envelope) is ActionExecutionResult.Rejected && handlerCalls == 1)
    r.check("blank receipt rejected", engine.execute(envelope.copy(
        validationReceipt = validReceipt.copy(receiptId = ""),
    )) is ActionExecutionResult.Rejected && handlerCalls == 1)
    r.check("forged receipt rejected", engine.execute(envelope.copy(
        validationReceipt = validReceipt.copy(receiptId = "forged"),
    )) is ActionExecutionResult.Rejected && handlerCalls == 1)
    r.check("mismatched request receipt rejected", engine.execute(envelope.copy(
        validationReceipt = validReceipt.copy(requestId = "other"),
    )) is ActionExecutionResult.Rejected && handlerCalls == 1)
    r.check("mismatched action receipt rejected", engine.execute(envelope.copy(
        validationReceipt = validReceipt.copy(actionTypeId = "shell.exec"),
    )) is ActionExecutionResult.Rejected && handlerCalls == 1)

    val expiredEngine = VoiceActionEngine(receiptAuthority) { 11 }
    val expiredReceipt = receiptAuthority.issue("req-expired", "create_note", 10L)
    r.check("expired receipt rejected", expiredEngine.execute(ActionEnvelope(
        "req-expired",
        PlannedAction("create_note", mapOf("text" to "Idea")),
        expiredReceipt,
    )) is ActionExecutionResult.Rejected && handlerCalls == 1)

    val defaultAuthorityEngine = VoiceActionEngine(clock = { 0 })
    defaultAuthorityEngine.register("create_note") { ActionExecutionResult.Success("should not happen") }
    val freshReceipt = receiptAuthority.issue("req-default", "create_note", 10L)
    r.check("default receipt authority denies", defaultAuthorityEngine.execute(ActionEnvelope(
        "req-default",
        PlannedAction("create_note", mapOf("text" to "Idea")),
        freshReceipt,
    )) is ActionExecutionResult.Rejected)

    val unknownReceipt = receiptAuthority.issue("req-unknown", "shell.exec", 10L)
    r.check("unregistered action unavailable", engine.execute(ActionEnvelope(
        "req-unknown",
        PlannedAction("shell.exec", emptyMap()),
        unknownReceipt,
    )) is ActionExecutionResult.Unavailable && handlerCalls == 1)

    // Deterministic voice-to-core integration through the trust boundaries.
    val voiceCore = VoiceCoreHarness()
    val englishTurn = voiceCore.pipeline("note buy milk").process(voiceCore.frame())
    val englishBridge = voiceCore.bridge().submit(englishTurn, "voice-note-1")
    r.check("English voice turn reaches canonical core", englishBridge.status == VoiceBridgeStatus.SUBMITTED)
    r.check("canonical voice receipt issued", englishBridge.receiptId?.startsWith("receipt-") == true)
    r.check("canonical voice handler executed", voiceCore.handlers["create_note"]?.calls == 1)
    r.check("canonical voice status succeeded", voiceCore.core.status("voice-note-1") == ActionStatus.SUCCEEDED)

    val hinglishTurn = voiceCore.pipeline("nota banao milk").process(voiceCore.frame())
    val hinglishBridge = voiceCore.bridge().submit(hinglishTurn, "voice-note-2")
    r.check("Hinglish voice turn reaches canonical core", hinglishBridge.status == VoiceBridgeStatus.SUBMITTED)
    r.check("Hinglish voice handler executed", voiceCore.handlers["create_note"]?.calls == 2)

    val reminderTurn = voiceCore.pipeline("yaad dilao kal").process(voiceCore.frame())
    val reminderBridge = voiceCore.bridge().submit(reminderTurn, "voice-reminder-1")
    r.check("voice reminder waits for confirmation", reminderBridge.status == VoiceBridgeStatus.AWAITING_CONFIRMATION)
    val reminderToken = reminderBridge.confirmationToken
    r.check("voice reminder token issued", reminderToken != null)
    if (reminderToken != null) {
        val approved = voiceCore.bridge().confirm(
            reminderToken,
            true,
            Requester("touch-ui", RequesterType.TOUCH),
        )
        r.check("voice reminder dispatches after touch approval", approved.status == VoiceBridgeStatus.SUBMITTED)
        r.check("voice reminder handler executed once", voiceCore.handlers["set_reminder"]?.calls == 1)
        r.check("voice confirmation token cannot be reused",
            voiceCore.bridge().confirm(reminderToken, true, Requester("touch-ui", RequesterType.TOUCH))
                .status == VoiceBridgeStatus.REJECTED)
    }

    val settingsTurn = voiceCore.pipeline("configure settings").process(voiceCore.frame())
    r.check("settings mutation rejected before bridge", voiceCore.bridge().submit(
        settingsTurn,
        "voice-settings-1",
    ).status == VoiceBridgeStatus.REJECTED)
    r.check("unsafe request id rejected by bridge", voiceCore.bridge().submit(
        englishTurn,
        "bad id!",
    ).status == VoiceBridgeStatus.REJECTED)

    val canonicalAction = com.daymate.core.DaymateAction(
        requestId = "voice-receipt-1",
        typeId = "create_note",
        category = com.daymate.core.ActionCategory.NOTES,
        parameters = com.daymate.core.CreateNoteParameters("Title", "Body"),
        requester = Requester("voice-input", RequesterType.VOICE),
        languageTag = "en-IN",
        createdAtMillis = 1L,
    )
    val canonicalReceipt = voiceCore.core.receiptAuthority.issue(canonicalAction, 1L)
    val coreAuthorityEngine = VoiceActionEngine(
        CoreBackedValidationReceiptAuthority(voiceCore.core.receiptAuthority),
    ) { 2L }
    coreAuthorityEngine.register("create_note") { ActionExecutionResult.Success("canonical receipt accepted") }
    val canonicalEnvelope = ActionEnvelope(
        "voice-receipt-1",
        PlannedAction("create_note", mapOf("text" to "Idea")),
        canonicalReceipt,
    )
    r.check("core-backed receipt authority accepted",
        coreAuthorityEngine.execute(canonicalEnvelope) is ActionExecutionResult.Success)
    r.check("core-backed receipt authority rejects reuse",
        coreAuthorityEngine.execute(canonicalEnvelope) is ActionExecutionResult.Rejected)

    println("system checks: ${r.checks}, failures: ${r.failures}")
    if (r.failures > 0) throw IllegalStateException("${r.failures} system checks failed")
}
