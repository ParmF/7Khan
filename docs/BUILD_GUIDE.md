# Android Build & Release Guide — Haft Khan: Rostam

## 1. Prerequisites
- Android Gradle Plugin 9.x, JDK 17 (or bundled Gradle JVM), Android SDK API 36 (`minSdk = 26`, `targetSdk = 36`).
- OpenGL ES 3.0 compatible Android device (`arm64-v8a` recommended).

## 2. Debug Build & Unit Tests
```bash
# Run JVM & Robolectric test suite (combat, 7 trials, save/load, profiler, localization)
./gradlew :app:testDebugUnitTest

# Build Debug APK
./gradlew :app:assembleDebug
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`

## 3. Release Keystore & AAB (Google Play)
1. Generate an upload keystore (do **not** commit `.jks` files to git):
   ```bash
   keytool -genkey -v -keystore my-upload-key.jks \
     -keyalg RSA -keysize 2048 -validity 10000 -alias upload
   ```
2. Export signing credentials as environment variables:
   ```bash
   export KEYSTORE_PATH="$(pwd)/my-upload-key.jks"
   export STORE_PASSWORD="<your-store-password>"
   export KEY_PASSWORD="<your-key-password>"
   ```
3. Build signed Android App Bundle (`.aab`):
   ```bash
   ./gradlew :app:bundleRelease
   ```
   Output AAB: `app/build/outputs/bundle/release/app-release.aab`

## 4. GitHub Actions Automated APK Releases
The workflow at `.github/workflows/android-release.yml` automatically runs unit tests, builds the APK, and publishes it to the repository's **GitHub Releases** page on every push to `main`/`master`, every `v*` tag push, or manual **Run workflow** dispatch.

- **Out-of-the-box**: Builds and publishes `HaftKhan-Rostam-<tag>-debug.apk` automatically with zero extra setup.
- **Optional Signed Release APK & AAB**: Add these repository secrets in **Settings → Secrets and variables → Actions** to also attach signed release builds (`-release.apk` and `-release.aab`):
  - `RELEASE_KEYSTORE_BASE64`: `base64 -w 0 my-upload-key.jks`
  - `STORE_PASSWORD`: your keystore password
  - `KEY_PASSWORD`: your key password

## 5. Unity 2022 LTS URP Export Checklist (Reference)
- Scripting Backend: **IL2CPP**
- Target Architectures: **ARM64** only (or ARMv7 + ARM64 if targeting legacy devices)
- Minimum API Level: **Android 8.0 (API 26)**
- Texture Compression: **ASTC**
- Build App Bundle (Google Play): **Enabled** + **Split Application Binary / Play Asset Delivery**
