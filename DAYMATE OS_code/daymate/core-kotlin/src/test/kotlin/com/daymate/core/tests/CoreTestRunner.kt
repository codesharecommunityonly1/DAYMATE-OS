package com.daymate.reference.core.tests

import com.daymate.reference.core.AccessibilityAction
import com.daymate.reference.core.AccessibilitySetting
import com.daymate.reference.core.Action
import com.daymate.reference.core.ActionEngine
import com.daymate.reference.core.ActionRequest
import com.daymate.reference.core.CancelAction
import com.daymate.reference.core.Capability
import com.daymate.reference.core.CapabilityStatus
import com.daymate.reference.core.ConfirmationResponse
import com.daymate.reference.core.ConfirmationTokenGenerator
import com.daymate.reference.core.CreateNoteAction
import com.daymate.reference.core.DaymatePolicy
import com.daymate.reference.core.DaymatePolicyConfig
import com.daymate.reference.core.DispatchContext
import com.daymate.reference.core.DispatchFailureCode
import com.daymate.reference.core.DispatchResult
import com.daymate.reference.core.EngineOutcome
import com.daymate.reference.core.EngineRejection
import com.daymate.reference.core.MediaCommand
import com.daymate.reference.core.MediaControlAction
import com.daymate.reference.core.OpenAppAction
import com.daymate.reference.core.PolicyConfigError
import com.daymate.reference.core.PolicyConfigResult
import com.daymate.reference.core.Requester
import com.daymate.reference.core.RequesterType
import com.daymate.reference.core.SafeActionDispatcher
import com.daymate.reference.core.SetReminderAction
import com.daymate.reference.core.SpeakAction

private val TOUCH = Requester("daymate-ui", RequesterType.TOUCH)
private val VOICE = Requester("voice-input", RequesterType.VOICE)

private class FixedCapabilities(private val granted: Set<Capability>) : CapabilityStatus {
    override fun grants(requester: Requester, capability: Capability): Boolean = capability in granted
}

private class SequenceTokens : ConfirmationTokenGenerator {
    private var value = 0L

    override fun next(request: ActionRequest, sequence: Long): String {
        value++
        return "token-$value"
    }
}

private class ConstantTokens : ConfirmationTokenGenerator {
    override fun next(request: ActionRequest, sequence: Long): String = "token-1"
}

private class RecordingDispatcher(private val fail: Boolean = false) : SafeActionDispatcher {
    val actions = mutableListOf<Action>()
    val contexts = mutableListOf<DispatchContext>()

    override fun dispatch(action: Action, context: DispatchContext): DispatchResult {
        actions += action
        contexts += context
        return if (fail) {
            DispatchResult.Failure(DispatchFailureCode.HANDLER_ERROR, "handler failed")
        } else {
            DispatchResult.Success(action.typeId)
        }
    }
}

private class Harness(
    granted: Set<Capability> = Capability.entries.toSet(),
    failDispatcher: Boolean = false,
    tokenGenerator: ConfirmationTokenGenerator = SequenceTokens(),
    startTimeMillis: Long = 1_000L,
) {
    var now: Long = startTimeMillis
    val dispatcher = RecordingDispatcher(failDispatcher)
    val engine = ActionEngine(
        capabilityStatus = FixedCapabilities(granted),
        dispatcher = dispatcher,
        tokenGenerator = tokenGenerator,
        clock = { now },
    )

    fun request(
        action: Action,
        key: String,
        requester: Requester = TOUCH,
        languageTag: String = "en-IN",
    ): ActionRequest = ActionRequest(
        action = action,
        requester = requester,
        languageTag = languageTag,
        idempotencyKey = key,
    )
}

private fun expectRejected(outcome: EngineOutcome, reason: EngineRejection) {
    check(outcome is EngineOutcome.Rejected && outcome.reason == reason) {
        "expected rejection $reason but got $outcome"
    }
}

