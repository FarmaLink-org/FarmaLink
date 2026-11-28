/**
 * ============================================================================
 *  API SIMULADA (MOCK) — sustituye a los microservicios aún no implementados:
 *  agreement, catalog, consumption, reconciliation, campaign, workforce,
 *  notification, analytics, integration.
 * ============================================================================
 * - Toda función recibe el `Scope` de la sesión REAL (Identity). No se inventan usuarios.
 * - Aplica aislamiento por tenant (empresa / farmacia) y valida permisos por rol,
 *   igual que lo haría un backend: las restricciones no son solo visuales.
 * - Devuelve copias, con latencia artificial para ejercitar los estados de carga.
 */
import type {
  AdminDashboard, Agreement, AgreementStatus, AgreementView, AppNotification, Branch, Campaign, CampaignView, CompanyDashboard,
  Consumption, ConsumptionView, DashboardData, Employee, EmployeeView, Kpi, PharmacyDashboard, Product, ReconciliationSummary,
  ReportDataset, Scope, UserRole
} from '../types/farmalink';
import { getDb, mutate } from './store';
import type { MockDb } from './seed';
import { money, periodLabel, periodOf, periodShort, pct, round2, shiftPeriod, ymd } from '../utils/format';

export class ApiError extends Error {
  constructor(message: string, public status = 400, public code = 'BAD_REQUEST') {
    super(message);
  }
}

const delay = <T,>(value: T, ms = 220 + Math.random() * 220): Promise<T> =>
  new Promise((resolve) => setTimeout(() => resolve(structuredClone(value)), ms));

function assertRole(scope: Scope, roles: UserRole[]) {
  if (!roles.includes(scope.role)) throw new ApiError('You do not have permission to perform this action', 403, 'FORBIDDEN');
}

// ------------------------------ helpers de dominio ------------------------------

const currentPeriod = () => periodOf(new Date());

const visibleCompany = (s: Scope, companyId: string) => s.role === 'ADMIN' || (s.role === 'COMPANY' && s.tenantId === companyId);
const visiblePharmacy = (s: Scope, pharmacyId: string) => s.role === 'ADMIN' || (s.role === 'PHARMACY' && s.tenantId === pharmacyId);
const visiblePair = (s: Scope, companyId: string, pharmacyId: string) => visibleCompany(s, companyId) || visiblePharmacy(s, pharmacyId);

const nameOfCompany = (d: MockDb, id: string) => d.companies.find((c) => c.id === id)?.name ?? id;
const nameOfPharmacy = (d: MockDb, id: string) => d.pharmacies.find((p) => p.id === id)?.name ?? id;

function bonusOf(d: MockDb, companyId: string): number {
  return d.campaigns.filter((c) => c.status === 'ACTIVE' && c.companyId === companyId).reduce((s, c) => s + c.bonusQuota, 0);
}

function usedOf(d: MockDb, employeeId: string, period = currentPeriod()): number {
  return round2(d.consumptions.filter((c) => c.employeeId === employeeId && c.period === period && c.status === 'VALIDATED').reduce((s, c) => s + c.total, 0));
}

function employeeView(d: MockDb, e: Employee): EmployeeView {
  const used = usedOf(d, e.id);
  const bonus = e.status === 'ACTIVE' ? bonusOf(d, e.companyId) : 0;
  const effectiveQuota = e.quota + bonus;
  return { ...e, used, bonus, effectiveQuota, usagePct: effectiveQuota > 0 ? (used / effectiveQuota) * 100 : 0 };
}

function reconciliationLocked(d: MockDb, companyId: string, period: string): boolean {
  return d.reconciliations.some((r) => r.companyId === companyId && r.period === period && r.status === 'APPROVED');
}

function consumptionView(d: MockDb, c: Consumption): ConsumptionView {
  const emp = d.employees.find((e) => e.id === c.employeeId);
  return {
    ...c,
    employeeName: emp?.name ?? c.employeeId,
    employeeStatus: emp?.status ?? 'ACTIVE',
    companyName: nameOfCompany(d, c.companyId),
    pharmacyName: nameOfPharmacy(d, c.pharmacyId),
    branchName: d.branches.find((b) => b.id === c.branchId)?.name ?? c.branchId,
    locked: reconciliationLocked(d, c.companyId, c.period)
  };
}

function scopedConsumptions(d: MockDb, s: Scope): Consumption[] {
  return d.consumptions.filter((c) => visiblePair(s, c.companyId, c.pharmacyId));
}

function agreementView(d: MockDb, a: Agreement): AgreementView {
  return {
    ...a,
    companyName: nameOfCompany(d, a.companyId),
    pharmacyName: nameOfPharmacy(d, a.pharmacyId),
    branchesCount: d.branches.filter((b) => b.pharmacyId === a.pharmacyId && b.active).length
  };
}

function campaignView(d: MockDb, c: Campaign): CampaignView {
  const people = new Set<string>();
  let amount = 0;
  for (const t of d.consumptions) {
    if (t.status !== 'VALIDATED' || t.companyId !== c.companyId || t.pharmacyId !== c.pharmacyId) continue;
    const day = t.date.slice(0, 10);
    if (day < c.startDate || day > c.endDate) continue;
    const hit = t.items.filter((i) => i.category === c.category);
    if (hit.length === 0) continue;
    people.add(t.employeeId);
    amount += hit.reduce((s, i) => s + i.qty * i.unitPrice, 0);
  }
  return { ...c, companyName: nameOfCompany(d, c.companyId), pharmacyName: nameOfPharmacy(d, c.pharmacyId), participants: people.size, amountConsumed: round2(amount) };
}

