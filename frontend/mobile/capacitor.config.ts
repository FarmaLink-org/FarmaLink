import type { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  appId: 'com.farmalink.app',
  appName: 'FarmaLink',
  // Reutiliza el build de la web
  webDir: '../web/dist',
  server: {
    androidScheme: 'https',
    cleartext: false
  },
  android: {
    allowMixedContent: false
  },
  plugins: {
    SplashScreen: { launchShowDuration: 800, backgroundColor: '#ffffff' },
    StatusBar: { style: 'DARK', backgroundColor: '#ffffff', overlaysWebView: false }
  }
};

export default config;