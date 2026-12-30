# Desktop y mobile con el backend real

Desktop (Electron) y mobile (Capacitor) reutilizan el build de `frontend/web`. La URL del backend se fija **al compilar** con `VITE_API_BASE_URL`; no hay que cambiar código.

## Orígenes que el backend debe permitir (CORS)

| Cliente | Origen |
| --- | --- |
| Web (Vite) | `http://localhost:5173` |
| Desktop (Electron) | `app://farmalink` |
| Android (Capacitor) | `https://localhost` |
| iOS (Capacitor) | `capacitor://localhost` |

Ya están en `CORS_ALLOWED_ORIGINS` de `.env.example` (raíz). Los servicios corren en el host, así que exporta la variable antes de arrancarlos.

## Desktop

```bash
# 1. Backend + gateway local
docker compose up -d                  # gateway en http://localhost:8080
# 2. App
cd frontend/desktop
npm install
VITE_API_BASE_URL=http://localhost:8080 npm run start
```

En Windows (PowerShell): `$env:VITE_API_BASE_URL="http://localhost:8080"; npm run start`.
También puedes guardar la variable en `frontend/web/.env.production.local` (no se sube a git).

## Mobile (Android)

`capacitor.config.ts` exige HTTPS (`cleartext: false`), así que el emulador **no** puede usar `http://localhost:8080`. Usa el gateway QA con HTTPS:

```bash
cd frontend/mobile
npm install
VITE_API_BASE_URL=https://<gateway-qa> npm run android:run
```

`npm run build:web` falla con un mensaje claro si la URL falta o no es HTTPS.

## Verificación (desktop y mobile)

1. Iniciar sesión con un usuario COMPANY: la lista de **Employees** carga desde Workforce.
2. Crear un empleado y abrir **View limit**.
3. Iniciar sesión como PHARMACY: **Consumption → Record purchase**, buscar el empleado, registrar la compra.
4. Ver el estado pasar de *Pending* a *Confirmed* o *Rejected*.
5. Si el token vence (15 min) la app vuelve al login con el aviso "session has expired".
