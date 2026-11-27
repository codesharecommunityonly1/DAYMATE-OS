//! Minimal, privacy-preserving audit trail for policy decisions.
//!
//! Audit events intentionally store only identifiers, requester and decision.
//! Command text, note content and confirmation identifiers are never written
//! to the audit log.

use crate::action::Requester;

const MAX_REASON_CHARS: usize = 256;
const MAX_IDENTIFIER_CHARS: usize = 128;

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum DecisionKind {
    Allowed,
    RequiresConfirmation,
    Denied,
    Invalid,
    Cancelled,
    TimedOut,
}

impl DecisionKind {
    pub fn as_str(self) -> &'static str {
        match self {
            Self::Allowed => "allowed",
            Self::RequiresConfirmation => "requires_confirmation",
            Self::Denied => "denied",
            Self::Invalid => "invalid",
            Self::Cancelled => "cancelled",
            Self::TimedOut => "timed_out",
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct AuditEvent {
    pub sequence: u64,
    pub request_id: String,
    pub action_id: String,
    pub requester: Requester,
    pub decision: DecisionKind,
    pub reason: Option<String>,
}

#[derive(Debug, Clone)]
pub struct AuditLog {
    events: Vec<AuditEvent>,
    next_sequence: u64,
}

impl Default for AuditLog {
    fn default() -> Self {
        Self::new()
    }
}

impl AuditLog {
    pub fn new() -> Self {
        Self {
            events: Vec::new(),
            next_sequence: 1,
        }
    }

    pub fn record(
        &mut self,
        request_id: &str,
        action_id: &str,
        requester: Requester,
        decision: DecisionKind,
        reason: Option<&str>,
    ) -> AuditEvent {
        let event = AuditEvent {
            sequence: self.next_sequence,
            request_id: sanitize(request_id),
            action_id: sanitize(action_id),
            requester,
            decision,
            reason: sanitize_optional(reason),
        };
        self.next_sequence += 1;
        self.events.push(event.clone());
        event
    }

    pub fn events(&self) -> &[AuditEvent] {
        &self.events
    }

    pub fn last(&self) -> Option<&AuditEvent> {
        self.events.last()
    }

    pub fn len(&self) -> usize {
        self.events.len()
    }

    pub fn is_empty(&self) -> bool {
        self.events.is_empty()
    }
}

fn sanitize(value: &str) -> String {
    value
        .chars()
        .take(MAX_IDENTIFIER_CHARS)
        .map(|c| if c.is_control() { ' ' } else { c })
        .collect()
}

fn sanitize_optional(value: Option<&str>) -> Option<String> {
    let value = value?;
    let cleaned = sanitize_reason(value);
    if cleaned.is_empty() {
        None
    } else {
        Some(cleaned)
    }
}

fn sanitize_reason(value: &str) -> String {
    value
        .chars()
        .take(MAX_REASON_CHARS)
        .map(|c| if c.is_control() { ' ' } else { c })
        .collect()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn sequences_start_at_one_and_increment() {
        let mut log = AuditLog::new();
        let first = log.record(
            "req-1",
            "speak",
            Requester::System,
            DecisionKind::Allowed,
            None,
        );
        let second = log.record(
            "req-2",
            "open_app",
            Requester::Voice,
            DecisionKind::Denied,
            Some("policy denial"),
        );
        assert_eq!(first.sequence, 1);
        assert_eq!(second.sequence, 2);
        assert_eq!(log.len(), 2);
        assert_eq!(log.last(), Some(&second));
    }

    #[test]
    fn reason_is_bounded_and_control_characters_are_removed() {
        let mut log = AuditLog::new();
        let event = log.record(
            "req-1",
            "speak",
            Requester::System,
            DecisionKind::Invalid,
            Some("bad\nvalue"),
        );
        assert_eq!(event.reason.as_deref(), Some("bad value"));
    }

    #[test]
    fn decision_kind_has_stable_names() {
        assert_eq!(
            DecisionKind::RequiresConfirmation.as_str(),
            "requires_confirmation"
        );
        assert_eq!(DecisionKind::TimedOut.as_str(), "timed_out");
    }
}
