# VinhAI 3.0

Android project rebuilt independently because original APK source code was not supplied.

## Features
- Registration and login with local persistent accounts.
- First launch requires setting a password for the fixed `admin` username (minimum 8 characters). There is no hard-coded shared admin password.
- Login session is remembered after closing/reopening the app; logout is available from the top-right menu.
- Each account has its own locally saved conversation history.
- Only the `admin` account sees Admin settings and can edit API endpoint, model, and API key.
- Passwords are stored as salted PBKDF2-HMAC-SHA256 hashes, not plaintext.

## Build
Open this folder in Android Studio, or push to GitHub and run the `Build VinhAI 3.0 APK` workflow. The workflow installs Android SDK using `android-actions/setup-android@v3` and uploads `VinhAI3-debug-apk`.

## Important security notes
- Accounts and the admin role are local to this app installation/device. This is not server-side authentication and should not be treated as a secure multi-device admin system.
- API key is stored in app-private local preferences. For a production service, keep provider API keys on a backend, not in a distributable APK.
- Admin password is created by the device owner on first launch; choose a unique password and do not share it.
- AI responses can be wrong; the app cannot guarantee an answer to every question.
