/* ==========================================================================
   Tipos del frontend de FarmaLink.
   - Sección "REAL": contratos de Identity (:8081) y Organization (:8082).
   - Sección "MOCK": entidades de dominio simuladas (ver src/mocks/README.md).
   ========================================================================== */

// ----------------------------- REAL (Identity / Organization) -----------------------------

export type UserRole = 'PHARMACY' | 'COMPANY' | 'ADMIN';

/** Módulos del frontend. Los 6 primeros vienen del contrato real de Organization (allowedModules). */
export type NavSection =
  | 'dashboard'
  | 'agreements'
  | 'employees-quota'
  | 'consumption'
  | 'campaigns'
  | 'identity-ad'
  | 'catalog'
  | 'reports';

export interface ServiceHealthResponse {
  service: string;
  version: string;
  environment: string;
  status: string;
  timestamp: string;
}

export interface AuthenticatedUserSession {
  token: string;
  username: string;
  fullName: string;
  role: UserRole;
  tenantId: string;
  authSource: string;
  expiresAt: string;
}

export interface OrganizationSessionContext {
  role: UserRole;
  tenantId: string;
  scopeTitle: string;
  allowedModules: string[];
  syncedAt: string;
}

export interface LoginResult {
  identityUser: AuthenticatedUserSession;
  organizationContext: OrganizationSessionContext | null;
  identityServiceOnline: boolean;
  organizationServiceOnline: boolean;
}

export interface AuthProvidersResponse {
  activeDirectoryEnabled: boolean;
  directoryDomain: string;
  providerType: string;
  roles: UserRole[];
}

// ----------------------------- MOCK (dominio simulado) -----------------------------

/** Identidad con la que se consulta la capa mock; se construye SIEMPRE desde la sesión real de Identity. */
export interface Scope {
  role: UserRole;
  tenantId: string;
  username: string;
  fullName: string;
}

export interface Company {
  id: string;
  name: string;
  ruc: string;
  sector: string;
  contactName: string;
  contactEmail: string;
}

export interface Pharmacy {
  id: string;
  name: string;
  ruc: string;
  contactName: string;
  contactEmail: string;
}

export interface Branch {
  id: string;
  pharmacyId: string;
  name: string;
  city: string;
  address: string;
  active: boolean;
}

export type AgreementStatus = 'ACTIVE' | 'PENDING_REVIEW' | 'SUSPENDED' | 'EXPIRED';

export interface Agreement {
  id: string;
  companyId: string;
  pharmacyId: string;
  /** Cupo mensual por empleado (USD) que se propone al dar de alta empleados de la empresa. */
  defaultQuota: number;
  startDate: string;
  endDate: string;
  status: AgreementStatus;
  notes: string;
}

export interface AgreementView extends Agreement {
  companyName: string;
  pharmacyName: string;
  branchesCount: number;
}

export type EmploymentStatus = 'ACTIVE' | 'OFFBOARDED_PENDING' | 'OFFBOARDED_SETTLED';

export interface Employee {
  id: string;
  companyId: string;
  name: string;
  department: string;
  position: string;
  quota: number;
  status: EmploymentStatus;
  offboardedAt?: string;
}

export interface EmployeeView extends Employee {
  used: number;
  bonus: number;
  effectiveQuota: number;
  usagePct: number;
}

export interface Product {
  id: string;
  pharmacyId: string;
  sku: string;
  name: string;
  category: string;
  price: number;
  stock: number;
  requiresPrescription: boolean;
  active: boolean;
}

export interface ConsumptionItem {
  productId: string;
  name: string;
  category: string;
  qty: number;
  unitPrice: number;
}

export type ConsumptionStatus = 'VALIDATED' | 'VOIDED';

export interface Consumption {
  id: string;
  companyId: string;
  pharmacyId: string;
  branchId: string;
  employeeId: string;
  items: ConsumptionItem[];
  total: number;
  date: string; // ISO
  period: string; // YYYY-MM
  status: ConsumptionStatus;
  registeredBy: string;
  voidReason?: string;
}

export interface ConsumptionView extends Consumption {
  employeeName: string;
  employeeStatus: EmploymentStatus;
  companyName: string;
  pharmacyName: string;
  branchName: string;
  locked: boolean;
}

export type ReconciliationStatus = 'DRAFT' | 'APPROVED';

export interface Reconciliation {
  id: string;
  companyId: string;
  period: string;
  status: ReconciliationStatus;
  approvedBy?: string;
  approvedAt?: string;
  totalDeducted?: number;
  ticketsCount?: number;
}

export interface ReconciliationRow {
  employeeId: string;
  employeeName: string;
  department: string;
  employmentStatus: EmploymentStatus;
  tickets: number;
  consumed: number;
  quota: number;
  /** DEDUCT = descontar en rol; SETTLEMENT = liquidar en finiquito; NONE = sin consumo */
  action: 'DEDUCT' | 'SETTLEMENT' | 'NONE';
}

export interface ReconciliationSummary {
  period: string;
  record: Reconciliation;
  rows: ReconciliationRow[];
  totals: { consumed: number; deductible: number; settlement: number; tickets: number };
  byPharmacy: { pharmacyName: string; amount: number; tickets: number }[];
  history: { period: string; consumed: number; tickets: number; status: ReconciliationStatus }[];
}

export type CampaignStatus = 'PENDING_APPROVAL' | 'ACTIVE' | 'REJECTED' | 'CLOSED';

export interface Campaign {
  id: string;
  name: string;
  description: string;
  companyId: string;
  pharmacyId: string;
  proposedBy: 'COMPANY' | 'PHARMACY';
  startDate: string;
  endDate: string;
  benefitRule: string;
  category: string;
  bonusQuota: number;
  companyApproved: boolean;
  pharmacyApproved: boolean;
  status: CampaignStatus;
  closedAt?: string;
}

export interface CampaignView extends Campaign {
  companyName: string;
  pharmacyName: string;
  participants: number;
  amountConsumed: number;
}

export interface AppNotification {
  id: string;
  severity: 'info' | 'warn' | 'danger';
  title: string;
  detail: string;
  link: string;
}

export interface Kpi {
  label: string;
  value: string;
  hint: string;
  tone: 'info' | 'ok' | 'warn' | 'danger' | 'violet';
  icon: 'money' | 'receipt' | 'pill' | 'clock' | 'users' | 'alert' | 'building' | 'handshake' | 'activity' | 'target' | 'wallet';
}

export interface LabelValue {
  label: string;
  value: number;
}

export interface PharmacyDashboard {
  kind: 'PHARMACY';
  kpis: Kpi[];
  daily: LabelValue[];
  byBranch: LabelValue[];
  topProducts: LabelValue[];
  recent: ConsumptionView[];
}

export interface CompanyDashboard {
  kind: 'COMPANY';
  kpis: Kpi[];
  assigned: number;
  consumed: number;
  usagePct: number;
  byDepartment: LabelValue[];
  atRisk: EmployeeView[];
  reconciliation: { period: string; status: ReconciliationStatus; total: number };
}

export interface AdminDashboard {
  kind: 'ADMIN';
  kpis: Kpi[];
  trend: LabelValue[];
  agreementsByStatus: LabelValue[];
  pendingAgreements: AgreementView[];
  topCompanies: LabelValue[];
}

export type DashboardData = PharmacyDashboard | CompanyDashboard | AdminDashboard;

export interface ReportDataset {
  title: string;
  filename: string;
  headers: string[];
  rows: (string | number)[][];
}
