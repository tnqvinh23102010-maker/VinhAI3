# VinhAI 3.0 Android project

## Build APK on GitHub (phone or computer)
1. Create a GitHub repository and upload the **contents** of this folder (including the hidden `.github` folder).
2. Open the repository's **Actions** tab.
3. Select **Build VinhAI 3.0 APK** in the left sidebar.
4. Tap **Run workflow** and confirm.
5. When the run finishes successfully, open the run and download **VinhAI3-debug-apk** under Artifacts. Extract it to get `app-debug.apk`.

A push to the `main` branch also triggers a build.

## Features in this starter project
- Local conversation history, reopening chats, starting a new chat, and clearing all history.
- Configurable OpenAI-compatible Chat Completions endpoint, model, and API key.
- Vietnamese assistant prompt that asks the model to be clear and acknowledge uncertainty.

## Important
- This is a rebuilt starter app, not a binary patch of VinhAI 2.0. Without the original source, matching the old app's exact UI and internal features cannot be guaranteed.
- AI answers require internet access and a valid API key/provider endpoint. No model can guarantee a correct answer to every possible question.
- The API key is stored locally in app preferences. For a public production app, use a secure backend proxy instead of distributing personal API keys.
- The generated APK from this workflow is a debug APK, suitable for testing. A release APK should be signed with a private signing key before distribution.
