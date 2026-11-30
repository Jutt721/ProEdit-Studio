# ProEdit Studio — Android source project

This is a native Android project built with Kotlin, Jetpack Compose, Firebase AI Logic, and Media3.

## Important: release status

This source package has **not** been built, installed, or device-tested in this environment. It is not yet a signed APK/AAB and must not be treated as publish-ready. Read `PUBLISH_CHECKLIST.md` before distributing it.

## Open the project

1. Extract the complete ZIP into a folder.
2. Open the extracted project folder in a compatible version of Android Studio.
3. Install the Android SDK platform/build tools required by `app/build.gradle.kts` (compile SDK 36, including minor API level 1).
4. Sync Gradle and resolve any dependency/plugin compatibility prompts.
5. Build and install the **debug** variant on a real Android phone.
6. Test the workflows listed in `PUBLISH_CHECKLIST.md` before creating a release.

> The ZIP currently does not include `gradlew`, `gradlew.bat`, or `gradle/wrapper/gradle-wrapper.jar`. Restore a complete Gradle wrapper (matching the `distributionUrl` in `gradle/wrapper/gradle-wrapper.properties`) before command-line builds can be considered reproducible.

## Firebase and AI setup

- `app/google-services.json` is tied to the Firebase project currently configured for package `com.proeditstudio.editor`. Replace it with your own project's file if you do not control that Firebase project.
- A `recaptcha_site_key` resource is present at `app/src/main/res/values/firebase_applet_config.xml`; this confirms a key is configured in the source, but does not prove it belongs to a Firebase project you control or that its domains/package restrictions are correct.
- Confirm the Android app is registered in Firebase and that the App Check provider selected in Firebase Console matches the provider configured in `AppCheckInitializer.kt`.
- Register the release signing certificate fingerprint in Firebase App Check where required.
- The Gemini image editing/generation model `gemini-nano-banana-2.1` requires the Firebase Blaze pay-as-you-go plan. Set billing limits/alerts and test quotas before enabling it for users.
- The app's separate Hugging Face provider requires each user to supply their own token. Do not add a shared private token to the APK or source repository. Provider availability, rate limits, and free credits can change.
- Local/on-device filters and editing are separate from cloud AI and should be tested offline.

## Signing

Never publish a debug-signed build. Create and securely back up your own upload keystore, keep it outside version control, and configure `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` in the build environment. Do not send keystore passwords in chat or commit them to the repository.

## Privacy and store listing

Before public release, publish a privacy policy that accurately explains photo/video access, cloud AI uploads, third-party providers, user-supplied API tokens, retention, and deletion. Complete the applicable Google Play Data safety and content-rating forms. Do not claim all AI features are unlimited or free.
