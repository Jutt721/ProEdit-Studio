# ProEdit Studio — release gate checklist

## Current audit result

**Status: NOT READY FOR PUBLICATION.** The supplied archive contains source code, not a tested release package. The following release gates remain open:

- [ ] Restore the missing Gradle wrapper files (`gradlew`, `gradlew.bat`, and `gradle/wrapper/gradle-wrapper.jar`) using a trusted Gradle installation matching the configured Gradle 9.3.1 distribution.
- [ ] Sync and compile the project successfully with Android Studio and the required Android SDK/build tools.
- [ ] Run unit tests and instrumentation tests; then install the debug build on physical Android devices.
- [ ] Test photo import/save, beauty tools, local filters, AI effects, video import/trim/export, audio, Shorts templates, Free AI screens, and app navigation.
- [ ] Test offline behavior, denied photo access, low storage, large media, interrupted exports, slow networks, AI quota errors, and app background/foreground transitions.
- [ ] Verify Firebase project ownership and package name (`com.proeditstudio.editor`). Replace `google-services.json` if this is not the publisher's Firebase project.
- [ ] Verify App Check configuration in Firebase Console and test both debug and release variants. Do not distribute a debug token or debug build.
- [ ] Verify the Firebase AI Logic provider, model availability, Blaze billing, quotas, spending alerts, and expected per-image cost. Nano Banana image generation/editing is not a guaranteed free feature.
- [ ] Verify Hugging Face model IDs and current provider terms/rate limits. Explain clearly that the user must provide their own token and may incur limits or charges.
- [ ] Create an upload keystore, securely back it up, configure signing credentials outside source control, and generate a signed AAB.
- [ ] Test the signed release build on supported devices before uploading it to Google Play internal testing.
- [ ] Prepare a public privacy policy and complete Google Play Data safety, content rating, target audience, ads declaration, and store listing accurately.
- [ ] Review third-party asset/font/model licenses and add required notices.

## Security notes

- `google-services.json` contains Firebase client configuration. It is not a substitute for server-side secrets. Restrict associated API keys to the APIs and Android app identity that actually need them.
- Never bundle private Gemini, Hugging Face, or other provider secrets in the app. A user-entered Hugging Face token is stored in app-private preferences, but the app should still explain token permissions and allow removal.
- Keep keystores, passwords, debug tokens, and local `.env` files out of Git and public ZIPs.

## AI feature labels

Use accurate labels in the UI/store listing:

- **Free on-device:** local processing that runs without cloud calls, subject to device performance/storage.
- **Cloud AI:** requires internet and is subject to provider quotas, availability, terms, and possibly billing.
- **Bring your own token:** requires the user to obtain and configure a provider token; it is not an app-provided unlimited free service.

Do not advertise the entire app or every AI generation/editing feature as “100% free” or “unlimited”.
