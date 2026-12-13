import { describe, expect, it } from 'vitest';
import { can } from '../permissions';
import { moduleById } from '../modules';

// Debe coincidir con @PreAuthorize de Workforce y Consumption.
describe('permissions aligned with backend', () => {
  it('allows ADMIN, COMPANY and PHARMACY to register purchases', () => {
    for (const role of ['ADMIN', 'COMPANY', 'PHARMACY'] as const) expect(can(role, 'consumption.register')).toBe(true);
  });
  it('allows only ADMIN and COMPANY to manage employees', () => {
    expect(can('ADMIN', 'employee.manage')).toBe(true);
    expect(can('COMPANY', 'employee.manage')).toBe(true);
    expect(can('PHARMACY', 'employee.manage')).toBe(false);
  });
  it('marks the connected modules as real or mixed', () => {
    expect(moduleById('employees-quota')?.source).toBe('real');
    expect(moduleById('consumption')?.source).toBe('mixed');
  });
});
