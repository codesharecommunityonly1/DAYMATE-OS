# Security and privacy

Current code provides testable policy objects only:

- `PrivacyBudget.PHASE_1`: local-only processing, no audio retention, zero
  transcript retention;
- `AuditLog`: bounded non-secret action decision events;
- `SecretRedactor`: defensive log redaction helper.

This directory contains no keys, certificates, keystore entries or SELinux
policy. Signing material and platform security changes require explicit
approval and must be implemented inside the authorized AOSP source tree.
