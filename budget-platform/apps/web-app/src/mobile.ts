import { Capacitor } from '@capacitor/core'

/**
 * Native-only setup for the Capacitor build. No-ops on the web (isNativePlatform() === false),
 * so the same bundle runs in the browser and inside the Android/iOS app. Plugins are imported
 * dynamically so they stay out of the web bundle.
 */
export async function initMobile(): Promise<void> {
  if (!Capacitor.isNativePlatform()) return

  // Status bar: light text on the brand navy.
  try {
    const { StatusBar, Style } = await import('@capacitor/status-bar')
    await StatusBar.setStyle({ style: Style.Dark })
    if (Capacitor.getPlatform() === 'android') {
      await StatusBar.setBackgroundColor({ color: '#16294a' })
    }
  } catch {
    /* status bar plugin unavailable — ignore */
  }

  // Android hardware back button: navigate back, or exit at the root.
  try {
    const { App } = await import('@capacitor/app')
    App.addListener('backButton', ({ canGoBack }) => {
      if (canGoBack) {
        window.history.back()
      } else {
        void App.exitApp()
      }
    })
  } catch {
    /* app plugin unavailable — ignore */
  }
}
