//! Facade that combines policy evaluation with audit recording.

use crate::action::ActionRequest;
use crate::audit::{AuditLog, DecisionKind};
use crate::error::Result;
use crate::policy::{Decision, PolicyEngine};

#[derive(Debug)]
pub struct CoreService {
    policy: PolicyEngine,
    audit: AuditLog,
}

impl CoreService {
    pub fn new(policy: PolicyEngine) -> Self {
        Self {
            policy,
            audit: AuditLog::new(),
        }
    }

    /// Evaluate a request and record the outcome. This does not execute the
    /// action; execution belongs to a later platform-integrated layer.
    pub fn evaluate(&mut self, request: &ActionRequest) -> Result<Decision> {
        let outcome = self.policy.evaluate(request);
        let (decision, reason): (DecisionKind, Option<String>) = match &outcome {
            Ok(Decision::Allowed { .. }) => (DecisionKind::Allowed, None),
            Ok(Decision::RequiresConfirmation { .. }) => (DecisionKind::RequiresConfirmation, None),
            Ok(Decision::Denied { reason }) => (DecisionKind::Denied, Some(reason.clone())),
            Err(error) => (DecisionKind::Invalid, Some(error.to_string())),
        };

        self.audit.record(
            &request.id,
            request.action.kind(),
            request.requester,
            decision,
            reason.as_deref(),
        );
        outcome
    }

    pub fn policy(&self) -> &PolicyEngine {
        &self.policy
    }

    pub fn policy_mut(&mut self) -> &mut PolicyEngine {
        &mut self.policy
    }

    pub fn audit(&self) -> &AuditLog {
        &self.audit
    }

    pub fn into_audit(self) -> AuditLog {
        self.audit
    }
}

impl Default for CoreService {
    fn default() -> Self {
        Self::new(PolicyEngine::default())
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::action::{Action, Requester};

    #[test]
    fn default_service_records_allowed_decision() {
        let request = ActionRequest::new(
            "req-1",
            Action::Speak {
                text: "hello".to_string(),
            },
            Requester::System,
        )
        .unwrap();
        let mut service = CoreService::default();
        assert!(matches!(
            service.evaluate(&request),
            Ok(Decision::Allowed { .. })
        ));
        assert_eq!(service.audit().len(), 1);
        assert_eq!(
            service.audit().last().unwrap().decision,
            DecisionKind::Allowed
        );
    }
}
