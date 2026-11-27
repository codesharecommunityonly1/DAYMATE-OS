use daymate_core::{
    default_policy_json, Action, ActionRequest, AudioStream, ConfirmationClock, ConfirmationLedger,
    CoreError, CoreService, Decision, DecisionKind, PolicyConfig, PolicyEngine, PolicyRule,
    Requester,
};

#[test]
fn safe_action_is_allowed_and_audited() {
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

    assert!(matches!(
        decision,
        Decision::Allowed {
            timeout_ms: 3_000,
            risk: daymate_core::Risk::LocalContent,
        }
    ));
    assert_eq!(service.audit().len(), 1);
    let event = service.audit().last().unwrap();
    assert_eq!(event.request_id, "req-1");
    assert_eq!(event.action_id, "open_app");
    assert_eq!(event.decision, DecisionKind::Allowed);
}

#[test]
fn device_control_requires_confirmation_before_it_is_allowed() {
    let request = ActionRequest::new(
        "req-2",
        Action::ToggleWifi { enabled: false },
        Requester::Voice,
    )
    .unwrap();

    let mut service = CoreService::default();
    let first = service.evaluate(&request).unwrap();
    match first {
        Decision::RequiresConfirmation {
            confirmation_id,
            prompt,
        } => {
            assert_eq!(confirmation_id, "confirm:req-2:toggle_wifi");
            assert!(prompt.contains("toggle_wifi"));
        }
        other => panic!("expected confirmation, got {other:?}"),
    }

    let confirmed = request
        .with_confirmation_id("confirm:req-2:toggle_wifi")
        .unwrap();
    assert!(matches!(
        service.evaluate(&confirmed).unwrap(),
        Decision::Allowed { .. }
    ));
    assert_eq!(service.audit().len(), 2);
    assert_eq!(
        service.audit().events()[0].decision,
        DecisionKind::RequiresConfirmation
    );
    assert_eq!(service.audit().events()[1].decision, DecisionKind::Allowed);
}

#[test]
fn disallowed_requester_is_denied() {
    let request = ActionRequest::new(
        "req-3",
        Action::OpenApp {
            package: "com.example.notes".to_string(),
        },
        Requester::System,
    )
    .unwrap();

    let mut service = CoreService::default();
    match service.evaluate(&request).unwrap() {
        Decision::Denied { reason } => assert!(reason.contains("system")),
        other => panic!("expected denial, got {other:?}"),
    }
    assert_eq!(
        service.audit().last().unwrap().decision,
        DecisionKind::Denied
    );
}

#[test]
fn invalid_parameters_fail_before_policy_evaluation() {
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
    let error = service.evaluate(&request).unwrap_err();
    assert!(matches!(error, CoreError::InvalidParameter { .. }));
    assert_eq!(
        service.audit().last().unwrap().decision,
        DecisionKind::Invalid
    );
}

#[test]
fn configuration_produces_the_expected_policy() {
    let config = PolicyConfig::from_json(default_policy_json()).unwrap();
    let engine = config.into_engine().unwrap();
    assert_eq!(
        engine.action_ids(),
        vec![
            "create_note",
            "open_app",
            "set_reminder",
            "set_volume",
            "speak",
            "toggle_wifi",
        ]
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
    assert!(matches!(
        engine.evaluate(&request).unwrap(),
        Decision::Allowed { .. }
    ));
}

#[test]
fn duplicate_configuration_rules_are_rejected() {
    let json = r#"{
      "rules": [
        {
          "action_id": "speak",
          "allowed": true,
          "requesters": ["system"],
          "requires_confirmation": false,
          "timeout_ms": 1000
        },
        {
          "action_id": "speak",
          "allowed": true,
          "requesters": ["voice"],
          "requires_confirmation": false,
          "timeout_ms": 1000
        }
      ]
    }"#;
    assert!(matches!(
        PolicyConfig::from_json(json),
        Err(CoreError::InvalidPolicy(_))
    ));
}

#[test]
fn audit_log_does_not_contain_action_payloads() {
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
    assert!(!dump.contains("PRIVATE_TITLE_MARKER"));
    assert!(!dump.contains("PRIVATE_BODY_MARKER"));
}

#[test]
fn fabricated_confirmation_is_rejected() {
    let request = ActionRequest::new(
        "req-7",
        Action::ToggleWifi { enabled: false },
        Requester::Voice,
    )
    .unwrap()
    .with_confirmation_id("confirm:req-7:toggle_wifi")
    .unwrap();
    let mut service = CoreService::new(PolicyEngine::builtin_with_clock(ConfirmationClock::Fixed(
        0,
    )));

    assert!(matches!(
        service.evaluate(&request),
        Err(CoreError::InvalidConfirmation { .. })
    ));
    assert_eq!(service.audit().len(), 1);
    assert_eq!(
        service.audit().last().unwrap().decision,
        DecisionKind::Invalid
    );
}

