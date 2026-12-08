# VaultGuard

VaultGuard is a local desktop password manager built with Java 21, JavaFX, SQLite, and AES-GCM. Account records are encrypted before they reach SQLite. The master password is used to derive a 256-bit key with PBKDF2-HMAC-SHA256 and is never stored.

> VaultGuard is a demonstration project, not an independently audited password manager. Do not use it as the sole store for critical credentials without a security review.

## Features

- First run creates a vault with a minimum 12-character master password; later starts require unlocking.
- Create, search, edit, delete, reveal, and copy encrypted password entries.
- Locally generated passwords use `SecureRandom`.
- Local strength estimates and duplicate detection; passwords are never sent to external services.
- Encrypted SQLite snapshot export and validated restore. Restore checks vault identity and authenticates each encrypted entry before changing the active database.
- Locking closes the in-memory vault session.
- Console launcher remains available through `run-console.bat` or Maven.

## Requirements and launch (Windows)

Install a 64-bit JDK 21 and Maven 3.9+, then open a terminal in the `VaultGuard` directory:

```powershell
mvn clean verify
mvn clean javafx:run
```

Or double-click `run.bat`. It checks Java and Maven, runs verification, and starts the JavaFX app. `mvn clean package` builds a JAR, but the shaded JAR is not a portable JavaFX distribution: JavaFX native runtime libraries are platform-specific. Use `mvn javafx:run` on the target machine.

## Storage and security

The vault is stored at `%USERPROFILE%\.vaultguard\vault.db` on Windows (or `~/.vaultguard/vault.db` elsewhere). Password payloads are encrypted with AES-256-GCM using independent random 96-bit nonces and 128-bit tags. The key is derived with PBKDF2-HMAC-SHA256 (600,000 iterations) and a per-vault random salt. Backups are SQLite snapshots whose credential payloads remain encrypted; protect the backup file as sensitive data.

Strength is a local heuristic, not a breach-list check. Clipboard password copies are cleared after 30 seconds only if the clipboard still contains the copied value. A lost master password cannot be recovered.

## Project layout

```text
VaultGuard/
├── pom.xml
├── run.bat
├── run-console.bat
├── src/main/java/kz/kaznaru/vaultguard/{app,crypto,db,model,service,ui,util}/
├── src/main/resources/
├── src/test/java/
└── docs/
```

See [Architecture](docs/ARCHITECTURE.md), [Security](docs/SECURITY.md), [Database](docs/DATABASE.md), [demo checklist](docs/DEMO_CHECKLIST.md), and [pitch](docs/PITCH.md).
