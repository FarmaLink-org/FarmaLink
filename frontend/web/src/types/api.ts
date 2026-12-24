/** Contratos de los microservicios reales (Workforce y Consumption). */

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export type EmployeeStatusDto = 'ACTIVE' | 'OFFBOARDED_PENDING' | 'OFFBOARDED_SETTLED';

export interface EmployeeDto {
  id: string;
  companyId: string;
  name: string;
  department: string;
  position: string | null;
  quota: number;
  status: EmployeeStatusDto;
  offboardedAt: string | null;
}

export interface QuotaDto {
  employeeId: string;
  companyId: string;
  status: EmployeeStatusDto;
  assignedQuota: number;
  availableQuota: number;
  offboardedAt: string | null;
  evaluatedOn: string;
  ruleApplied: string;
}

export interface CreateEmployeeInput {
  id?: string;
  companyId: string;
  name: string;
  department: string;
  position?: string;
  quota: number;
}

export interface EmployeeListParams {
  companyId?: string;
  q?: string;
  status?: EmployeeStatusDto;
  page?: number;
  size?: number;
}

export type PurchaseStatusDto = 'PENDING' | 'CONFIRMED' | 'REJECTED';

export interface PurchaseItemDto {
  id: number | null;
  productId: string;
  name: string;
  category: string;
  qty: number;
  unitPrice: number;
  lineTotal: number;
}

export interface PurchaseDto {
  id: string;
  companyId: string;
  pharmacyId: string;
  branchId: string;
  employeeId: string;
  total: number;
  occurredAt: string;
  period: string;
  status: PurchaseStatusDto;
  registeredBy: string | null;
  voidReason: string | null;
  items: PurchaseItemDto[];
}

export interface RegisterPurchaseInput {
  id?: string;
  companyId: string;
  pharmacyId: string;
  branchId: string;
  employeeId: string;
  registeredBy?: string;
  items: { productId: string; name: string; category: string; qty: number; unitPrice: number }[];
}

export interface PurchaseListParams {
  companyId?: string;
  pharmacyId?: string;
  employeeId?: string;
  status?: PurchaseStatusDto;
  /** yyyy-MM-dd, inclusive */
  from?: string;
  /** yyyy-MM-dd, inclusive */
  to?: string;
  page?: number;
  size?: number;
}
