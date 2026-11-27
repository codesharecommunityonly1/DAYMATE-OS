//! Allow-list policy evaluation for typed DAYMATE actions.

use std::cell::RefCell;
use std::collections::{BTreeMap, BTreeSet};
use std::time::{SystemTime, UNIX_EPOCH};

use crate::action::{ActionRequest, Requester, Risk};
use crate::error::{CoreError, Result};

const MIN_TIMEOUT_MS: i64 = 100;
const MAX_TIMEOUT_MS: i64 = 60_000;

/// One allow-list rule. Rules are keyed by [`Action::kind`](crate::action::Action::kind).
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct PolicyRule {
    pub action_id: String,
    pub allowed: bool,
    pub allowed_requesters: Vec<Requester>,
    pub requires_confirmation: bool,
    pub timeout_ms: u32,
}

impl PolicyRule {
    pub fn validate(&self) -> Result<()> {
        if self.action_id.is_empty()
            || self
                .action_id
                .chars()
                .any(|c| c.is_control() || c.is_whitespace())
        {
            return Err(CoreError::InvalidPolicy(
                "action_id must be a non-empty identifier".to_string(),
            ));
        }
        if self.allowed_requesters.is_empty() {
            return Err(CoreError::InvalidPolicy(format!(
                "rule '{}' must allow at least one requester",
                self.action_id
            )));
        }
        let unique: BTreeSet<Requester> = self.allowed_requesters.iter().copied().collect();
        if unique.len() != self.allowed_requesters.len() {
            return Err(CoreError::InvalidPolicy(format!(
                "rule '{}' contains duplicate requesters",
                self.action_id
            )));
        }
        let timeout = i64::from(self.timeout_ms);
        if !(MIN_TIMEOUT_MS..=MAX_TIMEOUT_MS).contains(&timeout) {
            return Err(CoreError::InvalidPolicy(format!(
                "rule '{}' timeout_ms must be between 100 and 60000",
                self.action_id
            )));
        }
        Ok(())
    }

    pub fn allows(&self, requester: Requester) -> bool {
        self.allowed && self.allowed_requesters.contains(&requester)
    }
}

/// Deterministic or system clock used by the confirmation lifecycle.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Default)]
pub enum ConfirmationClock {
    #[default]
    System,
    Fixed(i64),
}

impl ConfirmationClock {
    pub fn now_ms(self) -> i64 {
        match self {
            Self::Fixed(value) => value,
            Self::System => SystemTime::now()
                .duration_since(UNIX_EPOCH)
                .map(|duration| duration.as_millis().min(i64::MAX as u128) as i64)
                .unwrap_or(0),
        }
    }
}

/// One issued confirmation. Identifiers are correlation values, not secrets.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct ConfirmationRecord {
    pub id: String,
    pub request_id: String,
    pub action_id: String,
    pub requester: Requester,
    pub issued_at_ms: i64,
    pub expires_at_ms: i64,
    pub consumed: bool,
}

/// In-memory authority for issued confirmations.
///
/// Only identifiers produced by [`ConfirmationLedger::issue`] can be consumed.
#[derive(Debug, Clone)]
pub struct ConfirmationLedger {
    available: bool,
    next_sequence: u64,
    records: BTreeMap<String, ConfirmationRecord>,
}

impl ConfirmationLedger {
    pub fn new() -> Self {
        Self {
            available: true,
            next_sequence: 1,
            records: BTreeMap::new(),
        }
    }

    /// State used when confirmation storage is unavailable. Every check fails
    /// closed rather than treating a caller-supplied identifier as authority.
    pub fn unavailable() -> Self {
        Self {
            available: false,
            next_sequence: 1,
            records: BTreeMap::new(),
        }
    }

    pub fn record(&self, id: &str) -> Option<&ConfirmationRecord> {
        self.records.get(id)
    }

    pub fn is_available(&self) -> bool {
        self.available
    }

    fn issue(&mut self, request: &ActionRequest, timeout_ms: u32, now_ms: i64) -> Result<String> {
        if !self.available {
            return Err(CoreError::ConfirmationUnavailable {
                request_id: request.id.clone(),
            });
        }

        let sequence = self.next_sequence.checked_add(1).ok_or_else(|| {
            CoreError::ConfirmationUnavailable {
                request_id: request.id.clone(),
            }
        })?;
        let action_id = request.action.kind();
        let id = if self.next_sequence == 1 {
            format!("confirm:{}:{}", request.id, action_id)
        } else {
            format!(
                "confirm:{}:{}:{}",
                request.id, action_id, self.next_sequence
            )
        };
        self.next_sequence = sequence;

        self.records.insert(
            id.clone(),
            ConfirmationRecord {
                id: id.clone(),
                request_id: request.id.clone(),
                action_id: action_id.to_string(),
                requester: request.requester,
                issued_at_ms: now_ms,
                expires_at_ms: now_ms.saturating_add(i64::from(timeout_ms)),
                consumed: false,
            },
        );
        Ok(id)
    }

