package com.daymate.core.tests

import com.daymate.core.ActionCategory
import com.daymate.core.ActionDefinition
import com.daymate.core.ActionDispatcher
import com.daymate.core.ActionError
import com.daymate.core.ActionErrorCode
import com.daymate.core.ActionParameters
import com.daymate.core.ActionRegistry
import com.daymate.core.ActionResult
import com.daymate.core.ActionStatus
import com.daymate.core.AccessibilityParameters
import com.daymate.core.AccessibilitySetting
import com.daymate.core.CancelParameters
import com.daymate.core.Capability
import com.daymate.core.CapabilityProvider
import com.daymate.core.ConversationRole
import com.daymate.core.ContextManager
import com.daymate.core.CoreOutcome
import com.daymate.core.CorePolicy
import com.daymate.core.CreateNoteParameters
import com.daymate.core.DaymateAction
import com.daymate.core.DaymateActionTypes
import com.daymate.core.DaymateCore
import com.daymate.core.DefaultActionRegistry
import com.daymate.core.DuplicateActionRegistrationException
import com.daymate.core.DuplicateHandlerRegistrationException
import com.daymate.core.ExecutionContext
import com.daymate.core.MediaCommand
import com.daymate.core.MediaControlParameters
import com.daymate.core.OpenAppParameters
import com.daymate.core.ParameterKind
import com.daymate.core.Requester
import com.daymate.core.RequesterType
import com.daymate.core.SafetyController
import com.daymate.core.SetReminderParameters
import com.daymate.core.SystemSetting
import com.daymate.core.SystemSettingParameters
import com.daymate.core.UserConfirmation
import com.daymate.core.ValidationCode
import com.daymate.core.ValidationIssue
import com.daymate.core.ValidationReceipt
import com.daymate.core.ActionHandler
import com.daymate.core.ConfirmationState
import com.daymate.core.ActionRisk
import com.daymate.core.CoreConfigError
import com.daymate.core.CoreConfigResult
import com.daymate.core.CoreConfigurationStore
import com.daymate.core.InMemoryConfirmationAuthority
import com.daymate.core.InMemoryValidationReceiptAuthority
import com.daymate.core.SettingsDestination
import com.daymate.core.SettingsNavigationParameters
import com.daymate.core.TypedActionHandler

private val TOUCH = Requester("daymate-ui", RequesterType.TOUCH)
private val VOICE = Requester("voice-input", RequesterType.VOICE)

private class FixedCapabilities(private val granted: Set<Capability>) : CapabilityProvider {
    override fun grants(requester: Requester, capability: Capability): Boolean = capability in granted
}

private class SequenceTokens : com.daymate.core.ConfirmationTokenGenerator {
    private var value = 0L

    override fun next(requestId: String, sequence: Long): String {
        value++
        return "token-$value"
    }
}

private enum class HandlerMode {
    SUCCESS,
    FAIL,
    THROW,
}

private class TypedHandler(
    override val typeId: String,
    private val mode: HandlerMode,
    private val clock: () -> Long,
) : ActionHandler {
    var calls: Int = 0
        private set

    override fun handle(action: DaymateAction, context: ExecutionContext): ActionResult {
        calls++
        return when (mode) {
            HandlerMode.SUCCESS -> ActionResult(
                requestId = action.requestId,
                actionTypeId = action.typeId,
                status = ActionStatus.SUCCEEDED,
                completedAtMillis = clock(),
            )

            HandlerMode.FAIL -> ActionResult(
                requestId = action.requestId,
                actionTypeId = action.typeId,
                status = ActionStatus.FAILED,
                completedAtMillis = clock(),
                error = ActionError(ActionErrorCode.HANDLER_ERROR, "registered handler failed"),
            )

            HandlerMode.THROW -> throw IllegalStateException("secret-handler-detail")
        }
    }
}