function sumBy<T>(arr: T[], key: (t: T) => string, val: (t: T) => number): { label: string; value: number }[] {
  const m = new Map<string, number>();
  arr.forEach((t) => m.set(key(t), (m.get(key(t)) ?? 0) + val(t)));
  return Array.from(m, ([label, value]) => ({ label, value: round2(value) }));
}

// ------------------------------ Dashboard ------------------------------

function pharmacyDashboard(d: MockDb, s: Scope): PharmacyDashboard {
  const p = currentPeriod();
  const mine = scopedConsumptions(d, s).filter((c) => c.status === 'VALIDATED');
  const month = mine.filter((c) => c.period === p);
  const total = round2(month.reduce((x, c) => x + c.total, 0));
  const pending = round2(mine.filter((c) => !reconciliationLocked(d, c.companyId, c.period)).reduce((x, c) => x + c.total, 0));
  const daily = [];
  for (let i = 13; i >= 0; i--) {
    const day = new Date(Date.now() - i * 86400000);
    const key = ymd(day);
    daily.push({ label: String(day.getDate()), value: round2(mine.filter((c) => ymd(new Date(c.date)) === key).reduce((x, c) => x + c.total, 0)) });
  }
  const products = new Map<string, number>();
  month.forEach((c) => c.items.forEach((i) => products.set(i.name, (products.get(i.name) ?? 0) + i.qty)));
  const kpis: Kpi[] = [
    { label: 'Purchases this month', value: money(total), hint: `${periodLabel(p)} · all branches`, tone: 'info', icon: 'money' },
    { label: 'Purchases', value: String(month.length), hint: 'Real-time benefit limit validation', tone: 'ok', icon: 'receipt' },
    { label: 'Average ticket', value: money(month.length ? total / month.length : 0), hint: 'Per validated purchase', tone: 'violet', icon: 'activity' },
    { label: 'Pending reconciliation', value: money(pending), hint: 'Awaiting company approval', tone: 'warn', icon: 'clock' }
  ];
  return {
    kind: 'PHARMACY',
    kpis,
    daily,
    byBranch: sumBy(month, (c) => d.branches.find((b) => b.id === c.branchId)?.name ?? c.branchId, (c) => c.total).sort((a, b) => b.value - a.value),
    topProducts: Array.from(products, ([label, value]) => ({ label, value })).sort((a, b) => b.value - a.value).slice(0, 5),
    recent: [...mine].sort((a, b) => b.date.localeCompare(a.date)).slice(0, 6).map((c) => consumptionView(d, c))
  };
}

function companyDashboard(d: MockDb, s: Scope): CompanyDashboard {
  const p = currentPeriod();
  const emps = d.employees.filter((e) => e.companyId === s.tenantId).map((e) => employeeView(d, e));
  const active = emps.filter((e) => e.status === 'ACTIVE');
  const assigned = active.reduce((x, e) => x + e.effectiveQuota, 0);
  const consumedActive = round2(active.reduce((x, e) => x + e.used, 0));
  const open = emps.filter((e) => e.status === 'OFFBOARDED_PENDING');
  const openAmount = round2(open.reduce((x, e) => x + e.used, 0));
  const near = active.filter((e) => e.usagePct >= 85);
  const rec = d.reconciliations.find((r) => r.companyId === s.tenantId && r.period === p);
  const usagePct = assigned > 0 ? (consumedActive / assigned) * 100 : 0;
  const kpis: Kpi[] = [
    { label: 'Purchases vs. assigned benefit limit', value: pct(usagePct), hint: `${money(consumedActive)} of ${money(assigned)}`, tone: 'info', icon: 'target' },
    { label: 'Employees near or over their benefit limit', value: String(near.length), hint: 'Usage at or above 85%', tone: near.length ? 'warn' : 'ok', icon: 'users' },
    { label: 'Offboarded employees with open balances', value: String(open.length), hint: `${money(openAmount)} to settle`, tone: open.length ? 'danger' : 'ok', icon: 'alert' },
    { label: 'Total payroll deduction', value: money(consumedActive), hint: rec?.status === 'APPROVED' ? 'Reconciliation approved' : 'Awaiting final approval', tone: 'violet', icon: 'wallet' }
  ];
  const byDept = sumBy(active, (e) => e.department, (e) => e.used).sort((a, b) => b.value - a.value);
  return {
    kind: 'COMPANY',
    kpis,
    assigned,
    consumed: consumedActive,
    usagePct,
    byDepartment: byDept,
    atRisk: [...emps.filter((e) => e.status !== 'OFFBOARDED_SETTLED' && (e.usagePct >= 85 || e.status === 'OFFBOARDED_PENDING'))].sort((a, b) => b.usagePct - a.usagePct).slice(0, 6),
    reconciliation: { period: p, status: rec?.status ?? 'DRAFT', total: consumedActive }
  };
}

