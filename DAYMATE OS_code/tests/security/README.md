# Security tests

Locally executed security-policy checks cover permission decisions, package signature policy, privacy retention, SELinux state guardrails and verified-boot acceptance through `tools/verify_system.py`.

Not executed: SELinux policy compilation, permission enforcement on Android, APK signature verification against real packages, keystore, CTS security tests and verified boot. See `../../documentation/SECURITY_REPORT.md`.