private class Harness(
    granted: Set<Capability> = Capability.entries.toSet(),
    handlerMode: HandlerMode = HandlerMode.SUCCESS,
    tokenGenerator: com.daymate.core.ConfirmationTokenGenerator = SequenceTokens(),
    startTimeMillis: Long = 1_000L,
) {
    var now: Long = startTimeMillis
    val registry: ActionRegistry = DefaultActionRegistry.create()
    val handlers: List<TypedHandler> = registry.supportedTypeIds()
        .filter { it != DaymateActionTypes.SET_SYSTEM_SETTING }
        .map { TypedHandler(it, handlerMode) { now } }
    val core = DaymateCore(
        registry = registry,
        capabilities = FixedCapabilities(granted),
        tokenGenerator = tokenGenerator,
        clock = { now },
    )

    init {
        handlers.forEach { core.registerHandler(it) }
    }

    fun handler(typeId: String): TypedHandler = handlers.single { it.typeId == typeId }

    fun request(
        typeId: String,
        parameters: ActionParameters,
        category: ActionCategory,
        requestId: String,
        requester: Requester = TOUCH,
        languageTag: String = "en-IN",
    ): DaymateAction = DaymateAction(
        requestId = requestId,
        typeId = typeId,
        category = category,
        parameters = parameters,
        requester = requester,
        languageTag = languageTag,
        createdAtMillis = now,
    )

    fun note(
        title: String = "Shopping",
        body: String = "Milk",
        requestId: String = "req-note",
        requester: Requester = TOUCH,
        languageTag: String = "en-IN",
    ): DaymateAction = request(
        DaymateActionTypes.CREATE_NOTE,
        CreateNoteParameters(title, body),
        ActionCategory.NOTES,
        requestId,
        requester,
        languageTag,
    )

    fun accessibility(
        requestId: String = "req-access",
        requester: Requester = TOUCH,
    ): DaymateAction = request(
        DaymateActionTypes.ACCESSIBILITY_CHANGE,
        AccessibilityParameters(AccessibilitySetting.HIGH_CONTRAST, true),
        ActionCategory.ACCESSIBILITY,
        requestId,
        requester,
    )
}

private fun expectRejected(outcome: CoreOutcome, code: ActionErrorCode) {
    check(outcome is CoreOutcome.Rejected && outcome.error.code == code) {
        "expected rejection $code but got $outcome"
    }
}

private fun expectValidationIssue(outcome: CoreOutcome, code: ValidationCode) {
    check(outcome is CoreOutcome.Rejected) { "expected validation rejection but got $outcome" }
    check(outcome.issues.any { it.code == code }) {
        "expected validation issue $code but got ${outcome.issues}"
    }
}

