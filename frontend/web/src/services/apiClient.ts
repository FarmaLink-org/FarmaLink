import { AuthProvidersResponse, ServiceHealthResponse } from '../types/farmalink';

const IDENTITY_BASE_URL =
  import.meta.env.VITE_IDENTITY_API_URL || 'http://localhost:8081';
const ORGANIZATION_BASE_URL =
  import.meta.env.VITE_ORGANIZATION_API_URL || 'http://localhost:8082';

async function fetchJson<T>(url: string): Promise<T> {
  const response = await fetch(url, {
    headers: { Accept: 'application/json' }
  });
  if (!response.ok) {
    throw new Error(`HTTP ${response.status} al consultar ${url}`);
  }
  return (await response.json()) as T;
}

export const farmaLinkApi = {
  getIdentityHealth: () =>
    fetchJson<ServiceHealthResponse>(`${IDENTITY_BASE_URL}/api/v1/identity/health`),
  getOrganizationHealth: () =>
    fetchJson<ServiceHealthResponse>(`${ORGANIZATION_BASE_URL}/api/v1/organizations/health`),
  getAuthProviders: () =>
    fetchJson<AuthProvidersResponse>(`${IDENTITY_BASE_URL}/api/v1/identity/auth/providers`)
};