    fn consume(&mut self, request: &ActionRequest, now_ms: i64) -> Result<()> {
        if !self.available {
            return Err(CoreError::ConfirmationUnavailable {
                request_id: request.id.clone(),
            });
        }

        let id =
            request
                .confirmation_id
                .as_deref()
                .ok_or_else(|| CoreError::InvalidConfirmation {
                    reason: "confirmation is required".to_string(),
                })?;
        let record = self
            .records
            .get_mut(id)
            .ok_or_else(|| CoreError::InvalidConfirmation {
                reason: "confirmation was not issued".to_string(),
            })?;

        if record.consumed {
            return Err(CoreError::ConfirmationAlreadyUsed {
                request_id: record.request_id.clone(),
            });
        }
        if now_ms > record.expires_at_ms {
            record.consumed = true;
            return Err(CoreError::ExpiredConfirmation {
                request_id: record.request_id.clone(),
            });
        }
        if record.request_id != request.id
            || record.action_id != request.action.kind()
            || record.requester != request.requester
        {
            return Err(CoreError::InvalidConfirmation {
                reason: "confirmation does not match the request".to_string(),
            });
        }

        record.consumed = true;
        Ok(())
    }
}

impl Default for ConfirmationLedger {
    fn default() -> Self {
        Self::new()
    }
}

/// The outcome of policy evaluation. No action is executed by this module.
#[derive(Debug, Clone, PartialEq, Eq)]
pub enum Decision {
    Allowed {
        timeout_ms: u32,
        risk: Risk,
    },
    RequiresConfirmation {
        prompt: String,
        confirmation_id: String,
    },
    Denied {
        reason: String,
    },
}

#[derive(Debug, Clone)]
pub struct PolicyEngine {
    rules: BTreeMap<String, PolicyRule>,
    confirmations: RefCell<ConfirmationLedger>,
    clock: ConfirmationClock,
}

impl PolicyEngine {
    pub fn new(rules: Vec<PolicyRule>) -> Result<Self> {
        Self::new_with_clock(rules, ConfirmationClock::System)
    }

    pub fn new_with_clock(rules: Vec<PolicyRule>, clock: ConfirmationClock) -> Result<Self> {
        let mut indexed = BTreeMap::new();
        for rule in rules {
            rule.validate()?;
            let action_id = rule.action_id.clone();
            if indexed.insert(action_id.clone(), rule).is_some() {
                return Err(CoreError::InvalidPolicy(format!(
                    "duplicate rule for action '{}'",
                    action_id
                )));
            }
        }
        if indexed.is_empty() {
            return Err(CoreError::InvalidPolicy(
                "policy must contain at least one rule".to_string(),
            ));
        }
        Ok(Self {
            rules: indexed,
            confirmations: RefCell::new(ConfirmationLedger::new()),
            clock,
        })
    }

    /// Conservative built-in policy used when no external configuration has
    /// been loaded. Device-control actions require explicit confirmation.
    pub fn builtin() -> Self {
        Self::new(Self::builtin_rules()).expect("the built-in policy must be valid")
    }

    pub fn builtin_with_clock(clock: ConfirmationClock) -> Self {
        Self::new_with_clock(Self::builtin_rules(), clock)
            .expect("the built-in policy must be valid")
    }

    fn builtin_rules() -> Vec<PolicyRule> {
        vec![
            PolicyRule {
                action_id: "open_app".to_string(),
                allowed: true,
                allowed_requesters: vec![Requester::Voice, Requester::Accessibility],
                requires_confirmation: false,
                timeout_ms: 3_000,
            },
            PolicyRule {
                action_id: "set_volume".to_string(),
                allowed: true,
                allowed_requesters: vec![
                    Requester::Voice,
                    Requester::Accessibility,
                    Requester::System,
                ],
                requires_confirmation: false,
                timeout_ms: 2_000,
            },
            PolicyRule {
                action_id: "toggle_wifi".to_string(),
                allowed: true,
                allowed_requesters: vec![Requester::Voice, Requester::System],
                requires_confirmation: true,
                timeout_ms: 8_000,
            },
            PolicyRule {
                action_id: "create_note".to_string(),
                allowed: true,
                allowed_requesters: vec![Requester::Voice, Requester::Accessibility],
                requires_confirmation: false,
                timeout_ms: 3_000,
            },
            PolicyRule {
                action_id: "set_reminder".to_string(),
                allowed: true,
                allowed_requesters: vec![Requester::Voice, Requester::Accessibility],
                requires_confirmation: false,
                timeout_ms: 3_000,
            },
            PolicyRule {
                action_id: "speak".to_string(),
                allowed: true,
                allowed_requesters: vec![
                    Requester::Voice,
                    Requester::Accessibility,
                    Requester::System,
                ],
                requires_confirmation: false,
                timeout_ms: 5_000,
            },
        ]
    }

