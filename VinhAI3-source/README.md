# VinhAI 3.0
Android app source (Kotlin + Jetpack Compose). UI follows the supplied 8-screen reference collage; registration is omitted and admin login is retained.

## Demo login
- Username: `admin`
- Password: `admin123`

## Build
Open in Android Studio, or run `gradle assembleDebug` with Gradle 8.9 and JDK 17.
APK output: `app/build/outputs/apk/debug/app-debug.apk`

## Important
This is a UI/source starter. Chat send currently updates the local conversation preview; connect an API client before expecting live AI responses. API credentials are stored in app SharedPreferences in this starter and should be moved to encrypted storage before production use.
