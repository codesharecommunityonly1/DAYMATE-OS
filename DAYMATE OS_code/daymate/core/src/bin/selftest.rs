//! Single-threaded self-test for DAYMATE core.
//!
//! This binary deliberately avoids the libtest harness. The available Windows
//! host has no Visual Studio C runtime import libraries, and libtest's thread
//! handling cannot run in that minimal link environment. The checks below are
//! the same behavioural checks as `tests/policy_integration.rs`, executed on
//! the main thread by `tools/verify_core.py`.

use daymate_core::{
    default_policy_json, Action, ActionRequest, AudioStream, ConfirmationClock, ConfirmationLedger,
    CoreError, CoreService, Decision, DecisionKind, PolicyConfig, PolicyEngine, PolicyRule,
    Requester, Risk,
};

fn check(name: &str, condition: bool, failures: &mut usize) {
    if condition {
        println!("PASS {name}");
    } else {
        println!("FAIL {name}");
        *failures += 1;
    }
}

fn main() -> std::process::ExitCode {
    let mut failures = 0usize;

    // Safe typed action is allowed and audited.
    let request = ActionRequest::new(
        "req-1",
        Action::OpenApp {
            package: "com.example.notes".to_string(),
        },
        Requester::Voice,
    )
    .unwrap();
    let mut service = CoreService::new(PolicyEngine::default());
    let decision = service.evaluate(&request).unwrap();
    check(
        "safe_action_allowed",
        matches!(
            decision,
            Decision::Allowed {
                timeout_ms: 3_000,
                risk: Risk::LocalContent,
            }
        ),
        &mut failures,
    );
    check(
        "allowed_decision_audited",
        service.audit().len() == 1
            && service.audit().last().unwrap().decision == DecisionKind::Allowed,
        &mut failures,
    );

    // Device control requires confirmation before it is allowed.
    let request = ActionRequest::new(
        "req-2",
        Action::ToggleWifi { enabled: false },
        Requester::Voice,
    )
    .unwrap();
    let mut service = CoreService::default();
    let first = service.evaluate(&request).unwrap();
    let confirmation_id = match first {
        Decision::RequiresConfirmation {
            confirmation_id, ..
        } => Some(confirmation_id),
        _ => None,
    };
    check(
        "confirmation_required",
        confirmation_id.as_deref() == Some("confirm:req-2:toggle_wifi"),
        &mut failures,
    );
    let confirmed = request
        .clone()
        .with_confirmation_id("confirm:req-2:toggle_wifi")
        .unwrap();
    check(
        "confirmed_action_allowed",
        matches!(
            service.evaluate(&confirmed).unwrap(),
            Decision::Allowed { .. }
        ),
        &mut failures,
    );
    check(
        "confirmation_audit_order",
        service.audit().len() == 2
            && service.audit().events()[0].decision == DecisionKind::RequiresConfirmation
            && service.audit().events()[1].decision == DecisionKind::Allowed,
        &mut failures,
    );

    // A fabricated confirmation identifier is not authority.
    let mut forged_service = CoreService::new(PolicyEngine::builtin_with_clock(
        ConfirmationClock::Fixed(0),
    ));
    let forged = ActionRequest::new(
        "req-9",
        Action::ToggleWifi { enabled: true },
        Requester::Voice,
    )
    .unwrap()
    .with_confirmation_id("confirm:req-9:toggle_wifi")
    .unwrap();
    check(
        "forged_confirmation_rejected",
        matches!(
            forged_service.evaluate(&forged),
            Err(CoreError::InvalidConfirmation { .. })
        ),
        &mut failures,
    );

    // Confirmation is bound to the requester that requested it.
    let mut mismatch_service = CoreService::new(PolicyEngine::builtin_with_clock(
        ConfirmationClock::Fixed(0),
    ));
    let issued = match mismatch_service.evaluate(&request).unwrap() {
        Decision::RequiresConfirmation {
            confirmation_id, ..
        } => confirmation_id,
        other => panic!("expected confirmation, got {other:?}"),
    };
    let wrong_requester = ActionRequest::new(
        "req-2",
        Action::ToggleWifi { enabled: false },
        Requester::System,
    )
    .unwrap()
    .with_confirmation_id(issued)
    .unwrap();
    check(
        "confirmation_requester_mismatch_rejected",
        matches!(
            mismatch_service.evaluate(&wrong_requester),
            Err(CoreError::InvalidConfirmation { .. })
        ),
        &mut failures,
    );

    // Confirmation is bound to the action that was confirmed.
    let rules = vec![
        PolicyRule {
            action_id: "toggle_wifi".to_string(),
            allowed: true,
            allowed_requesters: vec![Requester::Voice],
            requires_confirmation: true,
            timeout_ms: 8_000,
        },
        PolicyRule {
            action_id: "set_reminder".to_string(),
            allowed: true,
            allowed_requesters: vec![Requester::Voice],
            requires_confirmation: true,
            timeout_ms: 3_000,
        },
    ];
    let action_engine = PolicyEngine::new_with_clock(rules, ConfirmationClock::Fixed(0)).unwrap();
    let wifi_request = ActionRequest::new(
        "req-a",
        Action::ToggleWifi { enabled: false },
        Requester::Voice,
    )
    .unwrap();
    let wifi_confirmation = match action_engine.evaluate(&wifi_request).unwrap() {
        Decision::RequiresConfirmation {
            confirmation_id, ..
        } => confirmation_id,
        other => panic!("expected confirmation, got {other:?}"),
    };
    let reminder_request = ActionRequest::new(
        "req-a",
        Action::SetReminder {
            label: "Call".to_string(),
            minutes_from_now: 5,
        },
        Requester::Voice,
    )
    .unwrap()
    .with_confirmation_id(wifi_confirmation)
    .unwrap();
    check(
        "confirmation_action_mismatch_rejected",
        matches!(
            action_engine.evaluate(&reminder_request),
            Err(CoreError::InvalidConfirmation { .. })
        ),
        &mut failures,
    );

    // Confirmation expires and cannot be reused.
    let mut expired_service = CoreService::new(PolicyEngine::builtin_with_clock(
        ConfirmationClock::Fixed(0),
    ));
    let issued = match expired_service.evaluate(&request).unwrap() {
        Decision::RequiresConfirmation {
            confirmation_id, ..
        } => confirmation_id,
        other => panic!("expected confirmation, got {other:?}"),
    };
    let confirmed = request.clone().with_confirmation_id(issued).unwrap();
    expired_service
        .policy_mut()
        .set_clock(ConfirmationClock::Fixed(8_001));
    check(
        "confirmation_expires",
        matches!(
            expired_service.evaluate(&confirmed),
            Err(CoreError::ExpiredConfirmation { .. })
        ),
        &mut failures,
    );

    let mut reuse_service = CoreService::new(PolicyEngine::builtin_with_clock(
        ConfirmationClock::Fixed(0),
    ));
    let issued = match reuse_service.evaluate(&request).unwrap() {
        Decision::RequiresConfirmation {
            confirmation_id, ..
        } => confirmation_id,
        other => panic!("expected confirmation, got {other:?}"),
    };
    let confirmed = request.clone().with_confirmation_id(issued).unwrap();
    check(
        "first_confirmation_consumed",
        matches!(
            reuse_service.evaluate(&confirmed),
            Ok(Decision::Allowed { .. })
        ),
        &mut failures,
    );
    check(
        "confirmation_reuse_rejected",
        matches!(
            reuse_service.evaluate(&confirmed),
            Err(CoreError::ConfirmationAlreadyUsed { .. })
        ),
        &mut failures,
    );

    // Missing confirmation state fails closed.
    let mut unavailable_engine = PolicyEngine::builtin_with_clock(ConfirmationClock::Fixed(0));
    unavailable_engine.set_confirmation_state(ConfirmationLedger::unavailable());
    let mut unavailable_service = CoreService::new(unavailable_engine);
    check(
        "confirmation_state_unavailable_fails_closed",
        matches!(
            unavailable_service.evaluate(&request),
            Err(CoreError::ConfirmationUnavailable { .. })
        ),
        &mut failures,
    );

    // Requester restrictions are enforced.
    let request = ActionRequest::new(
        "req-3",
        Action::OpenApp {
            package: "com.example.notes".to_string(),
        },
        Requester::System,
    )
    .unwrap();
    let mut service = CoreService::default();
    let denied = matches!(service.evaluate(&request).unwrap(), Decision::Denied { .. });
    check("requester_denied", denied, &mut failures);
    check(
        "denial_audited",
        service.audit().last().unwrap().decision == DecisionKind::Denied,
        &mut failures,
    );

    // Invalid parameters fail before policy evaluation and are audited.
    let mut request = ActionRequest::new(
        "req-4",
        Action::SetVolume {
            stream: AudioStream::Media,
            level: 50,
        },
        Requester::Voice,
    )
    .unwrap();
    request.action = Action::SetVolume {
        stream: AudioStream::Media,
        level: 101,
    };
    let mut service = CoreService::default();
    let invalid = matches!(
        service.evaluate(&request),
        Err(CoreError::InvalidParameter { .. })
    );
    check("invalid_parameter_rejected", invalid, &mut failures);
    check(
        "invalid_parameter_audited",
        service.audit().last().unwrap().decision == DecisionKind::Invalid,
        &mut failures,
    );

    // JSON configuration produces the expected policy.
    let config = PolicyConfig::from_json(default_policy_json()).unwrap();
    let engine = config.into_engine().unwrap();
    check(
        "config_action_ids",
        engine.action_ids()
            == vec![
                "create_note",
                "open_app",
                "set_reminder",
                "set_volume",
                "speak",
                "toggle_wifi",
            ],
        &mut failures,
    );
    let request = ActionRequest::new(
        "req-5",
        Action::CreateNote {
            title: "Shopping".to_string(),
            body: "Milk and bread".to_string(),
        },
        Requester::Accessibility,
    )
    .unwrap();
    check(
        "configured_note_allowed",
        matches!(engine.evaluate(&request).unwrap(), Decision::Allowed { .. }),
        &mut failures,
    );

    // Malformed and duplicate configurations are rejected.
    check(
        "malformed_config_rejected",
        matches!(
            PolicyConfig::from_json(r#"{"rules":["#),
            Err(CoreError::InvalidPolicy(_))
        ),
        &mut failures,
    );
    let duplicate = r#"{
        "rules": [
            {"action_id":"speak","allowed":true,"requesters":["system"],"requires_confirmation":false,"timeout_ms":1000},
            {"action_id":"speak","allowed":true,"requesters":["voice"],"requires_confirmation":false,"timeout_ms":1000}
        ]
    }"#;
    check(
        "duplicate_rules_rejected",
        matches!(
            PolicyConfig::from_json(duplicate),
            Err(CoreError::InvalidPolicy(_))
        ),
        &mut failures,
    );

    // Audit events never contain action payloads.
    let request = ActionRequest::new(
        "req-6",
        Action::CreateNote {
            title: "PRIVATE_TITLE_MARKER".to_string(),
            body: "PRIVATE_BODY_MARKER".to_string(),
        },
        Requester::Voice,
    )
    .unwrap();
    let mut service = CoreService::default();
    service.evaluate(&request).unwrap();
    let dump = format!("{:?}", service.audit().events());
    check(
        "audit_redacts_payloads",
        !dump.contains("PRIVATE_TITLE_MARKER") && !dump.contains("PRIVATE_BODY_MARKER"),
        &mut failures,
    );

    println!("selftest: 21 checks, {failures} failures");
    if failures == 0 {
        std::process::ExitCode::SUCCESS
    } else {
        std::process::ExitCode::FAILURE
    }
}
