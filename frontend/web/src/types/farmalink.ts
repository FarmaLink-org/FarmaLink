export type UserRole = 'PHARMACY' | 'COMPANY' | 'ADMIN';

export type NavSection =
  | 'dashboard'
  | 'agreements'
  | 'employees-quota'
  | 'consumption'
  | 'campaigns'
  | 'identity-ad';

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
  allowedModules: NavSection[];
  syncedAt: string;
}

export interface LoginResult {
  identityUser: AuthenticatedUserSession;
  organizationContext: OrganizationSessionContext | null;
  identityServiceOnline: boolean;
  organizationServiceOnline: boolean;
}

export interface KpiMetric {
  label: string;
  value: string;
  hint: string;
}

export interface AgreementItem {
  id: string;
  companyName: string;
  pharmacyName: string;
  branchesCount: number;
  monthlyQuotaLimit: number;
  status: 'ACTIVE' | 'PENDING_REVIEW';
}

export interface EmployeeQuotaItem {
  id: string;
  employeeName: string;
  department: string;
  assignedQuota: number;
  usedAmount: number;
  employmentStatus: 'ACTIVE' | 'OFFBOARDED_PENDING';
}

export interface CampaignItem {
  id: string;
  name: string;
  period: string;
  benefitRule: string;
  participants: number;
  status: 'APPROVED' | 'ACTIVE' | 'CLOSED';
}

export interface AuthProvidersResponse {
  activeDirectoryEnabled: boolean;
  directoryDomain: string;
  providerType: string;
  roles: UserRole[];
}