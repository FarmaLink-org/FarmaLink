// Verifica VITE_API_BASE_URL antes de compilar la web para desktop o mobile.
//   node ../scripts/check-api-url.cjs desktop   -> avisa si falta (usa http://localhost:8080 por defecto)
//   node ../scripts/check-api-url.cjs mobile    -> exige una URL https (Capacitor Android bloquea http)
// Lee la variable del entorno o, si no está, de frontend/web/.env.production.local, .env.local y .env.
const fs = require('fs');
const path = require('path');

const target = process.argv[2] === 'mobile' ? 'mobile' : 'desktop';
const webDir = path.resolve(__dirname, '../web');

function fromFiles() {
  for (const name of ['.env.production.local', '.env.local', '.env.production', '.env']) {
    const file = path.join(webDir, name);
    if (!fs.existsSync(file)) continue;
    const line = fs.readFileSync(file, 'utf8').split(/\r?\n/).find((l) => /^\s*VITE_API_BASE_URL\s*=/.test(l));
    if (line) return line.split('=').slice(1).join('=').trim().replace(/^['"]|['"]$/g, '');
  }
  return '';
}

const url = (process.env.VITE_API_BASE_URL || fromFiles()).trim();

if (!url) {
  if (target === 'mobile') {
    console.error('\n[mobile] Falta VITE_API_BASE_URL. En Android debe ser el gateway QA con HTTPS, por ejemplo:\n  VITE_API_BASE_URL=https://api.qa.farmalink.example npm run android:run\n');
    process.exit(1);
  }
  console.warn('[desktop] VITE_API_BASE_URL no definida: la app usará http://localhost:8080 (gateway local de compose.yml).');
  process.exit(0);
}
if (target === 'mobile' && !/^https:\/\//i.test(url)) {
  console.error(`\n[mobile] VITE_API_BASE_URL="${url}" no es HTTPS. capacitor.config.ts tiene cleartext:false y el emulador no puede llamar a http://localhost.\nUsa el gateway QA con HTTPS.\n`);
  process.exit(1);
}
console.log(`[${target}] API del build: ${url}`);
