# VinhAI 3.0

Android app project rebuilt independently because the original VinhAI 2.0 source code was not provided.

## Features
- Local chat history stored on the device.
- Create a new conversation, reopen old conversations, and clear chat history.
- Configure an OpenAI-compatible Chat Completions endpoint, model, and API key in Settings.
- Vietnamese assistant instructions; the AI is instructed to be transparent when uncertain.

## Build on GitHub Actions (phone-friendly)
1. Upload the **contents of this ZIP** to the root of the GitHub repository (not inside another folder).
2. Ensure `.github/workflows/build.yml` exists at the repository root.
3. Open the repository's **Actions** tab.
4. Select **Build VinhAI 3.0 APK** and tap **Run workflow**, or push a commit to `main`.
5. When the run succeeds, open it and download `VinhAI3-debug-apk` under Artifacts.

The workflow uses the Android SDK preinstalled on GitHub's Ubuntu runner, installs API 35/build tools, and builds with Gradle 8.9. If the runner image changes, inspect the SDK verification step logs.

## AI setup
Open the app > gear icon and enter the API endpoint, model name, and API key from an AI provider that supports the OpenAI Chat Completions format. Internet access and a valid provider key are required for live AI answers.

## Important
- No AI can guarantee a correct answer to every possible question.
- The API key is stored locally in the app's private preferences. Do not share screenshots containing it.
- This is a clean independent rebuild, not a binary patch of VinhAI 2.0; without its source code, exact original UI and behavior cannot be guaranteed.
