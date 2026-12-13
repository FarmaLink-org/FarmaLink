import type { UserRole } from '../types/farmalink';

/**
 * Permisos de ACCIÓN dentro de los módulos (por rol de Identity).
 * Se usan para ocultar controles en la UI. La capa mock vuelve a validarlos
 * (src/mocks/mockApi.ts → assertRole) para que no sean solo visuales.
 *
 * Alineación con el backend (@PreAuthorize):
 *   - POST /workforce/employees        -> ADMIN, COMPANY        (employee.manage)
 *   - POST /consumption/purchases      -> ADMIN, COMPANY, PHARMACY (consumption.register)
 *   - GET  listas y por id             -> ADMIN, COMPANY, PHARMACY
 * El servidor además limita COMPANY a su empresa y PHARMACY a su farmacia (claim organizationId).
 *
 * consumption.void, consumption.reconcile y el resto de acciones siguen simuladas (mockApi) hasta
 * que existan sus servicios; conservan la política de negocio prevista.
 */
export type Action =
  | 'consumption.register'
  | 'consumption.void'
  | 'consumption.reconcile'
  | 'employee.manage'
  | 'agreement.manage'
  | 'catalog.manage'
  | 'campaign.create'
  | 'campaign.approve'
  | 'campaign.close';

const MATRIX: Record<Action, UserRole[]> = {
  'consumption.register': ['ADMIN', 'COMPANY', 'PHARMACY'],
  'consumption.void': ['PHARMACY'],
  'consumption.reconcile': ['COMPANY'],
  'employee.manage': ['ADMIN', 'COMPANY'],
  'agreement.manage': ['ADMIN'],
  'catalog.manage': ['PHARMACY'],
  'campaign.create': ['COMPANY', 'PHARMACY'],
  'campaign.approve': ['COMPANY', 'PHARMACY'],
  'campaign.close': ['COMPANY', 'PHARMACY', 'ADMIN']
};

export function can(role: UserRole, action: Action): boolean {
  return MATRIX[action].includes(role);
}

export function rolesFor(action: Action): UserRole[] {
  return MATRIX[action];
}
