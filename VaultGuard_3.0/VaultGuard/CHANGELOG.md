# Changelog

## [2.0.0] — Pitch build

### Added
- Redesigned Swing desktop interface with a dark navigation sidebar, dashboard metric cards, refined table styling, and improved dialogs.
- Live password-strength indicator in the credential form.
- Security report grouping weak, medium, and strong passwords.
- Encrypted SQLite snapshot backup (`.vgb`) using `VACUUM INTO`.
- Alternative terminal interface with create/unlock, CRUD, search, password generation, security report, backup, and lock workflows.
- VS Code launch and task configurations for both desktop and console entry points.
- Pitch script, defense Q&A, and an updated demo checklist.
- Unit tests for password-strength assessment and encrypted backup recovery.

### Improved
- Wiped temporary key, plaintext, nonce, and payload byte arrays in service and cryptography paths where practical.
- Strengthened cleanup in credential serialization and repository read paths.
- Documented the limits of heuristic password scoring and backup-file handling.
