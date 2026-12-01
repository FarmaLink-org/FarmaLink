/**
 * ============================================================================
 *  DATOS SIMULADOS (MOCK) — NO PROVIENEN DE NINGÚN MICROSERVICIO REAL
 * ============================================================================
 * Semilla determinista (siempre los mismos datos) anclada al mes actual para que
 * la demostración se vea "viva". Refleja el modelo de los scripts SQL de /database.
 */
import type {
  Agreement, Branch, Campaign, Company, Consumption, ConsumptionItem, Employee, EmploymentStatus,
  Pharmacy, Product, Reconciliation
} from '../types/farmalink';
import { periodOf, round2, shiftPeriod, ymd } from '../utils/format';

export const SCHEMA_VERSION = 1;

export interface HistoryRow {
  companyId: string;
  pharmacyId: string;
  period: string;
  consumed: number;
  tickets: number;
}

export interface MockDb {
  meta: { schema: number; seedPeriod: string; nextTx: number; nextAgr: number; nextCmp: number; nextEmp: number; nextBranch: number; nextProd: number };
  companies: Company[];
  pharmacies: Pharmacy[];
  branches: Branch[];
  agreements: Agreement[];
  employees: Employee[];
  products: Product[];
  consumptions: Consumption[];
  reconciliations: Reconciliation[];
  history: HistoryRow[];
  campaigns: Campaign[];
}

