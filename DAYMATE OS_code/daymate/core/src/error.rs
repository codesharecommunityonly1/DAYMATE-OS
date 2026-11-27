use std::fmt;

/// Errors produced by DAYMATE core contracts and policy evaluation.
///
/// These errors are deliberately descriptive but never contain credentials,
/// signing material or raw voice-command payloads.
#[derive(Debug, Clone, PartialEq, Eq)]
pub enum CoreError {
    InvalidRequestId {
        reason: String,
    },
    InvalidConfirmationId {
        reason: String,
    },
    InvalidConfirmation {
        reason: String,
    },
    ExpiredConfirmation {
        request_id: String,
    },
    ConfirmationAlreadyUsed {
        request_id: String,
    },
    ConfirmationUnavailable {
        request_id: String,
    },
    UnknownAction {
        action_id: String,
    },
    InvalidParameter {
        action_id: String,
        parameter: String,
        reason: String,
    },
    InvalidPolicy(String),
    Cancelled {
        request_id: String,
    },
    TimedOut {
        request_id: String,
    },
}

impl fmt::Display for CoreError {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        match self {
            Self::InvalidRequestId { reason } => write!(f, "invalid request id: {reason}"),
            Self::InvalidConfirmationId { reason } => {
                write!(f, "invalid confirmation id: {reason}")
            }
            Self::InvalidConfirmation { reason } => {
                write!(f, "invalid confirmation: {reason}")
            }
            Self::ExpiredConfirmation { request_id } => {
                write!(f, "confirmation expired for request {request_id}")
            }
            Self::ConfirmationAlreadyUsed { request_id } => {
                write!(f, "confirmation already used for request {request_id}")
            }
            Self::ConfirmationUnavailable { request_id } => {
                write!(f, "confirmation state unavailable for request {request_id}")
            }
            Self::UnknownAction { action_id } => write!(f, "unknown action: {action_id}"),
            Self::InvalidParameter {
                action_id,
                parameter,
                reason,
            } => write!(f, "invalid {parameter} for {action_id}: {reason}"),
            Self::InvalidPolicy(reason) => write!(f, "invalid policy: {reason}"),
            Self::Cancelled { request_id } => write!(f, "request {request_id} was cancelled"),
            Self::TimedOut { request_id } => write!(f, "request {request_id} timed out"),
        }
    }
}

impl std::error::Error for CoreError {}

pub type Result<T> = std::result::Result<T, CoreError>;

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn displays_invalid_parameter_without_payload() {
        let error = CoreError::InvalidParameter {
            action_id: "create_note".to_string(),
            parameter: "title".to_string(),
            reason: "must not be empty".to_string(),
        };
        assert_eq!(
            error.to_string(),
            "invalid title for create_note: must not be empty"
        );
    }
}
