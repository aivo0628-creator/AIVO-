# Phase 19 — Database, Backup and Synchronization

## Implemented in this checkpoint

- Added a versioned AIVO backup file format with an authenticated AES-256-GCM payload.
- Backup encryption keys are derived from a user-selected 12–128 character passphrase using PBKDF2-HMAC-SHA256 (310,000 iterations), a random 16-byte salt, and a random 12-byte GCM IV. Header fields are authenticated as AAD.
- Added strict file/payload size bounds, format-version validation, and tamper/wrong-passphrase rejection.
- Added SAF-based export and import UI. The user chooses the destination/source file and must confirm restore before local data is replaced.
- Current backup bundle includes encrypted reminder/to-do records and language/persona/theme plus reminder/messaging notification preferences.
- Restore cancels old reminder alarms, restores encrypted reminders, reschedules pending reminders, and restores selected preferences.
- Device-specific app lock, PC pairing, chat history, video projects/media, health data, account tokens, and audit log are deliberately excluded and left unchanged.
- Added JVM tests for AES-GCM round-trip, wrong passphrase, ciphertext tampering, invalid headers, and backup schema validation.

**CI evidence:** Android debug build and JVM tests passed in GitHub Actions run `48240486125`; artifact `aivo-android-debug` ID `16252504790` (12,377,373 bytes). Emulator/device SAF export/restore tests were skipped.

## Remaining work

- Run Android CI and test backup export/import using SAF on real devices, including wrong passphrase, corrupt file, low storage, and interrupted writes.
- Expand the bundle to include account-scoped encrypted conversations, profiles, task history, and project metadata with portable media references.
- Add a unified AivoDatabase repository layer and transactional restore/rollback so partial restore cannot leave inconsistent data.
- Add optional cloud sync only after authenticated server storage, conflict resolution, and user-controlled sync categories are configured.
- Add retention/version history and a restore preview before replacing data.

**Status: PARTIALLY COMPLETED.** Password-encrypted local backup/restore for reminders and selected preferences is implemented. A unified database, full-data backup, cloud synchronization, and conflict resolution remain.