object CoreTestRunner {
    @JvmStatic
    fun main(args: Array<String>) {
        val checks = listOf(
            "valid_action_registration_and_discovery" to {
                val h = Harness()
                val expected = setOf(
                    DaymateActionTypes.OPEN_APP,
                    DaymateActionTypes.CREATE_NOTE,
                    DaymateActionTypes.SET_REMINDER,
                    DaymateActionTypes.MEDIA_CONTROL,
                    DaymateActionTypes.ACCESSIBILITY_CHANGE,
                    DaymateActionTypes.SPEAK,
                    DaymateActionTypes.NAVIGATE_SETTINGS,
                    DaymateActionTypes.CANCEL,
                    DaymateActionTypes.SET_SYSTEM_SETTING,
                )
                check(h.registry.supportedTypeIds() == expected)
                check(h.registry.all().size == 9)
            },

            "duplicate_action_registration_rejected" to {
                val h = Harness()
                var thrown = false
                try {
                    h.registry.register(
                        ActionDefinition(
                            typeId = DaymateActionTypes.CREATE_NOTE,
                            category = ActionCategory.NOTES,
                            risk = ActionRisk.LOW,
                            parameterKind = ParameterKind.CREATE_NOTE,
                            requiredPermissions = emptySet(),
                            description = "duplicate",
                        ),
                    )
                } catch (_: DuplicateActionRegistrationException) {
                    thrown = true
                }
                check(thrown)
            },

            "registry_exposes_capability_metadata" to {
                val h = Harness()
                val definition = h.registry.requireDefinition(DaymateActionTypes.CREATE_NOTE)
                check(definition.requiredPermissions.single().capability == Capability.WRITE_NOTES)
                check(definition.parameterKind.matches(CreateNoteParameters("a", "b")))
                check(!definition.parameterKind.matches(OpenAppParameters("com.daymate.notes")))
            },

            "duplicate_handler_registration_rejected" to {
                val h = Harness()
                var thrown = false
                try {
                    h.core.registerHandler(
                        TypedHandler(DaymateActionTypes.CREATE_NOTE, HandlerMode.SUCCESS) { h.now },
                    )
                } catch (_: DuplicateHandlerRegistrationException) {
                    thrown = true
                }
                check(thrown)
            },

            "unknown_action_rejected" to {
                val h = Harness()
                val outcome = h.core.submit(h.note().copy(typeId = "ghost_action"))
                expectValidationIssue(outcome, ValidationCode.UNSUPPORTED_ACTION)
                check(h.handler(DaymateActionTypes.CREATE_NOTE).calls == 0)
            },

            "valid_note_dispatches" to {
                val h = Harness()
                val outcome = h.core.submit(h.note())
                check(outcome is CoreOutcome.Dispatched)
                check(outcome.result.status == ActionStatus.SUCCEEDED)
                check(h.handler(DaymateActionTypes.CREATE_NOTE).calls == 1)
                check(h.core.status("req-note") == ActionStatus.SUCCEEDED)
            },

            "invalid_parameter_type_rejected" to {
                val h = Harness()
                val action = h.note().copy(parameters = OpenAppParameters("com.daymate.notes"))
                expectValidationIssue(h.core.submit(action), ValidationCode.PARAMETER_TYPE_MISMATCH)
            },

            "missing_required_parameter_rejected" to {
                val h = Harness()
                expectValidationIssue(
                    h.core.submit(h.note(title = " ")),
                    ValidationCode.MISSING_PARAMETER,
                )
                check(h.handler(DaymateActionTypes.CREATE_NOTE).calls == 0)
            },

            "invalid_reminder_bounds_rejected" to {
                val h = Harness()
                val invalid = h.request(
                    DaymateActionTypes.SET_REMINDER,
                    SetReminderParameters("Call", 0),
                    ActionCategory.TASKS,
                    "req-reminder-invalid",
                )
                expectValidationIssue(h.core.submit(invalid), ValidationCode.INVALID_PARAMETER_VALUE)
                val valid = h.request(
                    DaymateActionTypes.SET_REMINDER,
                    SetReminderParameters("Call", 15),
                    ActionCategory.TASKS,
                    "req-reminder-valid",
                )
                check(h.core.submit(valid) is CoreOutcome.Dispatched)
            },

            "disallowed_package_rejected" to {
                val h = Harness()
                val action = h.request(
                    DaymateActionTypes.OPEN_APP,
                    OpenAppParameters("com.example.unsafe"),
                    ActionCategory.NAVIGATION,
                    "req-package",
                )
                expectValidationIssue(h.core.submit(action), ValidationCode.INVALID_PARAMETER_VALUE)
            },

            "missing_permission_rejected" to {
                val h = Harness(granted = emptySet())
                expectValidationIssue(h.core.submit(h.note()), ValidationCode.MISSING_PERMISSION)
                check(h.core.status("req-note") == ActionStatus.REJECTED)
            },

            "unsupported_language_rejected" to {
                val h = Harness()
                expectValidationIssue(
                    h.core.submit(h.note(languageTag = "mr-IN")),
                    ValidationCode.UNSUPPORTED_LANGUAGE,
                )
            },

            "invalid_state_rejected" to {
                val h = Harness()
                expectValidationIssue(
                    h.core.submit(h.note().copy(category = ActionCategory.SYSTEM)),
                    ValidationCode.INVALID_STATE,
                )
            },

            "confirmation_required_action_waits" to {
                val h = Harness()
                val outcome = h.core.submit(h.accessibility())
                check(outcome is CoreOutcome.AwaitingConfirmation)
                check(outcome.confirmation.actionType == DaymateActionTypes.ACCESSIBILITY_CHANGE)
                check(h.handler(DaymateActionTypes.ACCESSIBILITY_CHANGE).calls == 0)
                check(h.core.status("req-access") == ActionStatus.AWAITING_CONFIRMATION)
                check(h.core.contextManager.confirmationState() == ConfirmationState.PENDING)
            },

            "confirmation_approves_and_dispatches" to {
                val h = Harness()
                val submitted = h.core.submit(h.accessibility())
                check(submitted is CoreOutcome.AwaitingConfirmation)
                val approved = h.core.confirm(submitted.confirmation.token, true, TOUCH)
                check(approved is CoreOutcome.Dispatched)
                check(approved.result.status == ActionStatus.SUCCEEDED)
                check(h.handler(DaymateActionTypes.ACCESSIBILITY_CHANGE).calls == 1)
                check(h.core.contextManager.confirmationState() == ConfirmationState.APPROVED)
            },

            "confirmation_rejection_cancels" to {
                val h = Harness()
                val submitted = h.core.submit(h.accessibility())
                check(submitted is CoreOutcome.AwaitingConfirmation)
                val rejected = h.core.confirm(submitted.confirmation.token, false, TOUCH)
                check(rejected is CoreOutcome.Cancelled)
                check(h.handler(DaymateActionTypes.ACCESSIBILITY_CHANGE).calls == 0)
                check(h.core.status("req-access") == ActionStatus.CANCELLED)
                check(h.core.contextManager.confirmationState() == ConfirmationState.CANCELLED)
            },

            "cancel_pending_action" to {
                val h = Harness()
                val submitted = h.core.submit(h.accessibility())
                check(submitted is CoreOutcome.AwaitingConfirmation)
                val cancelled = h.core.cancel(submitted.confirmation.token, TOUCH)
                check(cancelled is CoreOutcome.Cancelled)
                check(h.core.status("req-access") == ActionStatus.CANCELLED)
                check(h.core.contextManager.pendingConfirmation() == null)
            },

            "expired_confirmation_rejected" to {
                val h = Harness(startTimeMillis = 1_000L)
                val submitted = h.core.submit(h.accessibility())
                check(submitted is CoreOutcome.AwaitingConfirmation)
                h.now += 30_001L
                expectRejected(
                    h.core.confirm(submitted.confirmation.token, true, TOUCH),
                    ActionErrorCode.EXPIRED_CONFIRMATION,
                )
                check(h.core.status("req-access") == ActionStatus.EXPIRED)
                check(h.handler(DaymateActionTypes.ACCESSIBILITY_CHANGE).calls == 0)
            },

            "unknown_confirmation_token_rejected" to {
                val h = Harness()
                expectRejected(
                    h.core.confirm("token-999", true, TOUCH),
                    ActionErrorCode.INVALID_CONFIRMATION,
                )
            },

            "voice_cannot_confirm" to {
                val h = Harness()
                val submitted = h.core.submit(h.accessibility())
                check(submitted is CoreOutcome.AwaitingConfirmation)
                expectRejected(
                    h.core.confirm(submitted.confirmation.token, true, VOICE),
                    ActionErrorCode.INVALID_CONFIRMER,
                )
                check(h.core.contextManager.confirmationState() == ConfirmationState.PENDING)
                check(h.core.status("req-access") == ActionStatus.AWAITING_CONFIRMATION)
            },

            "cancel_action_rejects_malformed_token" to {
                val h = Harness()
                val cancel = h.request(
                    DaymateActionTypes.CANCEL,
                    CancelParameters("!bad"),
                    ActionCategory.SAFETY,
                    "req-cancel-bad",
                )
                expectValidationIssue(h.core.submit(cancel), ValidationCode.INVALID_PARAMETER_VALUE)
            },

            "dangerous_action_rejected" to {
                val h = Harness()
                val action = h.request(
                    DaymateActionTypes.SET_SYSTEM_SETTING,
                    SystemSettingParameters(SystemSetting.AIRPLANE_MODE, true),
                    ActionCategory.SYSTEM,
                    "req-system",
                )
                expectRejected(h.core.submit(action), ActionErrorCode.DANGEROUS_ACTION_REJECTED)
                check(h.core.status("req-system") == ActionStatus.REJECTED)
            },

            "safety_classifies_risk" to {
                val h = Harness()
                val safety = SafetyController(
                    policy = CorePolicy.DEFAULT,
                    confirmationAuthority = com.daymate.core.InMemoryConfirmationAuthority(SequenceTokens()),
                    clock = { h.now },
                )
                check(safety.classify(h.registry.requireDefinition(DaymateActionTypes.CREATE_NOTE)) == ActionRisk.LOW)
                check(safety.classify(h.registry.requireDefinition(DaymateActionTypes.ACCESSIBILITY_CHANGE)) == ActionRisk.HIGH)
                check(safety.classify(h.registry.requireDefinition(DaymateActionTypes.SET_SYSTEM_SETTING)) == ActionRisk.DANGEROUS)
            },

            "handler_failure_propagates_safely" to {
                val h = Harness(handlerMode = HandlerMode.FAIL)
                val outcome = h.core.submit(h.note())
                check(outcome is CoreOutcome.Dispatched)
                check(outcome.result.status == ActionStatus.FAILED)
                check(outcome.result.error?.code == ActionErrorCode.HANDLER_ERROR)
                check(h.core.status("req-note") == ActionStatus.FAILED)
            },

            "handler_exception_is_contained" to {
                val h = Harness(handlerMode = HandlerMode.THROW)
                val outcome = h.core.submit(h.note(title = "secret-title", body = "secret-body"))
                check(outcome is CoreOutcome.Dispatched)
                check(outcome.result.status == ActionStatus.FAILED)
                check(outcome.result.error?.code == ActionErrorCode.HANDLER_ERROR)
                val dump = outcome.result.toString()
                check(!dump.contains("secret-title"))
                check(!dump.contains("secret-body"))
                check(!dump.contains("secret-handler-detail"))
            },

            "dispatcher_tracks_status_snapshot" to {
                val h = Harness()
                h.core.submit(h.note())
                val snapshot = h.core.statusSnapshot()
                check(snapshot["req-note"] == ActionStatus.SUCCEEDED)
            },

            "duplicate_dispatch_rejected" to {
                val h = Harness()
                val first = h.core.submit(h.note())
                check(first is CoreOutcome.Dispatched)
                val second = h.core.submit(h.note(title = "Second", body = "Body"))
                check(second is CoreOutcome.Dispatched)
                check(second.result.error?.code == ActionErrorCode.DUPLICATE_DISPATCH)
                check(h.handler(DaymateActionTypes.CREATE_NOTE).calls == 1)
                check(h.core.status("req-note") == ActionStatus.SUCCEEDED)
            },

            "dispatcher_rejects_receipt_mismatch" to {
                val h = Harness()
                val dispatcher = ActionDispatcher(clock = { h.now })
                val receipt = ValidationReceipt("req-a", DaymateActionTypes.CREATE_NOTE, h.now)
                val result = dispatcher.dispatch(h.note(), ExecutionContext("s", "req-a", "en", TOUCH, h.now), receipt.copy(requestId = "req-b"), h.registry)
                check(result.error?.code == ActionErrorCode.VALIDATION_MISMATCH)
            },

            "context_manager_tracks_session_language_and_conversation" to {
                val h = Harness()
                val context = ContextManager(clock = { h.now })
                val session = context.startSession("session-1", "hi-IN")
                check(session.sessionId == "session-1")
                context.setLanguage("en")
                context.appendConversation(ConversationRole.USER, "namaste")
                context.appendConversation(ConversationRole.DAYMATE, "hello")
                check(context.currentLanguage() == "en")
                check(context.conversationSnapshot().size == 2)
                check(context.conversationSnapshot().first().role == ConversationRole.USER)
            },

            "context_manager_expires_pending_confirmation" to {
                val h = Harness()
                val context = ContextManager(clock = { h.now })
                context.startSession("session-2", "en")
                val action = h.accessibility()
                val confirmation = UserConfirmation(
                    token = "token-100",
                    actionRequestId = action.requestId,
                    actionType = action.typeId,
                    prompt = "Allow?",
                    createdAtMillis = 1_000L,
                    expiresAtMillis = 2_000L,
                )
                context.setPending(action, confirmation)
                check(context.confirmationState() == ConfirmationState.PENDING)
                check(!context.expirePending(1_500L))
                check(context.expirePending(2_001L))
                check(context.confirmationState() == ConfirmationState.EXPIRED)
                check(context.pendingAction() == null)
            },

            "core_expire_pending_marks_status_expired" to {
                val h = Harness()
                val submitted = h.core.submit(h.accessibility())
                check(submitted is CoreOutcome.AwaitingConfirmation)
                h.now += 30_001L
                val expired = h.core.expirePending()
                check(expired == listOf(submitted.confirmation.token))
                check(h.core.status("req-access") == ActionStatus.EXPIRED)
            },

            "receipt_authority_rejects_forged_and_reused_receipts" to {
                val h = Harness()
                val authority = InMemoryValidationReceiptAuthority()
                val dispatcher = ActionDispatcher(clock = { h.now }, receiptAuthority = authority)
                dispatcher.registerHandler(h.handler(DaymateActionTypes.CREATE_NOTE))
                val forgedAction = h.note(requestId = "req-forged")
                val forgedIssued = authority.issue(forgedAction, h.now)
                val forged = forgedIssued.copy(receiptId = "forged", issuerId = "attacker")
                val forgedContext = ExecutionContext("s", "req-forged", "en-IN", TOUCH, h.now)
                check(dispatcher.dispatch(forgedAction, forgedContext, forged, h.registry).error?.code == ActionErrorCode.INVALID_RECEIPT)
                val action = h.note()
                val issued = authority.issue(action, h.now)
                val context = ExecutionContext("s", "req-note", "en-IN", TOUCH, h.now)
                val success = dispatcher.dispatch(action, context, issued, h.registry)
                check(success.status == ActionStatus.SUCCEEDED)
                check(success.receipt == issued)
                check(!authority.consume(issued, action, h.now))
            },

            "receipt_expiry_is_enforced" to {
                val h = Harness()
                val authority = InMemoryValidationReceiptAuthority(defaultMaxAgeMillis = 10L)
                val action = h.note(requestId = "req-expire-receipt")
                val receipt = authority.issue(action, h.now)
                check(authority.consume(receipt, action, h.now + 11L) == false)
                check(authority.find(receipt.receiptId)?.consumed == true)
            },

            "confirmation_authority_rejects_forged_token_and_reuse" to {
                val h = Harness()
                val submitted = h.core.submit(h.accessibility())
                check(submitted is CoreOutcome.AwaitingConfirmation)
                expectRejected(
                    h.core.confirm(submitted.confirmation.token + "-forged", true, TOUCH),
                    ActionErrorCode.INVALID_CONFIRMATION,
                )
                check(h.handler(DaymateActionTypes.ACCESSIBILITY_CHANGE).calls == 0)
                check(h.core.confirm(submitted.confirmation.token, true, TOUCH) is CoreOutcome.Dispatched)
                expectRejected(
                    h.core.confirm(submitted.confirmation.token, true, TOUCH),
                    ActionErrorCode.INVALID_CONFIRMATION,
                )
                check(h.handler(DaymateActionTypes.ACCESSIBILITY_CHANGE).calls == 1)
            },

            "settings_navigation_is_low_risk_and_dispatches" to {
                val h = Harness()
                val action = h.request(
                    DaymateActionTypes.NAVIGATE_SETTINGS,
                    SettingsNavigationParameters(SettingsDestination.VOICE_ASSISTANT),
                    ActionCategory.NAVIGATION,
                    "req-settings-nav",
                )
                check(h.registry.requireDefinition(action.typeId).risk == ActionRisk.LOW)
                val outcome = h.core.submit(action)
                check(outcome is CoreOutcome.Dispatched)
                check(outcome.result.status == ActionStatus.SUCCEEDED)
            },

            "typed_handler_rejects_parameter_mismatch" to {
                val h = Harness()
                var calls = 0
                val handler = TypedActionHandler<CreateNoteParameters>(
                    typeId = DaymateActionTypes.CREATE_NOTE,
                    parameterKind = ParameterKind.CREATE_NOTE,
                    clock = { h.now },
                ) { _, _ ->
                    calls++
                    ActionResult("req", DaymateActionTypes.CREATE_NOTE, ActionStatus.SUCCEEDED)
                }
                val result = handler.handle(
                    h.note().copy(parameters = OpenAppParameters("com.daymate.notes")),
                    ExecutionContext("s", "req-note", "en-IN", TOUCH, h.now),
                )
                check(result.error?.code == ActionErrorCode.VALIDATION_MISMATCH)
                check(calls == 0)
            },

            "strict_configuration_parses_versioned_safe_defaults" to {
                val parsed = com.daymate.core.CoreConfigParser.parse("""{"schemaVersion":1}""")
                require(parsed is CoreConfigResult.Success) { "expected valid configuration" }
                check(parsed.configuration.policy == CorePolicy.DEFAULT)
                check(parsed.configuration.receiptMaxAgeMillis > 0L)
            },

            "strict_configuration_rejects_unknown_key_and_bad_version" to {
                val unknown = com.daymate.core.CoreConfigParser.parse(
                    """{"schemaVersion":1,"shellCommand":"rm -rf /"}""",
                )
                check(unknown is CoreConfigResult.Failure && unknown.code == CoreConfigError.UNKNOWN_KEY)
                val version = com.daymate.core.CoreConfigParser.parse("""{"schemaVersion":99}""")
                check(version is CoreConfigResult.Failure && version.code == CoreConfigError.UNSUPPORTED_VERSION)
                val duplicate = com.daymate.core.CoreConfigParser.parse(
                    """{"schemaVersion":1,"allowedPackages":["com.daymate.notes","com.daymate.notes"]}""",
                )
                check(duplicate is CoreConfigResult.Failure && duplicate.code == CoreConfigError.DUPLICATE_VALUE)
            },

            "configuration_store_keeps_last_good_snapshot" to {
                val store = CoreConfigurationStore()
                val good = com.daymate.core.CoreConfigParser.parse("""{"schemaVersion":1,"maxTextLength":128}""")
                require(good is CoreConfigResult.Success) { "expected valid configuration" }
                check(store.replace(good.configuration) is CoreConfigResult.Success)
                check(store.snapshot().policy.maxTextLength == 128)
                val bad = store.replace("""{"schemaVersion":99}""")
                check(bad is CoreConfigResult.Failure && bad.code == CoreConfigError.UNSUPPORTED_VERSION)
                check(store.snapshot().policy.maxTextLength == 128)
                check(store.successfulSnapshots().size == 2)
            },
        )

        var failures = 0
        for ((name, checkBody) in checks) {
            try {
                checkBody()
                println("PASS $name")
            } catch (error: Throwable) {
                failures++
                println("FAIL $name - ${error.message ?: error::class.simpleName}")
            }
        }

        println("${checks.size} checks, $failures failures")
        if (failures > 0) {
            throw IllegalStateException("$failures DAYMATE core check(s) failed")
        }
    }
}
