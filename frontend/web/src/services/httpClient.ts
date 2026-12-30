/**
 * Cliente HTTP único para los microservicios (vía API Gateway).
 *
 * - Agrega `Authorization: Bearer <token>` (el token lo fija AuthContext con setAuthToken).
 * - Ante un 401 con sesión (token JWT vencido o inválido) avisa a AuthContext (setUnauthorizedHandler)
 *   para cerrar la sesión y pedir login de nuevo.
 *
 * Para sumar otro servicio (Organization, Catalog, Campaigns…) basta crear un archivo con la misma forma:
 *
 *   const api = createServiceClient('/api/v1/<servicio>');
 *   export const catalogApi = { list: (p) => api.get<PageResponse<X>>('/products', p), ... };
 *
 * y exportarlo en src/services/index.ts.
 */

export class HttpError extends Error {
  constructor(message: string, public status: number) {
    super(message);
    this.name = 'HttpError';
  }
}

export const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080').replace(/\/+$/, '');
const DEFAULT_TIMEOUT_MS = 8000;

let authToken: string | null = null;
let unauthorizedHandler: (() => void) | null = null;

export function setAuthToken(token: string | null): void {
  authToken = token;
}

export function getAuthToken(): string | null {
  return authToken;
}

export function setUnauthorizedHandler(handler: (() => void) | null): void {
  unauthorizedHandler = handler;
}

export type QueryParams = Record<string, string | number | boolean | null | undefined>;

export interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';
  query?: QueryParams;
  body?: unknown;
  /** false para rutas públicas (login). Por defecto true. */
  auth?: boolean;
  timeoutMs?: number;
}

export function buildUrl(path: string, query?: QueryParams): string {
  const url = `${API_BASE_URL}${path.startsWith('/') ? path : `/${path}`}`;
  if (!query) return url;
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(query)) {
    if (value === undefined || value === null || value === '') continue;
    params.set(key, String(value));
  }
  const qs = params.toString();
  return qs ? `${url}?${qs}` : url;
}

async function readErrorMessage(response: Response): Promise<string> {
  let message = '';
  try {
    const data = await response.json();
    message = (data?.message ?? data?.error ?? '') as string;
  } catch {
    // cuerpo sin JSON
  }
  if (response.status === 401) return 'Your session has expired. Please sign in again.';
  if (response.status === 403) return message && message.length < 160 ? message : 'You do not have permission to perform this action.';
  if (!message || message.length > 160) return `Request failed (${response.status}). Check the data and try again.`;
  return message;
}

export async function httpRequest<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { method = 'GET', query, body, auth = true, timeoutMs = DEFAULT_TIMEOUT_MS } = options;
  const headers: Record<string, string> = { Accept: 'application/json' };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (auth && authToken) headers.Authorization = `Bearer ${authToken}`;

  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  let response: Response;
  try {
    response = await fetch(buildUrl(path, query), {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
      signal: controller.signal
    });
  } catch (err) {
    if ((err as Error).name === 'AbortError') throw new HttpError('The service did not respond in time', 0);
    throw new HttpError('Unable to connect to the service', 0);
  } finally {
    clearTimeout(timer);
  }

  if (!response.ok) {
    const message = await readErrorMessage(response);
    if (response.status === 401 && auth) unauthorizedHandler?.();
    throw new HttpError(message, response.status);
  }
  if (response.status === 204) return undefined as T;
  return (await response.json()) as T;
}

/** Cliente con un prefijo fijo (por ejemplo '/api/v1/workforce'). */
export function createServiceClient(prefix: string) {
  return {
    get: <T>(path: string, query?: QueryParams) => httpRequest<T>(`${prefix}${path}`, { query }),
    post: <T>(path: string, body: unknown) => httpRequest<T>(`${prefix}${path}`, { method: 'POST', body }),
    put: <T>(path: string, body: unknown) => httpRequest<T>(`${prefix}${path}`, { method: 'PUT', body }),
    delete: <T>(path: string) => httpRequest<T>(`${prefix}${path}`, { method: 'DELETE' })
  };
}