function rng(seed: number) {
  let s = seed;
  return () => {
    s |= 0;
    s = (s + 0x6d2b79f5) | 0;
    let t = Math.imul(s ^ (s >>> 15), 1 | s);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

const COMPANIES: Company[] = [
  { id: 'COMP-001', name: 'Andina Corporate S.A.', ruc: '1790012345001', sector: 'Corporate services', contactName: 'Carlos Zambrano', contactEmail: 'rrhh@empresa.local' },
  { id: 'COMP-002', name: 'Valley Logistics Ltd.', ruc: '1791234567001', sector: 'Logistics and transportation', contactName: 'Mariela Fuentes', contactEmail: 'talento@logvalle.example' },
  { id: 'COMP-003', name: 'Pichincha Textiles S.A.', ruc: '1792345678001', sector: 'Manufacturing', contactName: 'Iván Corral', contactEmail: 'nomina@textilespichincha.example' },
  { id: 'COMP-004', name: 'Cumbre Construction S.A.', ruc: '1793456789001', sector: 'Construction', contactName: 'Ana Belén Ruiz', contactEmail: 'rrhh@cumbre.example' }
];

const PHARMACIES: Pharmacy[] = [
  { id: 'PHARM-001', name: 'Central Health Pharmacies', ruc: '1790987654001', contactName: 'Valeria Andrade', contactEmail: 'farmacia@farmalink.local' },
  { id: 'PHARM-002', name: 'Cruz Verde North Pharmacy', ruc: '1791876543001', contactName: 'Héctor Pinto', contactEmail: 'convenios@cruzverdenorte.example' },
  { id: 'PHARM-003', name: 'Healthy Life Pharmacies', ruc: '1792765432001', contactName: 'Lorena Vásquez', contactEmail: 'corporativo@vidasana.example' }
];

const BRANCHES: Branch[] = [
  { id: 'BR-001', pharmacyId: 'PHARM-001', name: 'Downtown Branch #1', city: 'Quito', address: 'Av. Amazonas N24-15 y Colón', active: true },
  { id: 'BR-002', pharmacyId: 'PHARM-001', name: 'North Branch #2', city: 'Quito', address: 'Av. de los Shyris N35-20', active: true },
  { id: 'BR-003', pharmacyId: 'PHARM-001', name: 'South Branch #3', city: 'Quito', address: 'Av. Maldonado S12-45', active: true },
  { id: 'BR-004', pharmacyId: 'PHARM-001', name: 'Valley Branch #4', city: 'Sangolquí', address: 'Av. General Enríquez 512', active: true },
  { id: 'BR-005', pharmacyId: 'PHARM-002', name: 'Norte Overview', city: 'Quito', address: 'Av. Eloy Alfaro N40-12', active: true },
  { id: 'BR-006', pharmacyId: 'PHARM-002', name: 'La Carolina', city: 'Quito', address: 'Av. Naciones Unidas E10-44', active: true },
  { id: 'BR-007', pharmacyId: 'PHARM-002', name: 'Cumbayá', city: 'Quito', address: 'Av. Interoceánica km 12', active: true },
  { id: 'BR-008', pharmacyId: 'PHARM-003', name: 'La Mariscal', city: 'Quito', address: 'Calle Reina Victoria N23-30', active: true },
  { id: 'BR-009', pharmacyId: 'PHARM-003', name: 'Los Chillos', city: 'Sangolquí', address: 'Av. Ilaló 220', active: true }
];

const AGREEMENTS_BASE: Omit<Agreement, 'startDate' | 'endDate'>[] = [
  { id: 'CONV-001', companyId: 'COMP-001', pharmacyId: 'PHARM-001', defaultQuota: 150, status: 'ACTIVE', notes: 'Main agreement with payroll deductions.' },
  { id: 'CONV-002', companyId: 'COMP-002', pharmacyId: 'PHARM-002', defaultQuota: 120, status: 'PENDING_REVIEW', notes: 'Pending legal review and payroll setup.' },
  { id: 'CONV-003', companyId: 'COMP-001', pharmacyId: 'PHARM-003', defaultQuota: 100, status: 'ACTIVE', notes: 'Additional coverage in Los Chillos and La Mariscal.' },
  { id: 'CONV-004', companyId: 'COMP-003', pharmacyId: 'PHARM-001', defaultQuota: 90, status: 'ACTIVE', notes: 'Includes occupational health campaigns.' },
  { id: 'CONV-005', companyId: 'COMP-004', pharmacyId: 'PHARM-002', defaultQuota: 80, status: 'SUSPENDED', notes: 'Suspended due to an overdue reconciliation from the previous quarter.' }
];

const PRODUCTS_BASE: { name: string; category: string; price: number; rx: boolean }[] = [
  { name: 'Paracetamol 500 mg x20', category: 'Pain relief', price: 2.8, rx: false },
  { name: 'Ibuprofeno 400 mg x20', category: 'Pain relief', price: 4.2, rx: false },
  { name: 'Diclofenaco gel 60 g', category: 'Pain relief', price: 5.3, rx: false },
  { name: 'Amoxicilina 500 mg x12', category: 'Antibiotics', price: 7.9, rx: true },
  { name: 'Loratadina 10 mg x10', category: 'Allergy relief', price: 3.5, rx: false },
  { name: 'Omeprazol 20 mg x14', category: 'Gastrointestinal', price: 5.6, rx: false },
  { name: 'Fruit-flavored oral rehydration solution', category: 'Gastrointestinal', price: 1.9, rx: false },
  { name: 'Vitamina C 1 g efervescente x10', category: 'Vitamins', price: 6.4, rx: false },
  { name: 'Vitamin B complex x30', category: 'Vitamins', price: 8.9, rx: false },
  { name: 'Adult multivitamin x30', category: 'Vitamins', price: 14.9, rx: false },
  { name: 'Cold and flu syrup 120 ml', category: 'Respiratory care', price: 7.2, rx: false },
  { name: 'Salbutamol inhaler 100 mcg', category: 'Respiratory care', price: 6.8, rx: true },
  { name: 'Antiseptic alcohol 500 ml', category: 'First aid', price: 2.6, rx: false },
  { name: 'Surgical masks x50', category: 'First aid', price: 4.5, rx: false },
  { name: 'Digital thermometer', category: 'Medical devices', price: 9.8, rx: false },
  { name: 'Upper-arm blood pressure monitor', category: 'Medical devices', price: 38, rx: false },
  { name: 'Blood glucose meter with 10 strips', category: 'Medical devices', price: 24.5, rx: false },
  { name: 'SPF 50 sunscreen', category: 'Dermocosmetics', price: 16.5, rx: false },
  { name: 'Atorvastatina 20 mg x30', category: 'Cardiometabolic care', price: 11.2, rx: true },
  { name: 'Metformina 850 mg x30', category: 'Cardiometabolic care', price: 6.1, rx: true }
];

interface EmpSeed { id: string; companyId: string; name: string; dept: string; pos: string; quota: number; status: EmploymentStatus; pct: number }

const EMPLOYEES_SEED: EmpSeed[] = [
  { id: 'EMP-101', companyId: 'COMP-001', name: 'Camila Paredes', dept: 'Operations', pos: 'Operations analyst', quota: 150, status: 'ACTIVE', pct: 63 },
  { id: 'EMP-102', companyId: 'COMP-001', name: 'Diego Mendoza', dept: 'Logistics', pos: 'Logistics coordinator', quota: 150, status: 'OFFBOARDED_PENDING', pct: 36 },
  { id: 'EMP-103', companyId: 'COMP-001', name: 'Andrea Villacís', dept: 'Finance', pos: 'Accountant', quota: 150, status: 'ACTIVE', pct: 92 },
  { id: 'EMP-104', companyId: 'COMP-001', name: 'Javier Rosero', dept: 'Technology', pos: 'Developer', quota: 150, status: 'ACTIVE', pct: 99 },
  { id: 'EMP-105', companyId: 'COMP-001', name: 'Paola Játiva', dept: 'Human Resources', pos: 'Payroll analyst', quota: 150, status: 'ACTIVE', pct: 35 },
  { id: 'EMP-106', companyId: 'COMP-001', name: 'Santiago Ayala', dept: 'Ventas', pos: 'Sales executive', quota: 150, status: 'ACTIVE', pct: 71 },
  { id: 'EMP-107', companyId: 'COMP-001', name: 'Mónica Chiliquinga', dept: 'Operations', pos: 'Supervisor', quota: 150, status: 'ACTIVE', pct: 88 },
  { id: 'EMP-108', companyId: 'COMP-001', name: 'Esteban Cevallos', dept: 'Logistics', pos: 'Warehouse associate', quota: 150, status: 'ACTIVE', pct: 12 },
  { id: 'EMP-109', companyId: 'COMP-001', name: 'Gabriela Montalvo', dept: 'Finance', pos: 'Treasurer', quota: 150, status: 'ACTIVE', pct: 55 },
  { id: 'EMP-110', companyId: 'COMP-001', name: 'Ricardo Tapia', dept: 'Technology', pos: 'Technical support', quota: 150, status: 'ACTIVE', pct: 0 },
  { id: 'EMP-111', companyId: 'COMP-001', name: 'Fernanda Lasso', dept: 'Ventas', pos: 'Sales manager', quota: 150, status: 'ACTIVE', pct: 97 },
  { id: 'EMP-112', companyId: 'COMP-001', name: 'Luis Almeida', dept: 'Operations', pos: 'Operator', quota: 150, status: 'OFFBOARDED_PENDING', pct: 24 },
  { id: 'EMP-113', companyId: 'COMP-001', name: 'Karla Benítez', dept: 'Human Resources', pos: 'Assistant', quota: 150, status: 'ACTIVE', pct: 47 },
  { id: 'EMP-114', companyId: 'COMP-001', name: 'Marco Salazar', dept: 'Ventas', pos: 'Sales executive', quota: 150, status: 'OFFBOARDED_SETTLED', pct: 0 },
  { id: 'EMP-201', companyId: 'COMP-002', name: 'Natalia Cabezas', dept: 'Dispatch', pos: 'Coordinadora', quota: 120, status: 'ACTIVE', pct: 0 },
  { id: 'EMP-202', companyId: 'COMP-002', name: 'Óscar Terán', dept: 'Fleet', pos: 'Fleet manager', quota: 120, status: 'ACTIVE', pct: 0 },
  { id: 'EMP-203', companyId: 'COMP-002', name: 'Pamela Rueda', dept: 'Administration', pos: 'Assistant', quota: 120, status: 'ACTIVE', pct: 0 },
  { id: 'EMP-204', companyId: 'COMP-002', name: 'Fabián Cruz', dept: 'Dispatch', pos: 'Operator', quota: 120, status: 'ACTIVE', pct: 0 },
  { id: 'EMP-301', companyId: 'COMP-003', name: 'Rocío Guamán', dept: 'Production', pos: 'Production operator', quota: 90, status: 'ACTIVE', pct: 40 },
  { id: 'EMP-302', companyId: 'COMP-003', name: 'Henry Toapanta', dept: 'Production', pos: 'Line manager', quota: 90, status: 'ACTIVE', pct: 75 },
  { id: 'EMP-303', companyId: 'COMP-003', name: 'Silvia Cando', dept: 'Design', pos: 'Designer', quota: 90, status: 'ACTIVE', pct: 20 },
  { id: 'EMP-304', companyId: 'COMP-003', name: 'Wilson Quishpe', dept: 'Maintenance', pos: 'Technician', quota: 90, status: 'ACTIVE', pct: 98 },
  { id: 'EMP-305', companyId: 'COMP-003', name: 'Daniela Yánez', dept: 'Administration', pos: 'Analyst', quota: 90, status: 'ACTIVE', pct: 55 },
  { id: 'EMP-306', companyId: 'COMP-003', name: 'Byron Molina', dept: 'Quality', pos: 'Inspector', quota: 90, status: 'ACTIVE', pct: 10 },
  { id: 'EMP-401', companyId: 'COMP-004', name: 'Jonathan Peña', dept: 'Construction', pos: 'Site manager', quota: 80, status: 'ACTIVE', pct: 0 },
  { id: 'EMP-402', companyId: 'COMP-004', name: 'Alexandra Mora', dept: 'Administration', pos: 'Administrative assistant', quota: 80, status: 'ACTIVE', pct: 0 },
  { id: 'EMP-403', companyId: 'COMP-004', name: 'Cristian Vera', dept: 'Construction', pos: 'Maestro de obra', quota: 80, status: 'ACTIVE', pct: 0 }
];

const CASHIERS = ['Valeria Andrade', 'Mateo Cárdenas', 'Lucía Ortega'];

export function buildSeed(now: Date = new Date()): MockDb {
  const rand = rng(20261128);
  const pick = <T,>(arr: T[]): T => arr[Math.floor(rand() * arr.length)];
  const period = periodOf(now);
  const monthStart = new Date(now.getFullYear(), now.getMonth(), 1);
  const monthEnd = new Date(now.getFullYear(), now.getMonth() + 1, 0);

  // Convenios con vigencia de 12 meses centrada en el año actual
  const agreements: Agreement[] = AGREEMENTS_BASE.map((a) => ({
    ...a,
    startDate: ymd(new Date(now.getFullYear(), 0, 1)),
    endDate: ymd(new Date(now.getFullYear(), 11, 31))
  }));

  // Productos por farmacia
  const products: Product[] = [];
  let prodN = 1;
  for (const ph of PHARMACIES) {
    PRODUCTS_BASE.forEach((p, i) => {
      products.push({
        id: `PR-${String(prodN).padStart(4, '0')}`,
        pharmacyId: ph.id,
        sku: `MED-${String(i + 1).padStart(3, '0')}`,
        name: p.name,
        category: p.category,
        price: p.price,
        stock: 8 + Math.floor(rand() * 110),
        requiresPrescription: p.rx,
        active: true
      });
      prodN++;
    });
  }
  // Stock bajo intencional para alertas de inventario
  const low = products.find((p) => p.pharmacyId === 'PHARM-001' && p.name.startsWith('Salbutamol'));
  if (low) low.stock = 4;
  const low2 = products.find((p) => p.pharmacyId === 'PHARM-001' && p.name.startsWith('Digital thermometer'));
  if (low2) low2.stock = 6;

  // Campañas
  const campaigns: Campaign[] = [
    {
      id: 'CMP-2026-01', name: 'Respiratory health and vitamins', description: 'Immune support for employees during cold and flu season.',
      companyId: 'COMP-001', pharmacyId: 'PHARM-001', proposedBy: 'COMPANY', startDate: ymd(monthStart), endDate: ymd(monthEnd),
      benefitRule: '+$30 de cupo adicional en la categoría Vitamins', category: 'Vitamins', bonusQuota: 30, companyApproved: true, pharmacyApproved: true, status: 'ACTIVE'
    },
    {
      id: 'CMP-2026-02', name: 'Preventive cardiometabolic screening', description: 'Access to blood pressure monitors and glucose meters with an additional benefit limit for operations staff.',
      companyId: 'COMP-003', pharmacyId: 'PHARM-001', proposedBy: 'PHARMACY', startDate: ymd(new Date(now.getFullYear(), now.getMonth() + 1, 1)), endDate: ymd(new Date(now.getFullYear(), now.getMonth() + 1, 28)),
      benefitRule: '+$20 de cupo adicional en la categoría Medical devices', category: 'Medical devices', bonusQuota: 20, companyApproved: false, pharmacyApproved: true, status: 'PENDING_APPROVAL'
    },
    {
      id: 'CMP-2026-03', name: 'Skin care and sun protection', description: 'Dermocosmetics benefit for field sales teams.',
      companyId: 'COMP-001', pharmacyId: 'PHARM-003', proposedBy: 'COMPANY', startDate: ymd(new Date(now.getFullYear(), now.getMonth() + 1, 1)), endDate: ymd(new Date(now.getFullYear(), now.getMonth() + 1, 30)),
      benefitRule: '+$15 de cupo adicional en la categoría Dermocosmetics', category: 'Dermocosmetics', bonusQuota: 15, companyApproved: true, pharmacyApproved: false, status: 'PENDING_APPROVAL'
    },
    {
      id: 'CMP-2026-00', name: 'Flu vaccination drive', description: 'Campaign completed in the previous quarter.',
      companyId: 'COMP-001', pharmacyId: 'PHARM-001', proposedBy: 'PHARMACY', startDate: ymd(new Date(now.getFullYear(), now.getMonth() - 2, 1)), endDate: ymd(new Date(now.getFullYear(), now.getMonth() - 2, 28)),
      benefitRule: '+$25 de cupo adicional en la categoría Respiratory care', category: 'Respiratory care', bonusQuota: 25, companyApproved: true, pharmacyApproved: true, status: 'CLOSED', closedAt: ymd(new Date(now.getFullYear(), now.getMonth() - 1, 1))
    }
  ];
  const bonusByCompany = (cid: string) =>
    campaigns.filter((c) => c.status === 'ACTIVE' && c.companyId === cid).reduce((s, c) => s + c.bonusQuota, 0);

  const employees: Employee[] = EMPLOYEES_SEED.map((e) => ({
    id: e.id, companyId: e.companyId, name: e.name, department: e.dept, position: e.pos, quota: e.quota, status: e.status,
    offboardedAt: e.status === 'ACTIVE' ? undefined : ymd(new Date(now.getTime() - (e.status === 'OFFBOARDED_PENDING' ? 1 : 40) * 86400000))
  }));

  // Consumos del mes en curso (solo convenios ACTIVOS, respetando el cupo efectivo)
  const raw: Omit<Consumption, 'id'>[] = [];
  const dayMs = 86400000;
  const maxBack = Math.min(now.getDate() - 1, 27);
  for (const e of EMPLOYEES_SEED) {
    if (e.pct <= 0) continue;
    const pairs = agreements.filter((a) => a.companyId === e.companyId && a.status === 'ACTIVE');
    if (pairs.length === 0) continue;
    const target = ((e.quota + bonusByCompany(e.companyId)) * e.pct) / 100;
    let spent = 0;
    for (let guard = 0; guard < 80; guard++) {
      const remaining = round2(target - spent);
      if (remaining < 1.9) break;
      const ag = pairs.length > 1 ? (rand() < 0.7 ? pairs[0] : pairs[1]) : pairs[0];
      const catalog = products.filter((p) => p.pharmacyId === ag.pharmacyId && p.price <= remaining);
      if (catalog.length === 0) break;
      const items: ConsumptionItem[] = [];
      let ticketTotal = 0;
      const lines = 1 + Math.floor(rand() * 3);
      for (let l = 0; l < lines; l++) {
        const room = round2(remaining - ticketTotal);
        const opts = catalog.filter((p) => p.price <= room && !items.some((i) => i.productId === p.id));
        if (opts.length === 0) break;
        const prod = pick(opts);
        const qty = prod.price * 2 <= room && rand() < 0.3 ? 2 : 1;
        items.push({ productId: prod.id, name: prod.name, category: prod.category, qty, unitPrice: prod.price });
        ticketTotal = round2(ticketTotal + prod.price * qty);
      }
      if (items.length === 0) break;
      const branches = BRANCHES.filter((b) => b.pharmacyId === ag.pharmacyId);
      const back = Math.floor(rand() * (maxBack + 1));
      const offboarded = e.status === 'OFFBOARDED_PENDING';
      const when = new Date(now.getTime() - (offboarded ? Math.min(Math.max(back, 2), maxBack) : back) * dayMs);
      when.setHours(8 + Math.floor(rand() * 11), Math.floor(rand() * 60), 0, 0);
      const date = when > now ? new Date(now.getTime() - 3600000) : when;
      raw.push({
        companyId: e.companyId, pharmacyId: ag.pharmacyId, branchId: pick(branches).id, employeeId: e.id, items, total: ticketTotal,
        date: date.toISOString(), period: periodOf(date), status: 'VALIDATED', registeredBy: pick(CASHIERS)
      });
      spent = round2(spent + ticketTotal);
    }
  }
  raw.sort((a, b) => a.date.localeCompare(b.date));
  // Los tickets que cayeron en el mes anterior (por retroceso) se mantienen en su período real.
  let tx = 1001;
  const consumptions: Consumption[] = raw.map((r) => ({ ...r, id: `TX-${tx++}` }));

  // Historial agregado de los 5 meses anteriores (para tendencias y conciliaciones cerradas)
  const history: HistoryRow[] = [];
  const reconciliations: Reconciliation[] = [];
  for (const ag of agreements) {
    if (ag.status === 'PENDING_REVIEW') continue;
    const activeEmps = EMPLOYEES_SEED.filter((e) => e.companyId === ag.companyId && e.status === 'ACTIVE').length;
    const months = ag.status === 'SUSPENDED' ? [3, 4, 5] : [1, 2, 3, 4, 5];
    for (const back of months) {
      const p = shiftPeriod(period, -back);
      const consumed = round2(activeEmps * ag.defaultQuota * (0.42 + rand() * 0.3));
      history.push({ companyId: ag.companyId, pharmacyId: ag.pharmacyId, period: p, consumed, tickets: Math.round(consumed / 22) });
    }
  }
  const companiesWithHistory = Array.from(new Set(history.map((h) => h.companyId)));
  let recN = 1;
  for (const cid of companiesWithHistory) {
    const periods = Array.from(new Set(history.filter((h) => h.companyId === cid).map((h) => h.period)));
    for (const p of periods) {
      const rows = history.filter((h) => h.companyId === cid && h.period === p);
      reconciliations.push({
        id: `REC-${String(recN++).padStart(4, '0')}`, companyId: cid, period: p, status: 'APPROVED',
        approvedBy: COMPANIES.find((c) => c.id === cid)!.contactName, approvedAt: `${shiftPeriod(p, 1)}-03T10:00:00.000Z`,
        totalDeducted: round2(rows.reduce((s, r) => s + r.consumed, 0)), ticketsCount: rows.reduce((s, r) => s + r.tickets, 0)
      });
    }
    reconciliations.push({ id: `REC-${String(recN++).padStart(4, '0')}`, companyId: cid, period, status: 'DRAFT' });
  }

  return {
    meta: { schema: SCHEMA_VERSION, seedPeriod: period, nextTx: tx, nextAgr: 6, nextCmp: 4, nextEmp: 500, nextBranch: 10, nextProd: prodN },
    companies: COMPANIES.map((c) => ({ ...c })),
    pharmacies: PHARMACIES.map((p) => ({ ...p })),
    branches: BRANCHES.map((b) => ({ ...b })),
    agreements, employees, products, consumptions, reconciliations, history, campaigns
  };
}
