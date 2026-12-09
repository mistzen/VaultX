# VaultX — Android password manager

A mobile-first, local-only Android password manager starter project built with Kotlin and Jetpack Compose.

## Features
- Create a vault protected by a master password (minimum 12 characters).
- AES-256-GCM authenticated encryption for the complete vault.
- PBKDF2-HMAC-SHA256 key derivation with a random 16-byte salt and 310,000 iterations.
- Add, search, reveal, copy, and delete login records.
- Dark mobile interface.
- No network permission, account, analytics, or cloud sync.

## Open and run
1. Install Android Studio (a current stable version).
2. Open this `VaultX` folder.
3. Allow Gradle to sync. Use JDK 17.
4. Connect an Android device with USB debugging enabled, or create an emulator.
5. Press **Run**.

The project uses Android Gradle Plugin 8.7.3, Kotlin 2.0.21, compile SDK 35, and minimum Android 8.0 (API 26).

## Important security notes
- This is a learning/starter implementation, not an independently audited password manager.
- Your master password is not stored. If you forget it, the vault cannot be recovered.
- The vault is stored locally in the app's private internal storage. Uninstalling the app or clearing its data can permanently erase it. Make a secure backup only after a reviewed export/restore feature is added.
- The app does not currently use Android biometric APIs, clipboard auto-clear, password autofill, encrypted backups, or cloud sync.
- Passwords are briefly present in app memory while the vault is unlocked. Lock the app when finished.
- For real-world use, have the cryptography and app lifecycle reviewed before storing important credentials. Consider Android Keystore-backed key wrapping and a tested security library in a production release.

## Repository
Suggested GitHub repository name: `VaultX`
Suggested description: `A local-first Android password manager built with Kotlin, Jetpack Compose and AES-GCM encryption.`
