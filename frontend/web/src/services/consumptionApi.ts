import { createServiceClient } from './httpClient';
import type { PageResponse, PurchaseDto, PurchaseListParams, RegisterPurchaseInput } from '../types/api';

const api = createServiceClient('/api/v1/consumption');

/** Genera un id corto (máx. 20 caracteres) para la compra. */
export function newPurchaseId(): string {
  return `PUR-${Date.now().toString(36).toUpperCase()}${Math.random().toString(36).slice(2, 5).toUpperCase()}`;
}

export const consumptionApi = {
  listPurchases: (params: PurchaseListParams = {}) =>
    api.get<PageResponse<PurchaseDto>>('/purchases', {
      companyId: params.companyId,
      pharmacyId: params.pharmacyId,
      employeeId: params.employeeId?.trim(),
      status: params.status,
      from: params.from,
      to: params.to,
      page: params.page ?? 0,
      size: params.size ?? 20
    }),

  getPurchase: (id: string) => api.get<PurchaseDto>(`/purchases/${encodeURIComponent(id)}`),

  /** Responde 201 con la compra en PENDING; luego pasa a CONFIRMED o REJECTED (consulta getPurchase). */
  registerPurchase: (input: RegisterPurchaseInput) =>
    api.post<PurchaseDto>('/purchases', { ...input, id: input.id ?? newPurchaseId() })
};
