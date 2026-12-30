import type { NavSection, UserRole } from '../types/farmalink';

/**
 * Registro de módulos del frontend.
 *
 * - `source: 'real'`  → depende de microservicios reales (Identity / Organization).
 * - `source: 'mock'`  → datos simulados (src/mocks). Se marcan visualmente como "Mock data".
 * - `source: 'mixed'` → combina ambos.
 *
 * Los permisos por módulo NO se definen aquí de forma arbitraria:
 *   1. Los módulos del contrato de Organization los decide Organization (`allowedModules`).
 *      `ROLE_MODULES_FALLBACK` replica EXACTAMENTE lo que Organization devuelve hoy y solo se usa
 *      si Organization no responde.
 *   2. Los módulos que Organization aún no conoce (catalog, reports) se habilitan con
 *      `MOCK_EXTRA_MODULES`, claramente separados y solo para datos simulados.
 */
export interface ModuleMeta {
  id: NavSection;
  path: string;
  label: string;
  title: string;
  description: string;
  group: 'Overview' | 'Operations' | 'Administration';
  source: 'real' | 'mock' | 'mixed';
}

export const MODULES: ModuleMeta[] = [
  { id: 'dashboard', path: '/dashboard', label: 'Dashboard', title: 'Dashboard', description: 'Key indicators for your operation.', group: 'Overview', source: 'mixed' },
  { id: 'consumption', path: '/consumption', label: 'Consumption & Reconciliation', title: 'Consumption & Reconciliation', description: 'Record purchases and reconcile monthly payroll deductions.', group: 'Operations', source: 'mixed' },
  { id: 'employees-quota', path: '/employees', label: 'Employees & Benefits', title: 'Employees & Benefits', description: 'Manage employee benefits, offboarding and outstanding balances.', group: 'Operations', source: 'real' },
  { id: 'catalog', path: '/catalog', label: 'Catalog & Inventory', title: 'Catalog & Inventory', description: 'Manage pharmaceutical products available under active agreements.', group: 'Operations', source: 'mock' },
  { id: 'campaigns', path: '/campaigns', label: 'Campaigns', title: 'Campaigns', description: 'Create, approve, track and close campaigns.', group: 'Operations', source: 'mock' },
  { id: 'agreements', path: '/agreements', label: 'Agreements & Branches', title: 'Agreements & Branches', description: 'Manage agreements, benefit limits and enabled branches.', group: 'Administration', source: 'mock' },

  { id: 'reports', path: '/reports', label: 'Reports', title: 'Reports & Export', description: 'Export operational reports in Excel-compatible CSV format.', group: 'Overview', source: 'mock' }
];

/** Igual a lo que hoy devuelve Organization (OrganizationSessionController). Solo respaldo. */
export const ROLE_MODULES_FALLBACK: Record<UserRole, NavSection[]> = {
  PHARMACY: ['dashboard', 'consumption', 'campaigns'],
  COMPANY: ['dashboard', 'employees-quota', 'consumption', 'campaigns'],
  ADMIN: ['dashboard', 'agreements', 'campaigns']
};

/** Módulos 100 % simulados que Organization todavía no gestiona. */
export const MOCK_EXTRA_MODULES: Record<UserRole, NavSection[]> = {
  PHARMACY: ['catalog', 'reports'],
  COMPANY: ['reports'],
  ADMIN: ['reports']
};

const KNOWN = new Set<string>(MODULES.map((m) => m.id));

export function resolveAllowedModules(role: UserRole, fromOrganization: string[] | undefined): NavSection[] {
  const base = (fromOrganization && fromOrganization.length > 0 ? fromOrganization : ROLE_MODULES_FALLBACK[role]).filter(
    (m): m is NavSection => KNOWN.has(m)
  );
  const merged = new Set<NavSection>([...base, ...MOCK_EXTRA_MODULES[role]]);
  if (!merged.has('dashboard')) merged.add('dashboard');
  return MODULES.filter((m) => merged.has(m.id)).map((m) => m.id);
}

export function moduleById(id: NavSection): ModuleMeta {
  return MODULES.find((m) => m.id === id)!;
}

export const ROLE_LABEL: Record<UserRole, string> = {
  PHARMACY: 'Pharmacy',
  COMPANY: 'Company · HR & Payroll',
  ADMIN: 'Platform administrator'
};

export const ROLE_SHORT: Record<UserRole, string> = {
  PHARMACY: 'Pharmacy',
  COMPANY: 'Company',
  ADMIN: 'Administrator'
};
