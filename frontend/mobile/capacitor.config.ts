import type { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  appId: 'com.farmalink.app',
  appName: 'FarmaLink',
  // Reutiliza el build de la web
  webDir: '../web/dist',
  server: {
    // Origen http://localhost en Android => permite llamar a APIs http:// (desarrollo)
    // sin bloqueo por contenido mixto. En producción usa HTTPS y cambia a 'https'.
    androidScheme: 'http',
    cleartext: true
  },
  android: {
    allowMixedContent: true
  },
  plugins: {
    SplashScreen: { launchShowDuration: 800, backgroundColor: '#ffffff' },
    StatusBar: { style: 'DARK', backgroundColor: '#ffffff', overlaysWebView: false }
  }
};

export default config;