function adminDashboard(d: MockDb): AdminDashboard {
  const p = currentPeriod();
  const month = d.consumptions.filter((c) => c.period === p && c.status === 'VALIDATED');
  const monthTotal = round2(month.reduce((x, c) => x + c.total, 0));
  const active = d.agreements.filter((a) => a.status === 'ACTIVE');
  const pending = d.agreements.filter((a) => a.status === 'PENDING_REVIEW');
  const trend = [];
  for (let i = 5; i >= 0; i--) {
    const per = shiftPeriod(p, -i);
    const total = i === 0 ? monthTotal : round2(d.history.filter((h) => h.period === per).reduce((x, h) => x + h.consumed, 0));
    trend.push({ label: periodShort(per), value: total });
  }
  const statusLabel: Record<AgreementStatus, string> = { ACTIVE: 'Active', PENDING_REVIEW: 'Under review', SUSPENDED: 'Suspended', EXPIRED: 'Expired' };
  const byStatus = (Object.keys(statusLabel) as AgreementStatus[])
    .map((k) => ({ label: statusLabel[k], value: d.agreements.filter((a) => a.status === k).length }))
    .filter((x) => x.value > 0);
  const kpis: Kpi[] = [
    { label: 'Companies / Pharmacies', value: `${d.companies.length} / ${d.pharmacies.length}`, hint: `${d.branches.filter((b) => b.active).length} active branches`, tone: 'info', icon: 'building' },
    { label: 'Active agreements', value: String(active.length), hint: `${pending.length} under review`, tone: 'ok', icon: 'handshake' },
    { label: 'Transactions this month', value: String(month.length), hint: `${money(monthTotal)} processed`, tone: 'violet', icon: 'receipt' },
    { label: 'Alerts & issues', value: String(pending.length + d.agreements.filter((a) => a.status === 'SUSPENDED').length), hint: 'Agreements under review or suspended', tone: pending.length ? 'warn' : 'ok', icon: 'alert' }
  ];
  return {
    kind: 'ADMIN',
    kpis,
    trend,
    agreementsByStatus: byStatus,
    pendingAgreements: pending.map((a) => agreementView(d, a)),
    topCompanies: sumBy(month, (c) => nameOfCompany(d, c.companyId), (c) => c.total).sort((a, b) => b.value - a.value).slice(0, 5)
  };
}

// ------------------------------ Notificaciones ------------------------------

function notificationsFor(d: MockDb, s: Scope): AppNotification[] {
  const out: AppNotification[] = [];
  const p = currentPeriod();
  if (s.role === 'COMPANY') {
    d.employees.filter((e) => e.companyId === s.tenantId).map((e) => employeeView(d, e)).forEach((e) => {
      if (e.status === 'OFFBOARDED_PENDING') out.push({ id: `off-${e.id}`, severity: 'danger', title: `${e.name} offboarded with an open balance`, detail: `${money(e.used)} pending settlement before final payroll.`, link: '/employees' });
      else if (e.status === 'ACTIVE' && e.usagePct >= 95) out.push({ id: `quota-${e.id}`, severity: 'warn', title: `${e.name} is at ${Math.round(e.usagePct)} % of the benefit limit`, detail: `Available: ${money(Math.max(e.effectiveQuota - e.used, 0))}.`, link: '/employees' });
    });
    const rec = d.reconciliations.find((r) => r.companyId === s.tenantId && r.period === p);
    if (rec && rec.status === 'DRAFT') out.push({ id: 'rec', severity: 'info', title: `Reconciliation for ${periodLabel(p)} in draft`, detail: 'Review and approve it for payroll deduction.', link: '/consumption' });
  }
  if (s.role === 'PHARMACY') {
    d.products.filter((x) => x.pharmacyId === s.tenantId && x.active && x.stock <= 8).forEach((x) => out.push({ id: `stock-${x.id}`, severity: 'warn', title: `Low stock: ${x.name}`, detail: `Only ${x.stock} units left.`, link: '/catalog' }));
    const pendingTx = scopedConsumptions(d, s).filter((c) => c.status === 'VALIDATED' && !reconciliationLocked(d, c.companyId, c.period)).length;
    if (pendingTx > 0) out.push({ id: 'pend', severity: 'info', title: `${pendingTx} purchases awaiting reconciliation`, detail: 'Awaiting company approval for monthly closing.', link: '/consumption' });
  }
  if (s.role === 'ADMIN') {
    d.agreements.filter((a) => a.status === 'PENDING_REVIEW').forEach((a) => out.push({ id: `agr-${a.id}`, severity: 'warn', title: `Agreement ${a.id} pending review`, detail: `${nameOfCompany(d, a.companyId)} ↔ ${nameOfPharmacy(d, a.pharmacyId)}`, link: '/agreements' }));
    d.agreements.filter((a) => a.status === 'SUSPENDED').forEach((a) => out.push({ id: `sus-${a.id}`, severity: 'danger', title: `Agreement ${a.id} suspended`, detail: a.notes, link: '/agreements' }));
  }
  d.campaigns.filter((c) => c.status === 'PENDING_APPROVAL' && visiblePair(s, c.companyId, c.pharmacyId) && s.role !== 'ADMIN').forEach((c) => {
    const waiting = (s.role === 'COMPANY' && !c.companyApproved) || (s.role === 'PHARMACY' && !c.pharmacyApproved);
    if (waiting) out.push({ id: `cmp-${c.id}`, severity: 'info', title: `Campaign awaiting approval: ${c.name}`, detail: `Proposed by ${c.proposedBy === 'COMPANY' ? nameOfCompany(d, c.companyId) : nameOfPharmacy(d, c.pharmacyId)}.`, link: '/campaigns' });
  });
  const rank = { danger: 0, warn: 1, info: 2 } as const;
  return out.sort((a, b) => rank[a.severity] - rank[b.severity]);
}

// ------------------------------ API pública ------------------------------