#[test]
fn confirmation_is_bound_to_request_requester_and_action() {
    let mut service = CoreService::new(PolicyEngine::builtin_with_clock(ConfirmationClock::Fixed(
        0,
    )));
    let request = ActionRequest::new(
        "req-8",
        Action::ToggleWifi { enabled: false },
        Requester::Voice,
    )
    .unwrap();
    let id = match service.evaluate(&request).unwrap() {
        Decision::RequiresConfirmation {
            confirmation_id, ..
        } => confirmation_id,
        other => panic!("expected confirmation, got {other:?}"),
    };

    let wrong_request = ActionRequest::new(
        "req-9",
        Action::ToggleWifi { enabled: false },
        Requester::Voice,
    )
    .unwrap()
    .with_confirmation_id(id.clone())
    .unwrap();
    assert!(matches!(
        service.evaluate(&wrong_request),
        Err(CoreError::InvalidConfirmation { .. })
    ));

    let wrong_requester = ActionRequest::new(
        "req-8",
        Action::ToggleWifi { enabled: false },
        Requester::System,
    )
    .unwrap()
    .with_confirmation_id(id.clone())
    .unwrap();
    assert!(matches!(
        service.evaluate(&wrong_requester),
        Err(CoreError::InvalidConfirmation { .. })
    ));

    let confirmed = request.with_confirmation_id(id.clone()).unwrap();
    assert!(matches!(
        service.evaluate(&confirmed),
        Ok(Decision::Allowed { .. })
    ));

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
    let engine = PolicyEngine::new_with_clock(rules, ConfirmationClock::Fixed(0)).unwrap();
    let wifi_request = ActionRequest::new(
        "req-a",
        Action::ToggleWifi { enabled: false },
        Requester::Voice,
    )
    .unwrap();
    let wifi_id = match engine.evaluate(&wifi_request).unwrap() {
        Decision::RequiresConfirmation {
            confirmation_id, ..
        } => confirmation_id,
        other => panic!("expected confirmation, got {other:?}"),
    };
    let wrong_action = ActionRequest::new(
        "req-a",
        Action::SetReminder {
            label: "Call".to_string(),
            minutes_from_now: 5,
        },
        Requester::Voice,
    )
    .unwrap()
    .with_confirmation_id(wifi_id)
    .unwrap();
    assert!(matches!(
        engine.evaluate(&wrong_action),
        Err(CoreError::InvalidConfirmation { .. })
    ));
}

#[test]
fn expired_and_reused_confirmations_are_rejected() {
    let mut service = CoreService::new(PolicyEngine::builtin_with_clock(ConfirmationClock::Fixed(
        0,
    )));
    let request = ActionRequest::new(
        "req-10",
        Action::ToggleWifi { enabled: false },
        Requester::Voice,
    )
    .unwrap();
    let id = match service.evaluate(&request).unwrap() {
        Decision::RequiresConfirmation {
            confirmation_id, ..
        } => confirmation_id,
        other => panic!("expected confirmation, got {other:?}"),
    };
    let confirmed = request.with_confirmation_id(id).unwrap();
    service
        .policy_mut()
        .set_clock(ConfirmationClock::Fixed(8_001));
    assert!(matches!(
        service.evaluate(&confirmed),
        Err(CoreError::ExpiredConfirmation { .. })
    ));

    let mut reuse_service = CoreService::new(PolicyEngine::builtin_with_clock(
        ConfirmationClock::Fixed(0),
    ));
    let request = ActionRequest::new(
        "req-11",
        Action::ToggleWifi { enabled: false },
        Requester::Voice,
    )
    .unwrap();
    let id = match reuse_service.evaluate(&request).unwrap() {
        Decision::RequiresConfirmation {
            confirmation_id, ..
        } => confirmation_id,
        other => panic!("expected confirmation, got {other:?}"),
    };
    let confirmed = request.with_confirmation_id(id).unwrap();
    assert!(matches!(
        reuse_service.evaluate(&confirmed),
        Ok(Decision::Allowed { .. })
    ));
    assert!(matches!(
        reuse_service.evaluate(&confirmed),
        Err(CoreError::ConfirmationAlreadyUsed { .. })
    ));
}

#[test]
fn missing_confirmation_state_fails_closed() {
    let mut engine = PolicyEngine::builtin_with_clock(ConfirmationClock::Fixed(0));
    engine.set_confirmation_state(ConfirmationLedger::unavailable());
    let mut service = CoreService::new(engine);
    let request = ActionRequest::new(
        "req-12",
        Action::ToggleWifi { enabled: false },
        Requester::Voice,
    )
    .unwrap();

    assert!(matches!(
        service.evaluate(&request),
        Err(CoreError::ConfirmationUnavailable { .. })
    ));
}
