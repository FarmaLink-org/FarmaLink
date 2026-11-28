import {
  AuthenticatedUserSession,
  AuthProvidersResponse,
  LoginResult,
  OrganizationSessionContext,
  ServiceHealthResponse,
  UserRole
} from '../types/farmalink';

const IDENTITY_BASE_URL =
  import.meta.env.VITE_IDENTITY_API_URL || 'http://localhost:8081';
const ORGANIZATION_BASE_URL =
  import.meta.env.VITE_ORGANIZATION_API_URL || 'http://localhost:8082';

async function parseJsonOrThrow<T>(response: Response, context: string): Promise<T> {
  if (!response.ok) {
    let message = `Error ${response.status} en ${context}`;
    try {
      const data = await response.json();
      if (data?.error) message = data.error;
    } catch {
      // ignore json parse error
    }
    throw new Error(message);
  }
  return (await response.json()) as T;
}

export const farmaLinkApi = {
  getIdentityHealth: async (): Promise<ServiceHealthResponse> => {
    const res = await fetch(`${IDENTITY_BASE_URL}/api/v1/identity/health`);
    return parseJsonOrThrow<ServiceHealthResponse>(res, 'Identity Health');
  },

  getOrganizationHealth: async (): Promise<ServiceHealthResponse> => {
    const res = await fetch(`${ORGANIZATION_BASE_URL}/api/v1/organizations/health`);
    return parseJsonOrThrow<ServiceHealthResponse>(res, 'Organization Health');
  },
 
  getAuthProviders: async (): Promise<AuthProvidersResponse> => {
    const res = await fetch(`${IDENTITY_BASE_URL}/api/v1/identity/auth/providers`);
    return parseJsonOrThrow<AuthProvidersResponse>(res, 'Identity Auth Providers');
  },
  
  loginWithMicroservices: async (params: {
    identifier: string;
    password: string;
    useActiveDirectory: boolean;
    requestedRole?: UserRole;
  }): Promise<LoginResult> => {
    const authRes = await fetch(`${IDENTITY_BASE_URL}/api/v1/identity/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(params)
    });

    const identityUser = await parseJsonOrThrow<AuthenticatedUserSession>(
      authRes,
      'Identity Login (:8081)'
    );

    let organizationContext: OrganizationSessionContext | null = null;
    let organizationServiceOnline = false;

    try {
      const orgRes = await fetch(`${ORGANIZATION_BASE_URL}/api/v1/organizations/auth/session`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          username: identityUser.username,
          role: identityUser.role,
          tenantId: identityUser.tenantId
        })
      });
      if (orgRes.ok) {
        organizationContext = await orgRes.json();
        organizationServiceOnline = true;
      }
    } catch {
      organizationServiceOnline = false;
    }

    return {
      identityUser,
      organizationContext,
      identityServiceOnline: true,
      organizationServiceOnline
    };
  },

  logout: async (token: string): Promise<void> => {
    try {
      await fetch(`${IDENTITY_BASE_URL}/api/v1/identity/auth/logout`, {
        method: 'POST',
        headers: { Authorization: `Bearer ${token}` }
      });
    } catch {
      // ignorar error de red al cerrar sesión local
    }
  }
};