    /// Evaluate a request without executing it.
    ///
    /// A confirmation identifier is accepted only when this engine previously
    /// issued it for the same request, action and requester, and it has neither
    /// expired nor been consumed.
    pub fn evaluate(&self, request: &ActionRequest) -> Result<Decision> {
        request.action.validate()?;
        let now_ms = self.clock.now_ms();

        let action_id = request.action.kind();
        let rule = self
            .rules
            .get(action_id)
            .ok_or_else(|| CoreError::UnknownAction {
                action_id: action_id.to_string(),
            })?;

        if !rule.allowed {
            return Ok(Decision::Denied {
                reason: format!("action '{action_id}' is disabled by policy"),
            });
        }
        if !rule.allows(request.requester) {
            return Ok(Decision::Denied {
                reason: format!(
                    "requester '{}' is not allowed to request '{action_id}'",
                    request.requester
                ),
            });
        }
        if rule.requires_confirmation {
            let mut confirmations = self.confirmations.try_borrow_mut().map_err(|_| {
                CoreError::ConfirmationUnavailable {
                    request_id: request.id.clone(),
                }
            })?;

            if request.confirmation_id.is_none() {
                let confirmation_id = confirmations.issue(request, rule.timeout_ms, now_ms)?;
                return Ok(Decision::RequiresConfirmation {
                    prompt: format!("Confirm '{action_id}' before continuing."),
                    confirmation_id,
                });
            }
            confirmations.consume(request, now_ms)?;
        }

        Ok(Decision::Allowed {
            timeout_ms: rule.timeout_ms,
            risk: request.action.risk(),
        })
    }

    pub fn rule(&self, action_id: &str) -> Option<&PolicyRule> {
        self.rules.get(action_id)
    }

    /// Sorted action identifiers, useful for diagnostics and tests.
    pub fn action_ids(&self) -> Vec<&str> {
        self.rules.keys().map(String::as_str).collect()
    }

    pub fn set_clock(&mut self, clock: ConfirmationClock) {
        self.clock = clock;
    }

    pub fn set_confirmation_state(&mut self, ledger: ConfirmationLedger) {
        self.confirmations = RefCell::new(ledger);
    }

    pub fn confirmation_record(&self, id: &str) -> Option<ConfirmationRecord> {
        self.confirmations.try_borrow().ok()?.record(id).cloned()
    }
}

impl Default for PolicyEngine {
    fn default() -> Self {
        Self::builtin()
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::action::{Action, AudioStream};

    #[test]
    fn default_policy_covers_every_typed_action() {
        let engine = PolicyEngine::default();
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
    }

    #[test]
    fn unknown_action_is_rejected() {
        let request = ActionRequest::new(
            "req-1",
            Action::SetVolume {
                stream: AudioStream::Media,
                level: 50,
            },
            Requester::Voice,
        )
        .unwrap();
        let mut engine = PolicyEngine::default();
        engine.rules.remove("set_volume");
        assert!(matches!(
            engine.evaluate(&request),
            Err(CoreError::UnknownAction { .. })
        ));
    }

    #[test]
    fn duplicate_rules_are_rejected() {
        let rule = PolicyRule {
            action_id: "speak".to_string(),
            allowed: true,
            allowed_requesters: vec![Requester::System],
            requires_confirmation: false,
            timeout_ms: 1_000,
        };
        assert!(matches!(
            PolicyEngine::new(vec![rule.clone(), rule]),
            Err(CoreError::InvalidPolicy(_))
        ));
    }

    #[test]
    fn confirmation_is_single_use_and_bound_to_its_request() {
        let engine = PolicyEngine::builtin_with_clock(ConfirmationClock::Fixed(0));
        let request = ActionRequest::new(
            "req-2",
            Action::ToggleWifi { enabled: false },
            Requester::Voice,
        )
        .unwrap();
        let id = match engine.evaluate(&request).unwrap() {
            Decision::RequiresConfirmation {
                confirmation_id, ..
            } => confirmation_id,
            other => panic!("expected confirmation, got {other:?}"),
        };
        let confirmed = request.clone().with_confirmation_id(id.clone()).unwrap();
        assert!(matches!(
            engine.evaluate(&confirmed),
            Ok(Decision::Allowed { .. })
        ));
        assert!(matches!(
            engine.evaluate(&confirmed),
            Err(CoreError::ConfirmationAlreadyUsed { .. })
        ));

        let other_request = ActionRequest::new(
            "req-9",
            Action::ToggleWifi { enabled: true },
            Requester::Voice,
        )
        .unwrap()
        .with_confirmation_id(id)
        .unwrap();
        assert!(matches!(
            engine.evaluate(&other_request),
            Err(CoreError::InvalidConfirmation { .. })
        ));
    }

    #[test]
    fn unavailable_confirmation_state_fails_closed() {
        let mut engine = PolicyEngine::builtin_with_clock(ConfirmationClock::Fixed(0));
        engine.set_confirmation_state(ConfirmationLedger::unavailable());
        let request = ActionRequest::new(
            "req-3",
            Action::ToggleWifi { enabled: false },
            Requester::Voice,
        )
        .unwrap();
        assert!(matches!(
            engine.evaluate(&request),
            Err(CoreError::ConfirmationUnavailable { .. })
        ));
    }
}
