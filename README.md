# TANU AI — Android project and GitHub APK build

This repository contains a **native Android** application written in Kotlin with Jetpack Compose. It is not a WebView app.

## Project compatibility detected

| Component | Project setting |
|---|---|
| Application modules | `:app` (one module detected) |
| Language / UI | Kotlin / Jetpack Compose |
| JDK | 17 |
| Gradle | 8.9 (GitHub Actions setup) |
| Android Gradle Plugin | 8.7.3 |
| Kotlin plugin | 2.0.21 |
| compileSdk / targetSdk | 35 / 35 |
| minSdk | 26 |
| Application ID / namespace | `com.tanu.ai` |
| Version | `1` / `1.0` |

The existing source files, package, application ID, version, manifest permissions and app UI were retained.

## Build APK on GitHub

1. Create a new empty GitHub repository.
2. Extract this ZIP. Upload the **contents of the `TANU-AI` folder** to the repository root, including the hidden `.github` folder.
3. Commit to `main` or `master`.
4. Open **Actions → Android APK Build**. Pushes to either branch start a build automatically. You can also choose **Run workflow**.
5. When the run succeeds, open it and download the `android-apks-<run number>` artifact.
6. Extract the artifact ZIP. It contains the APK files found under module build output folders.

The workflow discovers Gradle projects and Debug/Release assemble tasks instead of assuming that every project has only an `app` module. It fails if no APK is generated.

## Signing behavior

- Debug APKs use Android's normal debug signing.
- On GitHub Actions, a throwaway CI keystore is generated during the run. Its alias is `mr-tk-auto-build`, with certificate subject `CN=Mr TK`. The generated file and random passwords stay on the temporary runner and are not committed or uploaded as artifacts.
- Release signing enables V1, V2 and V3 schemes with the detected AGP signing DSL.
- This CI key is **not** a permanent personal release key. An APK signed by it cannot be updated in place with an APK signed by a different key. Keep your personal release keystore safe and use it consistently for your real published app.
- A local Release build without the CI environment variables is configured without this CI signing key; AGP can produce an unsigned release APK when the project/build variant supports it. You may then sign it with your own trusted signing process.

## Gradle Wrapper note

The supplied ZIP did not contain `gradle-wrapper.jar`; its `gradlew` files were lightweight launchers, not a complete standard Gradle Wrapper. This repair does not fabricate a wrapper JAR. GitHub Actions installs Gradle 8.9 and invokes it directly, so no wrapper download is needed for the automated build. For local builds, install Gradle 8.9+ or generate a standard wrapper from a trusted Gradle installation.

## Current app functionality and limitations

The project currently includes a chat UI, Gemini and Groq API selection, local API-key settings, Bangla speech recognition input, and TextToSpeech initialization. This audit did not add Room-based chat persistence, encrypted API-key storage, streaming, a complete live voice conversation, or Android device-action execution. API keys are currently stored in SharedPreferences and are not encrypted; do not treat that storage as secure.

The API model IDs are configurable in the app. Availability depends on the provider account and current provider model catalogue.

## Troubleshooting

- **Workflow not visible:** ensure `.github/workflows/android-build.yml` is committed at the repository root.
- **No workflow run:** push to `main` or `master`, or use Actions → Android APK Build → Run workflow.
- **SDK/license failure:** check that the Android SDK setup step completed and review the first Gradle error in the log.
- **Dependency resolution failure:** check network access and whether the Maven artifact/repository is available.
- **API request failure after installation:** verify the provider key and model ID in TANU AI Settings; build success does not validate API credentials.
- **No APK artifact:** inspect the failed assemble task. The workflow intentionally fails if it finds no APK.

## Validation status

The ZIP structure, Gradle configuration relationships, workflow content and source preservation were inspected. This execution environment did not have Gradle installed and could not run an Android SDK build; therefore the APK build and Kotlin compilation have **not** been independently verified here. GitHub Actions is the intended build validation environment.


## Troubleshooting: `Failed to find package 'tools'`

The workflow explicitly installs `platform-tools`, `platforms;android-35`, and
`build-tools;35.0.0`. It avoids the obsolete SDK `tools` package that caused
`setup-android` to fail in older workflow configuration. Push this updated
project and rerun the GitHub Actions workflow.


## Android SDK package installation

The workflow initializes Android command-line tools first, then installs `platform-tools`, `platforms;android-35`, and `build-tools;35.0.0` in a separate Bash step using individually quoted `sdkmanager --install` arguments. This avoids passing a multiline package list through the action's space-delimited `packages` input and protects package IDs containing semicolons. A successful SDK setup does not itself prove that Kotlin compilation or APK generation succeeds; those are validated by the later Gradle steps.


CI signing note: temporary release keystore is explicitly generated and loaded as JKS; the CI store and key passwords match. This is not a permanent personal release key.