object CoreTestRunner {
    @JvmStatic
    fun main(args: Array<String>) {
        val checks = listOf(
            "valid_note_dispatches" to {
                val h = Harness()
                val outcome = h.engine.submit(h.request(CreateNoteAction("Shopping", "Milk"), "key-1"))
                check(outcome is EngineOutcome.Dispatched)
                check(outcome.result is DispatchResult.Success)
                check(h.dispatcher.actions.single() is CreateNoteAction)
            },

            "missing_capability_rejected" to {
                val h = Harness(granted = emptySet())
                expectRejected(
                    h.engine.submit(h.request(CreateNoteAction("Title", "Body"), "key-2")),
                    EngineRejection.MISSING_CAPABILITY,
                )
                check(h.dispatcher.actions.isEmpty())
            },

            "empty_note_rejected" to {
                val h = Harness()
                expectRejected(
                    h.engine.submit(h.request(CreateNoteAction(" ", "Body"), "key-3")),
                    EngineRejection.INVALID_REQUEST,
                )
                check(h.dispatcher.actions.isEmpty())
            },

            "disallowed_requester_rejected" to {
                val h = Harness()
                val requester = Requester("external", RequesterType.TEST)
                expectRejected(
                    h.engine.submit(h.request(MediaControlAction(MediaCommand.PLAY), "key-4", requester)),
                    EngineRejection.INVALID_REQUEST,
                )
            },

            "unsupported_language_rejected" to {
                val h = Harness()
                expectRejected(
                    h.engine.submit(
                        h.request(MediaControlAction(MediaCommand.PLAY), "key-5", languageTag = "mr-IN"),
                    ),
                    EngineRejection.INVALID_REQUEST,
                )
            },

            "allowed_package_dispatches" to {
                val h = Harness()
                val outcome = h.engine.submit(
                    h.request(OpenAppAction("com.daymate.notes"), "key-6"),
                )
                check(outcome is EngineOutcome.Dispatched && outcome.result is DispatchResult.Success)
            },

            "disallowed_package_rejected" to {
                val h = Harness()
                expectRejected(
                    h.engine.submit(h.request(OpenAppAction("com.example.unsafe"), "key-7")),
                    EngineRejection.INVALID_REQUEST,
                )
                check(h.dispatcher.actions.isEmpty())
            },

            "accessibility_requires_confirmation" to {
                val h = Harness()
                val outcome = h.engine.submit(
                    h.request(AccessibilityAction(AccessibilitySetting.HIGH_CONTRAST, true), "key-8"),
                )
                check(outcome is EngineOutcome.AwaitingConfirmation)
                check(outcome.challenge.actionType == "accessibility_change")
                check(h.dispatcher.actions.isEmpty())
                check(h.engine.pendingCount() == 1)
            },

            "confirmation_approves_and_dispatches" to {
                val h = Harness()
                val submitted = h.engine.submit(
                    h.request(AccessibilityAction(AccessibilitySetting.LARGE_TEXT, true), "key-9"),
                )
                check(submitted is EngineOutcome.AwaitingConfirmation)
                val confirmed = h.engine.confirm(
                    ConfirmationResponse(submitted.challenge.token, true, TOUCH),
                )
                check(confirmed is EngineOutcome.Dispatched)
                check(confirmed.result is DispatchResult.Success)
                check(h.dispatcher.actions.single() is AccessibilityAction)
                check(h.engine.pendingCount() == 0)
            },

            "confirmation_rejection_cancels" to {
                val h = Harness()
                val submitted = h.engine.submit(
                    h.request(AccessibilityAction(AccessibilitySetting.SCREEN_READER, true), "key-10"),
                )
                check(submitted is EngineOutcome.AwaitingConfirmation)
                val cancelled = h.engine.confirm(
                    ConfirmationResponse(submitted.challenge.token, false, TOUCH),
                )
                check(cancelled is EngineOutcome.Cancelled)
                check(h.dispatcher.actions.isEmpty())
            },

            "cancel_pending_action" to {
                val h = Harness()
                val submitted = h.engine.submit(
                    h.request(AccessibilityAction(AccessibilitySetting.HIGH_CONTRAST, true), "key-11"),
                )
                check(submitted is EngineOutcome.AwaitingConfirmation)
                val cancelled = h.engine.cancel(submitted.challenge.token, TOUCH)
                check(cancelled is EngineOutcome.Cancelled)
                check(h.engine.pendingCount() == 0)
                check(h.dispatcher.actions.isEmpty())
            },

            "expired_confirmation_rejected" to {
                val h = Harness(startTimeMillis = 1_000L)
                val submitted = h.engine.submit(
                    h.request(AccessibilityAction(AccessibilitySetting.HIGH_CONTRAST, true), "key-12"),
                )
                check(submitted is EngineOutcome.AwaitingConfirmation)
                h.now += 30_001L
                expectRejected(
                    h.engine.confirm(ConfirmationResponse(submitted.challenge.token, true, TOUCH)),
                    EngineRejection.EXPIRED_CONFIRMATION,
                )
                check(h.dispatcher.actions.isEmpty())
            },

            "unknown_confirmation_token_rejected" to {
                val h = Harness()
                expectRejected(
                    h.engine.confirm(ConfirmationResponse("token-999", true, TOUCH)),
                    EngineRejection.INVALID_CONFIRMATION,
                )
            },

            "voice_cannot_confirm" to {
                val h = Harness()
                val submitted = h.engine.submit(
                    h.request(AccessibilityAction(AccessibilitySetting.HIGH_CONTRAST, true), "key-13"),
                )
                check(submitted is EngineOutcome.AwaitingConfirmation)
                expectRejected(
                    h.engine.confirm(ConfirmationResponse(submitted.challenge.token, true, VOICE)),
                    EngineRejection.INVALID_CONFIRMER,
                )
                check(h.engine.pendingCount() == 1)
            },

            "reminder_bounds_rejected" to {
                val h = Harness()
                expectRejected(
                    h.engine.submit(h.request(SetReminderAction("Call", 0), "key-14")),
                    EngineRejection.INVALID_REQUEST,
                )
                expectRejected(
                    h.engine.submit(h.request(SetReminderAction("Call", 1441), "key-15")),
                    EngineRejection.INVALID_REQUEST,
                )
                val accepted = h.engine.submit(h.request(SetReminderAction("Call", 15), "key-16"))
                check(accepted is EngineOutcome.Dispatched && accepted.result is DispatchResult.Success)
            },

            "speech_length_rejected" to {
                val h = Harness()
                val longText = "a".repeat(1001)
                expectRejected(
                    h.engine.submit(h.request(SpeakAction(longText), "key-17")),
                    EngineRejection.INVALID_REQUEST,
                )
                check(h.dispatcher.actions.isEmpty())
            },

            "audit_never_records_payloads_or_tokens" to {
                val h = Harness()
                h.engine.submit(h.request(CreateNoteAction("secret-title", "secret-body"), "key-18"))
                val submitted = h.engine.submit(
                    h.request(AccessibilityAction(AccessibilitySetting.HIGH_CONTRAST, true), "key-19"),
                )
                check(submitted is EngineOutcome.AwaitingConfirmation)
                val auditDump = h.engine.auditSnapshot().toString()
                check(!auditDump.contains("secret-title"))
                check(!auditDump.contains("secret-body"))
                check(!auditDump.contains(submitted.challenge.token))
            },

            "dispatch_failure_recorded" to {
                val h = Harness(failDispatcher = true)
                val outcome = h.engine.submit(h.request(CreateNoteAction("Title", "Body"), "key-20"))
                check(outcome is EngineOutcome.Dispatched)
                check(outcome.result is DispatchResult.Failure)
                check(h.engine.auditSnapshot().last().actionType == "create_note")
            },

            "duplicate_request_rejected" to {
                val h = Harness()
                val first = h.engine.submit(h.request(CreateNoteAction("A", "B"), "key-21"))
                check(first is EngineOutcome.Dispatched)
                expectRejected(
                    h.engine.submit(h.request(CreateNoteAction("C", "D"), "key-21")),
                    EngineRejection.DUPLICATE_REQUEST,
                )
                check(h.dispatcher.actions.size == 1)
            },

            "media_command_dispatches" to {
                val h = Harness()
                val outcome = h.engine.submit(h.request(MediaControlAction(MediaCommand.PAUSE), "key-22"))
                check(outcome is EngineOutcome.Dispatched && outcome.result is DispatchResult.Success)
            },

            "cancel_action_with_malformed_token_rejected" to {
                val h = Harness()
                expectRejected(
                    h.engine.submit(h.request(CancelAction("!bad"), "key-23")),
                    EngineRejection.INVALID_REQUEST,
                )
                check(h.dispatcher.actions.isEmpty())
            },

            "duplicate_confirmation_token_rejected" to {
                val h = Harness(tokenGenerator = ConstantTokens())
                val first = h.engine.submit(
                    h.request(AccessibilityAction(AccessibilitySetting.HIGH_CONTRAST, true), "key-24"),
                )
                check(first is EngineOutcome.AwaitingConfirmation)
                expectRejected(
                    h.engine.submit(
                        h.request(AccessibilityAction(AccessibilitySetting.LARGE_TEXT, true), "key-25"),
                    ),
                    EngineRejection.DUPLICATE_TOKEN,
                )
            },

            "json_config_minimal_uses_defaults" to {
                val result = DaymatePolicyConfig.parse("{}")
                check(result is PolicyConfigResult.Success)
                check(result.policy == DaymatePolicy.DEFAULT)
            },

            "json_config_full_valid" to {
                val json = """
                    {
                      "allowedPackages": ["com.daymate.notes"],
                      "allowedRequesterTypes": ["voice", "touch"],
                      "allowedLanguageTags": ["en", "hi"],
                      "maxTextLength": 64,
                      "minReminderMinutes": 2,
                      "maxReminderMinutes": 120,
                      "confirmationTimeoutMillis": 5000,
                      "confirmationRequiredCategories": ["accessibility"],
                      "confirmationRequesterTypes": ["touch"]
                    }
                """.trimIndent()
                val result = DaymatePolicyConfig.parse(json)
                check(result is PolicyConfigResult.Success)
                check(result.policy.allowedPackages == setOf("com.daymate.notes"))
                check(result.policy.maxTextLength == 64)
                check(result.policy.maxReminderMinutes == 120)
                check(result.policy.confirmationTimeoutMillis == 5000L)
                check(result.policy.confirmationRequiredCategories.single().id == "accessibility")
                check(result.policy.confirmationRequesterTypes == setOf(RequesterType.TOUCH))
            },

            "json_config_unknown_key_rejected" to {
                val result = DaymatePolicyConfig.parse("""{"unexpected": 1}""")
                check(result is PolicyConfigResult.Failure)
                check(result.code == PolicyConfigError.UNKNOWN_KEY)
            },

            "json_config_duplicate_key_rejected" to {
                val result = DaymatePolicyConfig.parse(
                    """{"maxTextLength": 10, "maxTextLength": 20}""",
                )
                check(result is PolicyConfigResult.Failure)
                check(result.code == PolicyConfigError.MALFORMED_JSON)
            },

            "json_config_malformed_rejected" to {
                val result = DaymatePolicyConfig.parse(
                    """{"allowedPackages": ["com.daymate.notes",]}""",
                )
                check(result is PolicyConfigResult.Failure)
                check(result.code == PolicyConfigError.MALFORMED_JSON)
            },

            "json_config_wrong_type_rejected" to {
                val result = DaymatePolicyConfig.parse("""{"maxTextLength": "64"}""")
                check(result is PolicyConfigResult.Failure)
                check(result.code == PolicyConfigError.WRONG_TYPE)
            },

            "json_config_unknown_enum_value_rejected" to {
                val result = DaymatePolicyConfig.parse(
                    """{"allowedRequesterTypes": ["ghost"]}""",
                )
                check(result is PolicyConfigResult.Failure)
                check(result.code == PolicyConfigError.UNKNOWN_ENUM_VALUE)
            },

            "json_config_invalid_policy_rejected" to {
                val result = DaymatePolicyConfig.parse(
                    """{"minReminderMinutes": 10, "maxReminderMinutes": 5}""",
                )
                check(result is PolicyConfigResult.Failure)
                check(result.code == PolicyConfigError.INVALID_POLICY)
            },

            "json_config_duplicate_array_value_rejected" to {
                val result = DaymatePolicyConfig.parse(
                    """{"allowedPackages": ["com.daymate.notes", "com.daymate.notes"]}""",
                )
                check(result is PolicyConfigResult.Failure)
                check(result.code == PolicyConfigError.DUPLICATE_VALUE)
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
