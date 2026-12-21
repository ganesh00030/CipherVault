# CipherVault — Zero-Knowledge Encrypted Notes & Vault (Android)

CipherVault is a futuristic, dark-mode Encrypted Notes & Vault Android application built with **Kotlin**, **Jetpack Compose**, **Room**, and **javax.crypto (AES-256-GCM + PBKDF2-SHA256)**.

## Architecture Split
- **GitHub:** Hosts source code and CI/CD config only (zero notes data, zero secrets, zero keystores).
- **Google Drive (`drive.file` scope):** Optional encrypted cloud sync storing a single ciphertext envelope (`CipherVault/ciphervault_notes_backup.enc.json`).
- **Local Device:** Offline-first Room SQLite database storing encrypted ciphertexts + manual `.enc.json` export/import via Android Storage Access Framework (no broad storage permissions).

## Security Specifications
- **Cipher:** `AES-256-GCM` with 128-bit authentication tag and unique random **12-byte IV** per encrypted payload.
- **KDF:** `PBKDF2WithHmacSHA256` with **120,000 iterations** and random **16-byte salt**.
- **Two-Tier Locking:**
  1. **App-Level Master Vault Lock** with configurable inactivity auto-lock (`1 min`, `5 min`, `15 min`, `Immediate on background`).
  2. **Individual Note Lock** (`Vault Key Lock` re-auth or `Dedicated PIN` encrypted with its own salt & key).
- **Biometric Unlock:** AndroidX `BiometricPrompt` with Android Keystore key wrapping and clean Master Password fallback.
- **Privacy Shield:** `FLAG_SECURE` screenshot blocking + blur overlay when paused or backgrounded.
- **Zero Plaintext Secrets:** Raw master passwords, per-note PINs, and Google Drive OAuth2 tokens are held **in memory only** and purged on lock/timeout.

## Local Setup
1. Clone the repository.
2. Copy `.env.example` to `.env` and populate `GOOGLE_DRIVE_CLIENT_ID` if configuring Google Drive OAuth2.
3. Open in Android Studio and run on a device/emulator (`minSdk 24`).
   > Do **not** commit `.env`, `*.enc.json`, `*.jks`, or `*.keystore` files — all are excluded in `.gitignore`.

## Backup & Restore
- **Export:** *Security & Sync → Export* saves a timestamped `ciphervault_backup_YYYY-MM-DD.enc.json` envelope containing only encrypted note ciphertexts, IVs, salts, category metadata, and a SHA-256 checksum.
- **Import / Restore:** *Security & Sync → Import* inspects the file, verifies the SHA-256 checksum, note count, salt match, and timestamp, then offers:
  - **Merge:** Adds new notes and retains the newest `updatedAt` version without deleting existing notes.
  - **Replace:** Overwrites the local vault after Master Password verification.
