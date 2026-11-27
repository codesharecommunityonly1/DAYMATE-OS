//! Typed action contracts.
//!
//! DAYMATE never executes arbitrary commands derived from natural language.
//! Every supported operation is represented here as a typed [`Action`] with a
//! fixed parameter shape, explicit risk level and validation rules.

use std::fmt;

use crate::error::{CoreError, Result};

const MAX_REQUEST_ID: usize = 128;
const MAX_CONFIRMATION_ID: usize = 128;
const MAX_TITLE: usize = 200;
const MAX_TEXT: usize = 1024;
const MAX_PACKAGE: usize = 150;
const MAX_REMINDER_MINUTES: u32 = 1440;

/// The origin of an action request. Policy rules decide which requesters may
/// use which actions.
#[derive(Debug, Clone, Copy, PartialEq, Eq, PartialOrd, Ord)]
pub enum Requester {
    Voice,
    Accessibility,
    System,
}

impl Requester {
    pub fn as_str(self) -> &'static str {
        match self {
            Self::Voice => "voice",
            Self::Accessibility => "accessibility",
            Self::System => "system",
        }
    }

    pub fn parse(value: &str) -> Option<Self> {
        match value {
            "voice" => Some(Self::Voice),
            "accessibility" => Some(Self::Accessibility),
            "system" => Some(Self::System),
            _ => None,
        }
    }
}

impl fmt::Display for Requester {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        f.write_str(self.as_str())
    }
}

/// Android audio streams that DAYMATE may adjust through a typed action.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum AudioStream {
    Media,
    Alarm,
    Notification,
    Voice,
}

impl AudioStream {
    pub fn as_str(self) -> &'static str {
        match self {
            Self::Media => "media",
            Self::Alarm => "alarm",
            Self::Notification => "notification",
            Self::Voice => "voice",
        }
    }

    pub fn parse(value: &str) -> Option<Self> {
        match value {
            "media" => Some(Self::Media),
            "alarm" => Some(Self::Alarm),
            "notification" => Some(Self::Notification),
            "voice" => Some(Self::Voice),
            _ => None,
        }
    }
}

impl fmt::Display for AudioStream {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        f.write_str(self.as_str())
    }
}

/// Coarse risk classification used by the policy layer and user prompts.
#[derive(Debug, Clone, Copy, PartialEq, Eq, PartialOrd, Ord)]
pub enum Risk {
    Informational,
    LocalContent,
    SystemSetting,
    DeviceControl,
}

/// The complete set of operations the DAYMATE core understands.
///
/// This enum is intentionally closed. Adding a new capability requires a code
/// change, a policy rule and tests; natural-language input cannot invent one.
#[derive(Debug, Clone, PartialEq, Eq)]
pub enum Action {
    OpenApp {
        package: String,
    },
    SetVolume {
        stream: AudioStream,
        level: u8,
    },
    ToggleWifi {
        enabled: bool,
    },
    CreateNote {
        title: String,
        body: String,
    },
    SetReminder {
        label: String,
        minutes_from_now: u32,
    },
    Speak {
        text: String,
    },
}

impl Action {
    /// Stable machine identifier used by policy rules and audit events.
    pub fn kind(&self) -> &'static str {
        match self {
            Self::OpenApp { .. } => "open_app",
            Self::SetVolume { .. } => "set_volume",
            Self::ToggleWifi { .. } => "toggle_wifi",
            Self::CreateNote { .. } => "create_note",
            Self::SetReminder { .. } => "set_reminder",
            Self::Speak { .. } => "speak",
        }
    }

    pub fn risk(&self) -> Risk {
        match self {
            Self::Speak { .. } => Risk::Informational,
            Self::OpenApp { .. } | Self::CreateNote { .. } | Self::SetReminder { .. } => {
                Risk::LocalContent
            }
            Self::SetVolume { .. } => Risk::SystemSetting,
            Self::ToggleWifi { .. } => Risk::DeviceControl,
        }
    }

    pub fn validate(&self) -> Result<()> {
        match self {
            Self::OpenApp { package } => validate_package(package),
            Self::SetVolume { level, .. } => {
                if *level > 100 {
                    return Err(invalid_parameter(
                        self.kind(),
                        "level",
                        "must be between 0 and 100",
                    ));
                }
                Ok(())
            }
            Self::ToggleWifi { .. } => Ok(()),
            Self::CreateNote { title, body } => {
                validate_text(self.kind(), "title", title, MAX_TITLE)?;
                validate_text(self.kind(), "body", body, MAX_TEXT)
            }
            Self::SetReminder {
                label,
                minutes_from_now,
            } => {
                validate_text(self.kind(), "label", label, MAX_TITLE)?;
                if !(1..=MAX_REMINDER_MINUTES).contains(minutes_from_now) {
                    return Err(invalid_parameter(
                        self.kind(),
                        "minutes_from_now",
                        "must be between 1 and 1440",
                    ));
                }
                Ok(())
            }
            Self::Speak { text } => validate_text(self.kind(), "text", text, MAX_TEXT),
        }
    }
}

