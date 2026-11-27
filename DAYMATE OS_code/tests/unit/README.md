# Unit tests

Unit-level behavioural checks for platform-neutral DAYMATE logic are executed by:

```powershell
python "DAYMATE OS_code\tools\verify_system.py"
```

The runner in `tests/system/src/main/kotlin/.../SystemTestRunner.kt` covers core models, settings navigation, launcher search, calculator, clock, calendar, media, app-store policy, boot config, installer states, graphics, security and voice safety. Android unit tests require an SDK and are not executable on this host.
