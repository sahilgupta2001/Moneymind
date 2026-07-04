# MoneyMind — Native Mobile App (Capacitor)

The web app is wrapped with [Capacitor](https://capacitorjs.com) so it can be built as a real
Android (and later iOS) app. The **same React codebase** runs in the browser and inside the
native WebView — `src/mobile.ts` adds native-only touches (status bar, Android back button) and
no-ops on the web.

## What's already set up

- `@capacitor/core`, `@capacitor/cli`, `@capacitor/android`, `@capacitor/app`, `@capacitor/status-bar`
- `capacitor.config.ts` — appId `com.moneymind.app`, `webDir: dist`, dev cleartext enabled
- `.env.mobile` — the **absolute** API URL baked into the native build (the WebView can't use the
  Vite dev proxy)
- `android/` — the generated native Android project (web assets already synced)
- Backend CORS (local profile) allows the Capacitor origins (`https://localhost`,
  `capacitor://localhost`, `http://10.0.2.2:*`)

## Prerequisites to actually build/run the app

These are **not** installed in this dev container — install them on a machine with a GUI:

- **Android Studio** (bundles the Android SDK, platform-tools, and an emulator) — required
- **JDK 17+** (already present here: JDK 21)
- For iOS later: a **Mac with Xcode** (cannot be built on Linux)

Set `ANDROID_HOME` to the SDK path (Android Studio → SDK Manager shows it), e.g.
`export ANDROID_HOME=$HOME/Android/Sdk`.

## Point the app at your backend

Edit `.env.mobile` → `VITE_API_URL`:

| Where you run the app | Use this URL |
|---|---|
| Android **emulator** | `http://10.0.2.2:8080/api` (default — `10.0.2.2` = host's localhost) |
| Physical **device** (same Wi‑Fi) | `http://<your-computer-LAN-IP>:8080/api` |
| Deployed backend | `https://api.yourdomain.com/api` |

Make sure the backend is running and reachable from the phone (`mvn spring-boot:run -Dspring-boot.run.profiles=local`).

## ✅ Verified build (this machine)

The Android SDK is installed at `~/Android/Sdk` and the debug APK **builds successfully**:

```bash
export ANDROID_HOME=$HOME/Android/Sdk
export JAVA_HOME=/snap/android-studio/232/jbr   # Android Studio's bundled JDK 21
cd apps/web-app && npm run mobile:sync          # rebuild web + copy into android/
cd android && ./gradlew assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk   (~4 MB)
```

Installed SDK packages: `platform-tools`, `platforms;android-36`, `build-tools;36.0.0`.
`android/local.properties` points at the SDK (machine-specific, not committed).

### Install / run the APK

```bash
# On a physical phone (enable Developer options → USB debugging, plug in USB):
~/Android/Sdk/platform-tools/adb install -r \
  apps/web-app/android/app/build/outputs/apk/debug/app-debug.apk

# …or just copy app-debug.apk to the phone and tap it (allow "install unknown apps").
```

For an emulator instead of a device, install an image + AVD:
```bash
~/Android/Sdk/cmdline-tools/latest/bin/sdkmanager "emulator" "system-images;android-36;google_apis;x86_64"
~/Android/Sdk/cmdline-tools/latest/bin/avdmanager create avd -n moneymind -k "system-images;android-36;google_apis;x86_64"
~/Android/Sdk/emulator/emulator -avd moneymind   # then adb install the APK
```

> Remember: the app talks to `VITE_API_URL` from `.env.mobile` (default `http://10.0.2.2:8080/api`,
> the emulator's route to your host). For a physical device, set it to your computer's LAN IP and
> rebuild with `npm run mobile:sync`. The backend must be running (`local` profile).

## Build & run (reference)

```bash
cd apps/web-app

# 1. Build the web bundle (mobile mode) and copy it into the native project
npm run mobile:sync          # = build:mobile + cap sync

# 2a. Open in Android Studio, then press Run ▶ (emulator or USB device)
npm run mobile:open:android

# 2b. …or build an APK from the command line (needs ANDROID_HOME set)
cd android
./gradlew assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk  (install with: adb install -r <that path>)
```

Re-run `npm run mobile:sync` whenever you change the web code, then Run again.

## Release build (later)

1. In `capacitor.config.ts` remove `server.cleartext` / `android.allowMixedContent` and remove
   `android:usesCleartextTraffic="true"` from `AndroidManifest.xml` (talk to an **https** API).
2. Set `.env.mobile` `VITE_API_URL` to the production https endpoint.
3. Generate a signing keystore and configure `android/app/build.gradle` `signingConfigs`, then
   `./gradlew assembleRelease` (or `bundleRelease` for a Play Store `.aab`).
4. App icons/splash: drop a 1024×1024 logo and run `npx @capacitor/assets generate`.

## iOS (future)

On a Mac: `npm i -D @capacitor/ios && npx cap add ios && npx cap open ios`, then build in Xcode.
