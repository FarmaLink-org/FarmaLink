
import { describe, it, expect } from 'vitest';
import {
  MODULES,
  resolveAllowedModules,
  moduleById
} from '../modules';

describe('resolveAllowedModules', () => {
  it('includes the dashboard for a pharmacy', () => {
    const result = resolveAllowedModules('PHARMACY', undefined);

    expect(result).toContain('dashboard');
    expect(result).toContain('consumption');
    expect(result).toContain('campaigns');
    expect(result).toContain('catalog');
    expect(result).toContain('reports');
  });

  it('includes company modules and reports', () => {
    const result = resolveAllowedModules('COMPANY', undefined);

    expect(result).toContain('dashboard');
    expect(result).toContain('employees-quota');
    expect(result).toContain('reports');
  });

  it('filters unknown modules from Organization', () => {
    const result = resolveAllowedModules('ADMIN', [
      'dashboard',
      'unknown-module'
    ]);

    expect(result).toContain('dashboard');
    expect(result).not.toContain('unknown-module');
  });

  it('always includes dashboard', () => {
    const result = resolveAllowedModules('ADMIN', ['agreements']);

    expect(result).toContain('dashboard');
  });

  it('returns only registered modules', () => {
    const result = resolveAllowedModules('PHARMACY', undefined);

    expect(result.every((id) => MODULES.some((module) => module.id === id)))
      .toBe(true);
  });
});

describe('moduleById', () => {
  it('returns the dashboard module', () => {
    const result = moduleById('dashboard');

    expect(result.path).toBe('/dashboard');
    expect(result.label).toBe('Dashboard');
  });
});
