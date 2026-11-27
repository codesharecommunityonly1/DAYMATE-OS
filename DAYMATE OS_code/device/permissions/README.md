# Permission declarations

No runtime permission grants, signature permissions or SELinux policy are
implemented here. That would require an authorized AOSP checkout and a real
platform build.

`daymate/core` uses a typed allow-list and explicit capability checks, while
`security/PrivacyBudget.kt` records the Phase 1 privacy posture. Future
platform work must map those checks to Android permissions and SELinux domains
without weakening the baseline. Microphone, notification-read and storage
access must remain user-visible and revocable.