export const mockApi = {
  dashboard: (s: Scope): Promise<DashboardData> => {
    const d = getDb();
    if (s.role === 'PHARMACY') return delay(pharmacyDashboard(d, s));
    if (s.role === 'COMPANY') return delay(companyDashboard(d, s));
    return delay(adminDashboard(d));
  },

  notifications: (s: Scope): Promise<AppNotification[]> => delay(notificationsFor(getDb(), s), 60),

  // ---- Convenios, empresas, farmacias, sucursales (rol ADMIN) ----
  agreements: (s: Scope): Promise<AgreementView[]> => {
    assertRole(s, ['ADMIN']);
    const d = getDb();
    return delay(d.agreements.map((a) => agreementView(d, a)));
  },

  companies: (s: Scope) => {
    assertRole(s, ['ADMIN']);
    const d = getDb();
    return delay(d.companies.map((c) => ({ ...c, employees: d.employees.filter((e) => e.companyId === c.id && e.status === 'ACTIVE').length, agreements: d.agreements.filter((a) => a.companyId === c.id && a.status === 'ACTIVE').length })));
  },

  pharmacies: (s: Scope) => {
    assertRole(s, ['ADMIN']);
    const d = getDb();
    return delay(d.pharmacies.map((p) => ({ ...p, branches: d.branches.filter((b) => b.pharmacyId === p.id), agreements: d.agreements.filter((a) => a.pharmacyId === p.id && a.status === 'ACTIVE').length })));
  },

  saveAgreement: async (s: Scope, input: Omit<Agreement, 'id'> & { id?: string }): Promise<Agreement> => {
    assertRole(s, ['ADMIN']);
    const d = getDb();
    if (!d.companies.some((c) => c.id === input.companyId)) throw new ApiError('Select a valid company');
    if (!d.pharmacies.some((p) => p.id === input.pharmacyId)) throw new ApiError('Select a valid pharmacy');
    if (!(input.defaultQuota > 0)) throw new ApiError('Monthly benefit limit must be greater than zero');
    if (!input.startDate || !input.endDate || input.endDate <= input.startDate) throw new ApiError('End date must be later than start date');
    const dup = d.agreements.find((a) => a.id !== input.id && a.companyId === input.companyId && a.pharmacyId === input.pharmacyId && (a.status === 'ACTIVE' || a.status === 'PENDING_REVIEW'));
    if (dup) throw new ApiError(`An agreement already exists ${dup.id} active or under review for this company and pharmacy`, 409, 'CONFLICT');
    const saved = mutate((db) => {
      if (input.id) {
        const idx = db.agreements.findIndex((a) => a.id === input.id);
        if (idx < 0) throw new ApiError('Agreement no encontrado', 404, 'NOT_FOUND');
        db.agreements[idx] = { ...db.agreements[idx], ...input, id: input.id };
        return db.agreements[idx];
      }
      const id = `CONV-${String(db.meta.nextAgr++).padStart(3, '0')}`;
      const a: Agreement = { ...input, id };
      db.agreements.push(a);
      return a;
    });
    return delay(saved);
  },

  setAgreementStatus: async (s: Scope, id: string, status: AgreementStatus): Promise<Agreement> => {
    assertRole(s, ['ADMIN']);
    const saved = mutate((db) => {
      const a = db.agreements.find((x) => x.id === id);
      if (!a) throw new ApiError('Agreement no encontrado', 404, 'NOT_FOUND');
      if (status === 'ACTIVE') {
        const dup = db.agreements.find((x) => x.id !== id && x.companyId === a.companyId && x.pharmacyId === a.pharmacyId && x.status === 'ACTIVE');
        if (dup) throw new ApiError(`An agreement already exists ${dup.id} active for this company and pharmacy`, 409, 'CONFLICT');
      }
      a.status = status;
      return a;
    });
    return delay(saved);
  },

  deleteAgreement: async (s: Scope, id: string): Promise<void> => {
    assertRole(s, ['ADMIN']);
    mutate((db) => {
      const a = db.agreements.find((x) => x.id === id);
      if (!a) throw new ApiError('Agreement no encontrado', 404, 'NOT_FOUND');
      if (db.consumptions.some((c) => c.companyId === a.companyId && c.pharmacyId === a.pharmacyId)) {
        throw new ApiError('Cannot delete this agreement because it has recorded purchases. Suspend it instead.', 409, 'CONFLICT');
      }
      db.agreements = db.agreements.filter((x) => x.id !== id);
    });
    return delay(undefined, 150);
  },

  addBranch: async (s: Scope, input: { pharmacyId: string; name: string; city: string; address: string }): Promise<Branch> => {
    assertRole(s, ['ADMIN']);
    if (!input.name.trim() || !input.city.trim()) throw new ApiError('Name and city are required');
    const b = mutate((db) => {
      if (!db.pharmacies.some((p) => p.id === input.pharmacyId)) throw new ApiError('Pharmacy not found', 404, 'NOT_FOUND');
      const branch: Branch = { id: `BR-${String(db.meta.nextBranch++).padStart(3, '0')}`, pharmacyId: input.pharmacyId, name: input.name.trim(), city: input.city.trim(), address: input.address.trim(), active: true };
      db.branches.push(branch);
      return branch;
    });
    return delay(b);
  },

  // ---- Employees & Benefits (rol COMPANY) ----
  employees: (s: Scope): Promise<EmployeeView[]> => {
    assertRole(s, ['COMPANY']);
    const d = getDb();
    return delay(d.employees.filter((e) => e.companyId === s.tenantId).map((e) => employeeView(d, e)));
  },

  defaultQuota: (s: Scope): number => {
    const d = getDb();
    const ag = d.agreements.filter((a) => a.companyId === s.tenantId && a.status === 'ACTIVE');
    return ag.length ? Math.max(...ag.map((a) => a.defaultQuota)) : 100;
  },

  saveEmployee: async (s: Scope, input: { id?: string; name: string; department: string; position: string; quota: number }): Promise<Employee> => {
    assertRole(s, ['COMPANY']);
    if (!input.name.trim()) throw new ApiError('Name is required');
    if (!input.department.trim()) throw new ApiError('Department is required');
    if (!(input.quota >= 0) || Number.isNaN(input.quota)) throw new ApiError('Benefit limit must be a valid number');
    const saved = mutate((db) => {
      if (input.id) {
        const e = db.employees.find((x) => x.id === input.id && x.companyId === s.tenantId);
        if (!e) throw new ApiError('Employee not found', 404, 'NOT_FOUND');
        if (e.status !== 'ACTIVE') throw new ApiError('Only active employees can be edited');
        Object.assign(e, { name: input.name.trim(), department: input.department.trim(), position: input.position.trim(), quota: round2(input.quota) });
        return e;
      }
      const e: Employee = { id: `EMP-${db.meta.nextEmp++}`, companyId: s.tenantId, name: input.name.trim(), department: input.department.trim(), position: input.position.trim(), quota: round2(input.quota), status: 'ACTIVE' };
      db.employees.push(e);
      return e;
    });
    return delay(saved);
  },

  importEmployees: async (s: Scope, rows: { name: string; department: string; position: string; quota: number }[]): Promise<{ created: number; skipped: { line: number; reason: string }[] }> => {
    assertRole(s, ['COMPANY']);
    const skipped: { line: number; reason: string }[] = [];
    let created = 0;
    mutate((db) => {
      rows.forEach((r, i) => {
        const line = i + 2;
        if (!r.name?.trim()) return skipped.push({ line, reason: 'Name is empty' });
        if (!r.department?.trim()) return skipped.push({ line, reason: 'Department is empty' });
        if (!(r.quota >= 0)) return skipped.push({ line, reason: 'Invalid benefit limit' });
        if (db.employees.some((e) => e.companyId === s.tenantId && e.name.toLowerCase() === r.name.trim().toLowerCase() && e.status === 'ACTIVE')) return skipped.push({ line, reason: 'Employee already exists' });
        db.employees.push({ id: `EMP-${db.meta.nextEmp++}`, companyId: s.tenantId, name: r.name.trim(), department: r.department.trim(), position: r.position?.trim() ?? '', quota: round2(r.quota), status: 'ACTIVE' });
        created++;
      });
    });
    return delay({ created, skipped });
  },

  offboardEmployee: async (s: Scope, id: string): Promise<Employee> => {
    assertRole(s, ['COMPANY']);
    const e = mutate((db) => {
      const emp = db.employees.find((x) => x.id === id && x.companyId === s.tenantId);
      if (!emp) throw new ApiError('Employee not found', 404, 'NOT_FOUND');
      if (emp.status !== 'ACTIVE') throw new ApiError('This employee has already been offboarded');
      emp.status = usedOf(db, emp.id) > 0 ? 'OFFBOARDED_PENDING' : 'OFFBOARDED_SETTLED';
      emp.offboardedAt = ymd(new Date());
      return emp;
    });
    return delay(e);
  },

  settleEmployee: async (s: Scope, id: string): Promise<Employee> => {
    assertRole(s, ['COMPANY']);
    const e = mutate((db) => {
      const emp = db.employees.find((x) => x.id === id && x.companyId === s.tenantId);
      if (!emp) throw new ApiError('Employee not found', 404, 'NOT_FOUND');
      if (emp.status !== 'OFFBOARDED_PENDING') throw new ApiError('This employee has no outstanding purchases');
      emp.status = 'OFFBOARDED_SETTLED';
      return emp;
    });
    return delay(e);
  },

  // ---- Catálogo (rol PHARMACY gestiona; ADMIN consulta) ----
  products: (s: Scope): Promise<Product[]> => {
    assertRole(s, ['PHARMACY', 'ADMIN']);
    const d = getDb();
    return delay(d.products.filter((p) => visiblePharmacy(s, p.pharmacyId)));
  },

  saveProduct: async (s: Scope, input: { id: string; price: number; stock: number; active: boolean }): Promise<Product> => {
    assertRole(s, ['PHARMACY']);
    if (!(input.price > 0)) throw new ApiError('Price must be greater than zero');
    if (!(input.stock >= 0) || !Number.isInteger(input.stock)) throw new ApiError('El stock debe ser un entero mayor o igual a cero');
    const p = mutate((db) => {
      const prod = db.products.find((x) => x.id === input.id && x.pharmacyId === s.tenantId);
      if (!prod) throw new ApiError('Product not found', 404, 'NOT_FOUND');
      Object.assign(prod, { price: round2(input.price), stock: input.stock, active: input.active });
      return prod;
    });
    return delay(p);
  },

  // ---- Consumos ----
  consumptions: (s: Scope): Promise<ConsumptionView[]> => {
    assertRole(s, ['PHARMACY', 'COMPANY']);
    const d = getDb();
    return delay(scopedConsumptions(d, s).sort((a, b) => b.date.localeCompare(a.date)).map((c) => consumptionView(d, c)));
  },

  /** Datos para el formulario de registro de la farmacia: empleados elegibles, sucursales y productos. */
  consumptionForm: (s: Scope) => {
    assertRole(s, ['PHARMACY']);
    const d = getDb();
    const companyIds = d.agreements.filter((a) => a.pharmacyId === s.tenantId && a.status === 'ACTIVE').map((a) => a.companyId);
    const employees = d.employees.filter((e) => companyIds.includes(e.companyId)).map((e) => ({ ...employeeView(d, e), companyName: nameOfCompany(d, e.companyId) }));
    return delay({
      employees,
      branches: d.branches.filter((b) => b.pharmacyId === s.tenantId && b.active),
      products: d.products.filter((p) => p.pharmacyId === s.tenantId && p.active)
    });
  },

  registerConsumption: async (s: Scope, input: { employeeId: string; branchId: string; lines: { productId: string; qty: number }[]; prescriptionVerified: boolean }): Promise<ConsumptionView> => {
    assertRole(s, ['PHARMACY']);
    const view = mutate((db) => {
      const emp = db.employees.find((e) => e.id === input.employeeId);
      if (!emp) throw new ApiError('Select an employee', 400, 'EMPLOYEE_REQUIRED');
      if (emp.status !== 'ACTIVE') throw new ApiError(`${emp.name} has been offboarded: new purchases are not allowed`, 409, 'EMPLOYEE_OFFBOARDED');
      const agreement = db.agreements.find((a) => a.companyId === emp.companyId && a.pharmacyId === s.tenantId && a.status === 'ACTIVE');
      if (!agreement) throw new ApiError('There is no active agreement between your pharmacy and the employee’s company', 409, 'NO_AGREEMENT');
      const branch = db.branches.find((b) => b.id === input.branchId && b.pharmacyId === s.tenantId && b.active);
      if (!branch) throw new ApiError('Select a valid branch', 400, 'BRANCH_REQUIRED');
      const lines = input.lines.filter((l) => l.productId && l.qty > 0);
      if (lines.length === 0) throw new ApiError('Add at least one product', 400, 'ITEMS_REQUIRED');
      const items = lines.map((l) => {
        const prod = db.products.find((p) => p.id === l.productId && p.pharmacyId === s.tenantId && p.active);
        if (!prod) throw new ApiError('Product is not available in your pharmacy catalog', 400, 'PRODUCT_INVALID');
        if (!Number.isInteger(l.qty)) throw new ApiError('Quantity must be a whole number');
        if (prod.stock < l.qty) throw new ApiError(`Insufficient stock for ${prod.name} (disponible: ${prod.stock})`, 409, 'STOCK');
        return { prod, qty: l.qty };
      });
      if (items.some((i) => i.prod.requiresPrescription) && !input.prescriptionVerified) throw new ApiError('This order includes prescription products. Confirm that the prescriptions have been verified.', 422, 'PRESCRIPTION');
      const total = round2(items.reduce((x, i) => x + i.prod.price * i.qty, 0));
      const ev = employeeView(db, emp);
      const remaining = round2(ev.effectiveQuota - ev.used);
      if (reconciliationLocked(db, emp.companyId, currentPeriod())) throw new ApiError('The company period has already been reconciled and is closed', 409, 'PERIOD_LOCKED');
      if (total > remaining) throw new ApiError(`Insufficient benefit limit: available ${money(Math.max(remaining, 0))}, purchase ${money(total)}`, 409, 'QUOTA_EXCEEDED');
      items.forEach((i) => (i.prod.stock -= i.qty));
      const now = new Date();
      const c: Consumption = {
        id: `TX-${db.meta.nextTx++}`, companyId: emp.companyId, pharmacyId: s.tenantId, branchId: branch.id, employeeId: emp.id,
        items: items.map((i) => ({ productId: i.prod.id, name: i.prod.name, category: i.prod.category, qty: i.qty, unitPrice: i.prod.price })),
        total, date: now.toISOString(), period: periodOf(now), status: 'VALIDATED', registeredBy: s.fullName.split('·')[0].trim()
      };
      db.consumptions.push(c);
      return consumptionView(db, c);
    });
    return delay(view);
  },

  voidConsumption: async (s: Scope, id: string, reason: string): Promise<void> => {
    assertRole(s, ['PHARMACY']);
    if (reason.trim().length < 5) throw new ApiError('Enter a reason for voiding (at least 5 characters)');
    mutate((db) => {
      const c = db.consumptions.find((x) => x.id === id && x.pharmacyId === s.tenantId);
      if (!c) throw new ApiError('Purchase not found', 404, 'NOT_FOUND');
      if (c.status === 'VOIDED') throw new ApiError('This purchase has already been voided');
      if (reconciliationLocked(db, c.companyId, c.period)) throw new ApiError('Cannot void this purchase because the period has already been reconciled', 409, 'PERIOD_LOCKED');
      c.status = 'VOIDED';
      c.voidReason = reason.trim();
      c.items.forEach((i) => {
        const prod = db.products.find((p) => p.id === i.productId);
        if (prod) prod.stock += i.qty;
      });
    });
    return delay(undefined, 150);
  },

  // ---- Conciliación (rol COMPANY) ----
  reconciliation: (s: Scope, period = currentPeriod()): Promise<ReconciliationSummary> => {
    assertRole(s, ['COMPANY']);
    const d = getDb();
    const record = d.reconciliations.find((r) => r.companyId === s.tenantId && r.period === period) ?? { id: `REC-${period}`, companyId: s.tenantId, period, status: 'DRAFT' as const };
    const tickets = d.consumptions.filter((c) => c.companyId === s.tenantId && c.period === period && c.status === 'VALIDATED');
    const rows = d.employees.filter((e) => e.companyId === s.tenantId).map((e) => {
      const mine = tickets.filter((t) => t.employeeId === e.id);
      const consumed = round2(mine.reduce((x, t) => x + t.total, 0));
      const action: 'DEDUCT' | 'SETTLEMENT' | 'NONE' = consumed === 0 ? 'NONE' : e.status === 'ACTIVE' ? 'DEDUCT' : 'SETTLEMENT';
      return { employeeId: e.id, employeeName: e.name, department: e.department, employmentStatus: e.status, tickets: mine.length, consumed, quota: e.quota, action };
    }).filter((r) => r.action !== 'NONE').sort((a, b) => b.consumed - a.consumed);
    const deductible = round2(rows.filter((r) => r.action === 'DEDUCT').reduce((x, r) => x + r.consumed, 0));
    const settlement = round2(rows.filter((r) => r.action === 'SETTLEMENT').reduce((x, r) => x + r.consumed, 0));
    const byPharmacy = sumBy(tickets, (t) => nameOfPharmacy(d, t.pharmacyId), (t) => t.total).map((x) => ({
      pharmacyName: x.label, amount: x.value, tickets: tickets.filter((t) => nameOfPharmacy(d, t.pharmacyId) === x.label).length
    }));
    const history = d.reconciliations.filter((r) => r.companyId === s.tenantId && r.status === 'APPROVED').sort((a, b) => b.period.localeCompare(a.period)).slice(0, 6)
      .map((r) => ({ period: r.period, consumed: r.totalDeducted ?? 0, tickets: r.ticketsCount ?? 0, status: r.status }));
    return delay({ period, record, rows, totals: { consumed: round2(deductible + settlement), deductible, settlement, tickets: tickets.length }, byPharmacy, history });
  },

  approveReconciliation: async (s: Scope, period = currentPeriod()): Promise<void> => {
    assertRole(s, ['COMPANY']);
    mutate((db) => {
      const tickets = db.consumptions.filter((c) => c.companyId === s.tenantId && c.period === period && c.status === 'VALIDATED');
      const total = round2(tickets.reduce((x, t) => x + t.total, 0));
      let rec = db.reconciliations.find((r) => r.companyId === s.tenantId && r.period === period);
      if (rec?.status === 'APPROVED') throw new ApiError('Reconciliation for this period has already been approved', 409, 'CONFLICT');
      if (tickets.length === 0) throw new ApiError('There are no purchases to reconcile for this period');
      if (!rec) {
        rec = { id: `REC-${period}-${s.tenantId}`, companyId: s.tenantId, period, status: 'DRAFT' };
        db.reconciliations.push(rec);
      }
      Object.assign(rec, { status: 'APPROVED', approvedBy: s.fullName.split('·')[0].trim(), approvedAt: new Date().toISOString(), totalDeducted: total, ticketsCount: tickets.length });
    });
    return delay(undefined, 300);
  },

  // ---- Campañas ----
  campaigns: (s: Scope): Promise<CampaignView[]> => {
    const d = getDb();
    return delay(d.campaigns.filter((c) => visiblePair(s, c.companyId, c.pharmacyId)).map((c) => campaignView(d, c)));
  },

  /** Contrapartes con convenio activo (para proponer campañas). */
  campaignCounterparts: (s: Scope): { id: string; name: string }[] => {
    const d = getDb();
    if (s.role === 'COMPANY') return d.agreements.filter((a) => a.companyId === s.tenantId && a.status === 'ACTIVE').map((a) => ({ id: a.pharmacyId, name: nameOfPharmacy(d, a.pharmacyId) }));
    if (s.role === 'PHARMACY') return d.agreements.filter((a) => a.pharmacyId === s.tenantId && a.status === 'ACTIVE').map((a) => ({ id: a.companyId, name: nameOfCompany(d, a.companyId) }));
    return [];
  },

  createCampaign: async (s: Scope, input: { name: string; description: string; counterpartId: string; startDate: string; endDate: string; category: string; bonusQuota: number }): Promise<Campaign> => {
    assertRole(s, ['COMPANY', 'PHARMACY']);
    if (input.name.trim().length < 4) throw new ApiError('Name must contain at least 4 characters');
    if (!input.counterpartId) throw new ApiError('Select the organization for this campaign');
    if (!input.startDate || !input.endDate || input.endDate < input.startDate) throw new ApiError('Check the agreement dates');
    if (!(input.bonusQuota > 0)) throw new ApiError('Additional benefit limit must be greater than zero');
    if (!input.category) throw new ApiError('Select an eligible category');
    const c = mutate((db) => {
      const companyId = s.role === 'COMPANY' ? s.tenantId : input.counterpartId;
      const pharmacyId = s.role === 'PHARMACY' ? s.tenantId : input.counterpartId;
      if (!db.agreements.some((a) => a.companyId === companyId && a.pharmacyId === pharmacyId && a.status === 'ACTIVE')) throw new ApiError('There is no active agreement with that organization', 409, 'NO_AGREEMENT');
      const camp: Campaign = {
        id: `CMP-${new Date().getFullYear()}-${String(db.meta.nextCmp++).padStart(2, '0')}`, name: input.name.trim(), description: input.description.trim(), companyId, pharmacyId,
        proposedBy: s.role as 'COMPANY' | 'PHARMACY', startDate: input.startDate, endDate: input.endDate, category: input.category, bonusQuota: round2(input.bonusQuota),
        benefitRule: `+${money(input.bonusQuota)} additional benefit limit in the category ${input.category}`,
        companyApproved: s.role === 'COMPANY', pharmacyApproved: s.role === 'PHARMACY', status: 'PENDING_APPROVAL'
      };
      db.campaigns.push(camp);
      return camp;
    });
    return delay(c);
  },

  respondCampaign: async (s: Scope, id: string, approve: boolean): Promise<Campaign> => {
    assertRole(s, ['COMPANY', 'PHARMACY']);
    const c = mutate((db) => {
      const camp = db.campaigns.find((x) => x.id === id && visiblePair(s, x.companyId, x.pharmacyId));
      if (!camp) throw new ApiError('Campaign not found', 404, 'NOT_FOUND');
      if (camp.status !== 'PENDING_APPROVAL') throw new ApiError('This campaign is no longer awaiting approval', 409, 'CONFLICT');
      if (camp.proposedBy === s.role) throw new ApiError('The proposal must be approved by the other organization', 403, 'FORBIDDEN');
      if (!approve) {
        camp.status = 'REJECTED';
        return camp;
      }
      if (s.role === 'COMPANY') camp.companyApproved = true;
      else camp.pharmacyApproved = true;
      if (camp.companyApproved && camp.pharmacyApproved) camp.status = 'ACTIVE';
      return camp;
    });
    return delay(c);
  },

  closeCampaign: async (s: Scope, id: string): Promise<Campaign> => {
    assertRole(s, ['COMPANY', 'PHARMACY', 'ADMIN']);
    const c = mutate((db) => {
      const camp = db.campaigns.find((x) => x.id === id && visiblePair(s, x.companyId, x.pharmacyId));
      if (!camp) throw new ApiError('Campaign not found', 404, 'NOT_FOUND');
      if (camp.status !== 'ACTIVE') throw new ApiError('Only active campaigns can be closed', 409, 'CONFLICT');
      camp.status = 'CLOSED';
      camp.closedAt = ymd(new Date());
      return camp;
    });
    return delay(c);
  },

  // ---- Reports ----
  reports: (s: Scope, kind: string): Promise<ReportDataset> => {
    const d = getDb();
    const p = currentPeriod();
    const stamp = ymd(new Date());
    const tx = (rows: Consumption[]) => rows.map((c) => [c.id, ymd(new Date(c.date)), nameOfCompany(d, c.companyId), nameOfPharmacy(d, c.pharmacyId), d.branches.find((b) => b.id === c.branchId)?.name ?? '', d.employees.find((e) => e.id === c.employeeId)?.name ?? '', c.items.map((i) => `${i.qty}x ${i.name}`).join(' | '), c.total, c.status === 'VALIDATED' ? 'Validado' : 'Anulado']);
    const txHeaders = ['Ticket', 'Date', 'Company', 'Pharmacy', 'Branch', 'Employee', 'Details', 'Total (USD)', 'Status'];

    if (kind === 'consumos') {
      assertRole(s, ['PHARMACY', 'COMPANY']);
      return delay({ title: 'Purchases for the period', filename: `purchases_${p}_${stamp}.csv`, headers: txHeaders, rows: tx(scopedConsumptions(d, s).filter((c) => c.period === p)) });
    }
    if (kind === 'conciliacion-nomina') {
      assertRole(s, ['COMPANY']);
      const rows = d.employees.filter((e) => e.companyId === s.tenantId).map((e) => ({ e, used: usedOf(d, e.id) })).filter((x) => x.used > 0)
        .map(({ e, used }) => [e.id, e.name, e.department, e.quota, used, e.status === 'ACTIVE' ? 'Deduct through payroll' : 'Settle in final payroll']);
      return delay({ title: 'Payroll file', filename: `conciliacion_nomina_${p}_${stamp}.csv`, headers: ['ID', 'Employee', 'Department', 'Base benefit limit (USD)', 'Used (USD)', 'Action'], rows });
    }
    if (kind === 'desvinculados') {
      assertRole(s, ['COMPANY']);
      const rows = d.employees.filter((e) => e.companyId === s.tenantId && e.status === 'OFFBOARDED_PENDING').map((e) => [e.id, e.name, e.department, e.offboardedAt ?? '', usedOf(d, e.id)]);
      return delay({ title: 'Offboarded employees with open balances', filename: `offboarded_employees_${stamp}.csv`, headers: ['ID', 'Employee', 'Department', 'Offboarding date', 'Outstanding purchases (USD)'], rows });
    }
    if (kind === 'productos-top') {
      assertRole(s, ['PHARMACY']);
      const m = new Map<string, { qty: number; amount: number; cat: string }>();
      scopedConsumptions(d, s).filter((c) => c.period === p && c.status === 'VALIDATED').forEach((c) => c.items.forEach((i) => { const x = m.get(i.name) ?? { qty: 0, amount: 0, cat: i.category }; x.qty += i.qty; x.amount += i.qty * i.unitPrice; m.set(i.name, x); }));
      const rows = Array.from(m, ([n, x]) => [n, x.cat, x.qty, round2(x.amount)]).sort((a, b) => Number(b[2]) - Number(a[2]));
      return delay({ title: 'Top dispensed products', filename: `top_products_${p}_${stamp}.csv`, headers: ['Product', 'Category', 'Units', 'Amount (USD)'], rows });
    }
    if (kind === 'pendiente-conciliacion') {
      assertRole(s, ['PHARMACY']);
      return delay({ title: 'Purchases pending reconciliation', filename: `pending_reconciliation_${stamp}.csv`, headers: txHeaders, rows: tx(scopedConsumptions(d, s).filter((c) => c.status === 'VALIDATED' && !reconciliationLocked(d, c.companyId, c.period))) });
    }
    if (kind === 'convenios') {
      assertRole(s, ['ADMIN']);
      return delay({ title: 'Agreements', filename: `agreements_${stamp}.csv`, headers: ['Code', 'Company', 'Pharmacy', 'Branches', 'Monthly benefit limit (USD)', 'Start date', 'End date', 'Status'], rows: d.agreements.map((a) => { const v = agreementView(d, a); return [a.id, v.companyName, v.pharmacyName, v.branchesCount, a.defaultQuota, a.startDate, a.endDate, a.status]; }) });
    }
    if (kind === 'resumen-plataforma') {
      assertRole(s, ['ADMIN']);
      const rows: (string | number)[][] = [];
      for (let i = 5; i >= 0; i--) {
        const per = shiftPeriod(p, -i);
        const h = d.history.filter((x) => x.period === per);
        const consumed = i === 0 ? round2(d.consumptions.filter((c) => c.period === p && c.status === 'VALIDATED').reduce((x, c) => x + c.total, 0)) : round2(h.reduce((x, r) => x + r.consumed, 0));
        const tickets = i === 0 ? d.consumptions.filter((c) => c.period === p && c.status === 'VALIDATED').length : h.reduce((x, r) => x + r.tickets, 0);
        rows.push([per, tickets, consumed]);
      }
      return delay({ title: 'Platform overview', filename: `platform_summary_${stamp}.csv`, headers: ['Period', 'Transactions', 'Purchases (USD)'], rows });
    }
    throw new ApiError('This report is not available for your role', 403, 'FORBIDDEN');
  }
};
