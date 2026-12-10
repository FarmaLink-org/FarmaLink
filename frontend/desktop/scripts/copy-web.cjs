// Copia el build de la web (../web/dist) a ./web-dist para empaquetarlo con Electron.
const fs = require('fs');
const path = require('path');
const src = path.resolve(__dirname, '../../web/dist');
const dest = path.resolve(__dirname, '../web-dist');
if (!fs.existsSync(path.join(src, 'index.html'))) {
  console.error('No existe ../web/dist/index.html. Ejecuta primero: npm --prefix ../web run build');
  process.exit(1);
}
fs.rmSync(dest, { recursive: true, force: true });
fs.cpSync(src, dest, { recursive: true });
console.log('web-dist actualizado desde', src);
