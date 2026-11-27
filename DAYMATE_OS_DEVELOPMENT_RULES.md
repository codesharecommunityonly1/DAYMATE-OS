# DAYMATE OS — Permanent Development Rules and Permissions

These rules apply throughout the entire DAYMATE OS development project and take priority over convenience and speed.

## 1. Private keys, credentials and secrets — STRICT RULE

NEVER automatically generate, create, add, modify, configure, upload or register any of the following:

- Private keys
- SSH keys
- API keys
- Access tokens
- Authentication secrets
- Passwords
- Signing keys
- Keystores
- Certificates containing private keys
- Cloud credentials

If any of these are required:

1. Stop the relevant operation.
2. Explain why the credential is needed.
3. Explain where it will be stored and how it will be used.
4. Ask explicitly whether to add or generate it.
5. Wait for approval.

Never invent credentials or use placeholder secrets as real credentials. Never expose, print, upload or commit existing credentials. Do not read private `.env` files, private keys or credential stores unless explicitly authorized.

## 2. Wispr Flow integration

- Use Wispr Flow MCP when it is connected and relevant to the DAYMATE project.
- Use Wispr Flow desktop dictation for voice-based input where appropriate.
- Do not pretend that Wispr Flow MCP provides speech-recognition APIs or access to dictation history.
- If a separate MCP connection is required, explain the setup and request approval before changing configuration or authorizing access.
- Do not disconnect, modify or interfere with the existing Wispr Flow setup.

## 3. Online research and downloads

Permission is granted to search online and download necessary DAYMATE project resources into the project directory, subject to:

1. Research the requirement online first.
2. Prefer official websites, official repositories and trusted sources.
3. Check compatibility with the selected Android base and development environment.
4. Compare versions and avoid outdated or unnecessary dependencies.
5. Download necessary project files into the DAYMATE project directory.
6. Record source URL, version, purpose and checksum where available.
7. Avoid duplicate downloads.
8. Never download unrelated software or files.

Still ask before:

- installing system-wide software;
- executing downloaded installers or untrusted scripts;
- downloading exceptionally large files or consuming paid resources;
- downloading or installing anything merely because it might be useful.

## 4. Protect other work

DAYMATE OS is an isolated project.

- Work only inside the DAYMATE project directory.
- Do not modify other projects or repositories.
- Do not modify unrelated documents, downloads or personal files.
- Do not change global environment variables, global application settings or system configurations.
- Do not modify the Windows installation.
- Do not close other applications or interrupt other running tasks.
- Do not stop unrelated processes or services.
- Do not change global OpenCode configuration without approval.
- Do not overwrite existing files without first making a backup and obtaining approval.
- Never delete the original Android ISO.

If a task requires access outside the DAYMATE project directory, explain why and ask first.

## 5. Development and safety workflow

- Work in small, verifiable stages.
- Maintain documentation.
- Keep source code modular.
- Test every meaningful change.
- Maintain backups before risky operations.
- Explain build failures rather than hiding them.
- Never claim a build or test succeeded unless it actually did.
- Never claim a bootable ISO exists unless it has been generated and verified.
- Do not silently change the selected Android architecture or base.
- Do not start expensive or resource-intensive builds without checking available resources.

## Current status

- ISO inspection report: `DAYMATE_OS_ISO_AUDIT_REPORT.md`
- Original ISO: `android-x86_64-9.0-r2.iso`
- State: inspection complete; awaiting review and approval of the development plan.
- No OS modifications, major downloads, installs, credential generation, or VM changes are authorized yet.
