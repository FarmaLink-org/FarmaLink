const { contextBridge } = require('electron');

// Marca para que la web detecte que corre dentro de Electron (ver src/config/runtime.ts)
contextBridge.exposeInMainWorld('farmalinkDesktop', {
  isDesktop: true,
  platform: process.platform,
  version: process.versions.electron
});