/// A validated request to evaluate one typed action.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct ActionRequest {
    pub id: String,
    pub action: Action,
    pub requester: Requester,
    pub confirmation_id: Option<String>,
}

impl ActionRequest {
    pub fn new(id: impl Into<String>, action: Action, requester: Requester) -> Result<Self> {
        let id = id.into();
        validate_token(&id, MAX_REQUEST_ID)
            .map_err(|reason| CoreError::InvalidRequestId { reason })?;
        action.validate()?;
        Ok(Self {
            id,
            action,
            requester,
            confirmation_id: None,
        })
    }

    /// Attach an identifier issued by a confirmation UI.
    ///
    /// This is not a secret or credential and is never used for
    /// authentication. It only links a user confirmation to this request.
    pub fn with_confirmation_id(mut self, id: impl Into<String>) -> Result<Self> {
        let id = id.into();
        validate_token(&id, MAX_CONFIRMATION_ID)
            .map_err(|reason| CoreError::InvalidConfirmationId { reason })?;
        self.confirmation_id = Some(id);
        Ok(self)
    }
}

fn invalid_parameter(action_id: &str, parameter: &str, reason: &str) -> CoreError {
    CoreError::InvalidParameter {
        action_id: action_id.to_string(),
        parameter: parameter.to_string(),
        reason: reason.to_string(),
    }
}

fn validate_text(action_id: &str, parameter: &str, value: &str, max_chars: usize) -> Result<()> {
    if value.is_empty() {
        return Err(invalid_parameter(action_id, parameter, "must not be empty"));
    }
    if value.chars().count() > max_chars {
        return Err(invalid_parameter(
            action_id,
            parameter,
            "contains too many characters",
        ));
    }
    if value.chars().any(char::is_control) {
        return Err(invalid_parameter(
            action_id,
            parameter,
            "must not contain control characters",
        ));
    }
    Ok(())
}

fn validate_package(package: &str) -> Result<()> {
    if package.is_empty() || package.len() > MAX_PACKAGE {
        return Err(invalid_parameter(
            "open_app",
            "package",
            "must be between 1 and 150 bytes",
        ));
    }

    let segments: Vec<&str> = package.split('.').collect();
    if segments.len() < 2 {
        return Err(invalid_parameter(
            "open_app",
            "package",
            "must contain at least two segments",
        ));
    }

    for segment in segments {
        let mut chars = segment.chars();
        let starts_with_letter = matches!(chars.next(), Some(c) if c.is_ascii_alphabetic());
        if !starts_with_letter || !chars.all(|c| c.is_ascii_alphanumeric() || c == '_') {
            return Err(invalid_parameter(
                "open_app",
                "package",
                "must use Java package naming characters",
            ));
        }
    }
    Ok(())
}

fn validate_token(value: &str, max_chars: usize) -> std::result::Result<(), String> {
    if value.is_empty() {
        return Err("must not be empty".to_string());
    }
    if value.chars().count() > max_chars {
        return Err("contains too many characters".to_string());
    }
    if !value
        .chars()
        .all(|c| c.is_ascii_alphanumeric() || matches!(c, ':' | '_' | '-' | '.'))
    {
        return Err("contains unsupported characters".to_string());
    }
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn requester_round_trips_through_policy_names() {
        for requester in [
            Requester::Voice,
            Requester::Accessibility,
            Requester::System,
        ] {
            assert_eq!(Requester::parse(requester.as_str()), Some(requester));
        }
        assert_eq!(Requester::parse("unknown"), None);
    }

    #[test]
    fn audio_stream_round_trips_through_policy_names() {
        for stream in [
            AudioStream::Media,
            AudioStream::Alarm,
            AudioStream::Notification,
            AudioStream::Voice,
        ] {
            assert_eq!(AudioStream::parse(stream.as_str()), Some(stream));
        }
        assert_eq!(AudioStream::parse("ring"), None);
    }

    #[test]
    fn package_validation_accepts_android_style_names() {
        let action = Action::OpenApp {
            package: "com.example.daymate.notes".to_string(),
        };
        assert!(action.validate().is_ok());
    }

    #[test]
    fn package_validation_rejects_shell_like_input() {
        let action = Action::OpenApp {
            package: "com.example; rm -rf /".to_string(),
        };
        assert!(matches!(
            action.validate(),
            Err(CoreError::InvalidParameter { .. })
        ));
    }

    #[test]
    fn text_validation_rejects_control_characters() {
        let action = Action::Speak {
            text: "hello\nworld".to_string(),
        };
        assert!(matches!(
            action.validate(),
            Err(CoreError::InvalidParameter { .. })
        ));
    }

    #[test]
    fn confirmation_id_is_not_a_credential() {
        let request = ActionRequest::new(
            "req-1",
            Action::Speak {
                text: "hello".to_string(),
            },
            Requester::System,
        )
        .unwrap()
        .with_confirmation_id("confirm:req-1:toggle_wifi")
        .unwrap();
        assert_eq!(
            request.confirmation_id.as_deref(),
            Some("confirm:req-1:toggle_wifi")
        );
    }
}
