//! DAYMATE OS core contracts.
//!
//! This crate is intentionally platform-independent and dependency-free so it
//! can be tested on the current Windows host. It is not an operating system,
//! an Android app or a launcher. It defines the small, auditable foundation
//! that a later AOSP-integrated DAYMATE service will use:
//!
//! - closed set of typed actions with strict validation;
//! - allow-list policy evaluation with confirmation and timeout rules;
//! - dependency-free JSON policy configuration;
//! - privacy-preserving audit events;
//! - a facade that evaluates and records decisions without executing actions.

pub mod action;
pub mod audit;
pub mod config;
pub mod error;
pub mod policy;
pub mod service;

pub use action::{Action, ActionRequest, AudioStream, Requester, Risk};
pub use audit::{AuditEvent, AuditLog, DecisionKind};
pub use config::{default_policy_json, PolicyConfig};
pub use error::{CoreError, Result};
pub use policy::{
    ConfirmationClock, ConfirmationLedger, ConfirmationRecord, Decision, PolicyEngine, PolicyRule,
};
pub use service::CoreService;
