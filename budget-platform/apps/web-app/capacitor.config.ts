import type { CapacitorConfig } from '@capacitor/cli'

const config: CapacitorConfig = {
  appId: 'com.moneymind.app',
  appName: 'MoneyMind',
  // The Vite production build output that gets bundled into the native app.
  webDir: 'dist',
  server: {
    androidScheme: 'https',
    // DEV ONLY: lets the WebView reach an http:// backend (e.g. your LAN IP or the
    // Android emulator's 10.0.2.2). Remove for a release build that talks to an https API.
    cleartext: true,
  },
  android: {
    // Allow http during development; tighten for release.
    allowMixedContent: true,
  },
}

export default config
