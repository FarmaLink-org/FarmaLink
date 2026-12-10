import type { UserRole } from '../types/farmalink';

/**
 * Permisos de ACCIÓN dentro de los módulos (por rol de Identity).
 * Se usan para ocultar controles en la UI. La capa mock vuelve a validarlos
 * (src/mocks/mockApi.ts → assertRole) para que no sean solo visuales.
 * Cuando exista backend real, esta misma matriz debe validarse en el servidor.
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
  'consumption.register': ['PHARMACY'],
  'consumption.void': ['PHARMACY'],
  'consumption.reconcile': ['COMPANY'],
  'employee.manage': ['COMPANY'],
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
