## 📥 Download
[**Download Privacy Vault (APK)**](https://github.com/mayanksoni27/PrivacyVaultApp/releases/download/v1.1/app-debug.apk)

**How to install:** Download the APK, allow "Install unknown apps" on your phone, then install it.

# Privacy Vault (Android, Kotlin + Jetpack Compose)

Encrypted vault for photos, videos, documents, contacts and notes.

## Build
* **GitHub:** push to `main` → Actions runs `.github/workflows/build_apk.yml` → download **app-debug** from the run's *Artifacts*.
* **Local:** open in Android Studio (Koala+ / JDK 17) and Run, or `./gradlew assembleDebug`
  → `app/build/outputs/apk/debug/app-debug.apk`.

## Architecture
`data/` (Room, crypto, repository) · `domain/` (models) · `security/` (session, biometrics, intruder camera, shake) ·
`ui/` (Compose screens + ViewModels, one package per feature) · `di/` (hand-written container, no Hilt).

## Security notes
* Files: AndroidX `EncryptedFile` (AES-256-GCM). Names / notes / phone numbers in Room: AES-256-GCM with a Keystore key.
  The SQLite file itself is not SQLCipher-encrypted; its sensitive columns are.
* PINs: salted PBKDF2-HMAC-SHA256 inside `EncryptedSharedPreferences`.
* Videos are decrypted to a private cache temp file for playback and wiped on lock / app start.
* `FLAG_SECURE` blocks screenshots, screen recording and recents thumbnails.
* The 30-day Bin purge runs each time the vault is unlocked (no background worker).
* Deleting originals after import works where the source app allows it; on Android 11+ the system asks for confirmation.
