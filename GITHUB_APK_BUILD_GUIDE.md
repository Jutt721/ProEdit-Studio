# Build ProEdit Studio APK using GitHub (mobile-friendly)

This package preserves the supplied app source. The only build addition is
`.github/workflows/android-apk.yml`, which asks GitHub Actions to build a
**debug APK** and publish it as a downloadable workflow artifact.

## Steps from an Android phone

1. Sign in to GitHub and create/open a repository.
2. Upload the **contents of this `proedit` folder** to the repository root
   (the `.github/workflows/android-apk.yml` file must remain in that exact path).
3. Open the repository's **Actions** tab.
4. Select **Build ProEdit Studio APK**.
5. Tap **Run workflow** (or wait for the first push build to finish).
6. Open the completed run, scroll to **Artifacts**, and download
   `ProEdit-Studio-debug-APK`.
7. Extract the downloaded artifact ZIP; it contains `app-debug.apk`.
8. Install it on your Android phone. Android may ask you to allow installs
   from the browser or file manager you used.

## Important

- This creates a **debug/test APK**, not a Play Store release.
- The temporary debug signing key is generated inside GitHub's runner and is
  not included in the source ZIP.
- A future debug build will have a different signing key, so it may not update
  an already-installed build. Uninstall the old test build first if Android
  reports a signature conflict (this removes that app's local data).
- Do not upload a private release keystore or passwords to a public repository.
- The workflow may reveal dependency, Android SDK, or source compilation errors.
  A successful workflow run is required before calling the APK build successful.
- No app source features, UI, or Kotlin files were intentionally changed.
