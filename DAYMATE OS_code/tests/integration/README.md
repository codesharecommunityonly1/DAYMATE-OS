# Integration tests

Integration-level checks currently verify that independent modules agree on typed contracts: voice intent → planner → safety gate → typed action engine, and install plan → partition layout → boot configuration → recovery handoff.

Command:

```powershell
python "DAYMATE OS_code\tools\verify_system.py"
```

Android service, Binder, package-installer and SystemUI integration tests require an authorized AOSP checkout and device; they are not claimed as executed.
