import { createServiceClient } from './httpClient';
import type { CreateEmployeeInput, EmployeeDto, EmployeeListParams, PageResponse, QuotaDto } from '../types/api';

const api = createServiceClient('/api/v1/workforce');

/** Genera un id corto (máx. 20 caracteres) cuando el formulario no pide uno. */
export function newEmployeeId(): string {
  return `EMP-${Date.now().toString(36).toUpperCase()}${Math.random().toString(36).slice(2, 5).toUpperCase()}`;
}

export const workforceApi = {
  listEmployees: (params: EmployeeListParams = {}) =>
    api.get<PageResponse<EmployeeDto>>('/employees', {
      companyId: params.companyId,
      q: params.q?.trim(),
      status: params.status,
      page: params.page ?? 0,
      size: params.size ?? 20
    }),

  getEmployee: (id: string) => api.get<EmployeeDto>(`/employees/${encodeURIComponent(id)}`),

  getQuota: (id: string) => api.get<QuotaDto>(`/employees/${encodeURIComponent(id)}/quota`),

  createEmployee: (input: CreateEmployeeInput) =>
    api.post<EmployeeDto>('/employees', { ...input, id: input.id ?? newEmployeeId() })
};
