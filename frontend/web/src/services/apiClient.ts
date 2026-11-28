import {
  AuthenticatedUserSession,
  AuthProvidersResponse,
  LoginResult,
  OrganizationSessionContext,
  ServiceHealthResponse,
  UserRole
} from '../types/farmalink';

/**
 * Cliente de los microservicios REALES (Identity y Organization).
 * No contiene datos simulados: los mocks viven en src/mocks.
 * Los contratos HTTP respetan exactamente los endpoints existentes.
 */

const IDENTITY_BASE_URL = import.meta.env.VITE_IDENTITY_API_URL || 'http://localhost:8081';
const ORGANIZATION_BASE_URL = import.meta.env.VITE_ORGANIZATION_API_URL || 'http://localhost:8082';
const TIMEOUT_MS = 8000;

export class HttpError extends Error {
  constructor(message: string, public status: number) {
    super(message);
  }
}

async function request(url: string, init: RequestInit = {}): Promise<Response> {
  const ctrl = new AbortController();
  const timer = setTimeout(() => ctrl.abort(), TIMEOUT_MS);
  try {
    return await fetch(url, { ...init, signal: ctrl.signal });
  } catch (err) {
    if ((err as Error).name === 'AbortError') throw new HttpError('The service did not respond in time', 0);
    throw new HttpError('Unable to connect to the service', 0);
  } finally {
    clearTimeout(timer);
  }
}

async function parseJsonOrThrow<T>(response: Response, context: string): Promise<T> {
  if (!response.ok) {
    let message = `Request failed (${response.status}) while contacting ${context}.`;
    try {
      const data = await response.json();
      if (data?.error) {
        const messages: Record<string, string> = {
          'Credenciales obligatorias': 'Email and password are required.',
          'Invalid credentials': 'The email or password is incorrect.',
          'Invalid password': 'The password is incorrect.',
          'User not found or not authorized': 'No account was found with those credentials.',
          'An account with this email already exists.': 'An account with this email already exists.'
        };
        message = messages[data.error] ?? data.error;
      }
    } catch {
      // cuerpo sin JSON
    }
    throw new HttpError(message, response.status);
  }
  return (await response.json()) as T;
}

async function registerOrganizationSession(
  user: AuthenticatedUserSession
): Promise<OrganizationSessionContext | null> {
  try {
    const orgRes = await request(`${ORGANIZATION_BASE_URL}/api/v1/organizations/auth/session`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username: user.username, role: user.role, tenantId: user.tenantId })
    });
    return orgRes.ok ? ((await orgRes.json()) as OrganizationSessionContext) : null;
  } catch {
    return null;
  }
}

export const farmaLinkApi = {
  getIdentityHealth: async (): Promise<ServiceHealthResponse> => {
    const res = await request(`${IDENTITY_BASE_URL}/api/v1/identity/health`);
    return parseJsonOrThrow<ServiceHealthResponse>(res, 'Identity Health');
  },

  getOrganizationHealth: async (): Promise<ServiceHealthResponse> => {
    const res = await request(`${ORGANIZATION_BASE_URL}/api/v1/organizations/health`);
    return parseJsonOrThrow<ServiceHealthResponse>(res, 'Organization Health');
  },

  getAuthProviders: async (): Promise<AuthProvidersResponse> => {
    const res = await request(`${IDENTITY_BASE_URL}/api/v1/identity/auth/providers`);
    return parseJsonOrThrow<AuthProvidersResponse>(res, 'Identity Auth Providers');
  },

  registerAccount: async (params: { fullName: string; email: string; password: string; role: 'COMPANY' | 'PHARMACY'; organizationName: string }): Promise<LoginResult> => {
    const authRes = await request(`${IDENTITY_BASE_URL}/api/v1/identity/auth/register`, {
      method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(params)
    });
    const identityUser = await parseJsonOrThrow<AuthenticatedUserSession>(authRes, 'Account Registration');
    const organizationContext = await registerOrganizationSession(identityUser);
    return { identityUser, organizationContext, identityServiceOnline: true, organizationServiceOnline: organizationContext !== null };
  },

  loginWithMicroservices: async (params: {
    identifier: string;
    password: string;
    useActiveDirectory: boolean;
    requestedRole?: UserRole;
  }): Promise<LoginResult> => {
    const authRes = await request(`${IDENTITY_BASE_URL}/api/v1/identity/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(params)
    });
    const identityUser = await parseJsonOrThrow<AuthenticatedUserSession>(authRes, 'Identity Login');
    const organizationContext = await registerOrganizationSession(identityUser);
    return {
      identityUser,
      organizationContext,
      identityServiceOnline: true,
      organizationServiceOnline: organizationContext !== null
    };
  },

  /** Revalida un token existente contra Identity (GET /auth/me) y vuelve a pedir el contexto a Organization. */
  restoreSession: async (token: string): Promise<LoginResult> => {
    const res = await request(`${IDENTITY_BASE_URL}/api/v1/identity/auth/me`, {
      headers: { Authorization: `Bearer ${token}` }
    });
    const identityUser = await parseJsonOrThrow<AuthenticatedUserSession>(res, 'Identity Session');
    const organizationContext = await registerOrganizationSession(identityUser);
    return {
      identityUser,
      organizationContext,
      identityServiceOnline: true,
      organizationServiceOnline: organizationContext !== null
    };
  },

  logout: async (token: string): Promise<void> => {
    try {
      await request(`${IDENTITY_BASE_URL}/api/v1/identity/auth/logout`, {
        method: 'POST',
        headers: { Authorization: `Bearer ${token}` }
      });
    } catch {
      // si la red falla, la sesión local se cierra igualmente
    }
  }
};
