/**
 * Almacén de datos SIMULADOS persistido en localStorage del navegador.
 * No se comunica con ningún microservicio. Se reinicia con `resetMockDb()`.
 */
import { buildSeed, MockDb, SCHEMA_VERSION } from './seed';
import { periodOf } from '../utils/format';

const KEY = 'farmalink.mock.db.v1';

function load(): MockDb {
  try {
    const raw = localStorage.getItem(KEY);
    if (raw) {
      const parsed = JSON.parse(raw) as MockDb;
      // Si cambió el esquema o el mes, se regenera para que la demo siga "viva".
      if (parsed.meta?.schema === SCHEMA_VERSION && parsed.meta.seedPeriod === periodOf(new Date())) return parsed;
    }
  } catch {
    // datos corruptos o almacenamiento bloqueado → semilla nueva
  }
  const fresh = buildSeed();
  persist(fresh);
  return fresh;
}

function persist(d: MockDb) {
  try {
    localStorage.setItem(KEY, JSON.stringify(d));
  } catch {
    // sin persistencia: la demo sigue funcionando en memoria
  }
}

let db: MockDb = load();
let version = 0;
const listeners = new Set<() => void>();

export const getDb = (): MockDb => db;
export const getVersion = (): number => version;

export function subscribe(fn: () => void): () => void {
  listeners.add(fn);
  return () => listeners.delete(fn);
}

function notify() {
  version++;
  listeners.forEach((l) => l());
}

export function mutate<T>(fn: (d: MockDb) => T): T {
  const result = fn(db);
  persist(db);
  notify();
  return result;
}

export function resetMockDb() {
  db = buildSeed();
  persist(db);
  notify();
}
