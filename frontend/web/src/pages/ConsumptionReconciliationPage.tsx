import React, { useEffect, useState } from 'react';
import { Ban, CheckCircle2, ChevronLeft, ChevronRight, Download, Plus, Receipt, ShoppingBag, Trash2 } from 'lucide-react';
import { useScope } from '../auth/AuthContext';
import { mockApi } from '../mocks/mockApi';
import { useMockQuery } from '../hooks/useMockQuery';
import { useApiQuery, useDebouncedValue } from '../hooks/useApiQuery';
import { consumptionApi, workforceApi } from '../services';
import type { EmployeeDto, PageResponse, PurchaseDto, PurchaseStatusDto } from '../types/api';
import { useRun } from '../hooks/useRun';
import { can } from '../config/permissions';
import { dateTime, downloadText, money, periodLabel, toCsv } from '../utils/format';
import { Alert, Badge, Button, Card, EmptyState, ErrorState, Field, PageHeader, SearchBox, SkeletonCards, TableSkeleton, Tabs } from '../components/ui/Primitives';
import { ConfirmDialog } from '../components/ui/Modal';
import { MockDataBadge, PurchaseStatusBadge, ReconciliationBadge } from '../components/ui/StatusBadges';
import { KpiCard } from '../components/ui/Kpi';
import { useToast } from '../components/ui/Toast';

// ------------------------------ Historial (real: Consumption service) ------------------------------
const PAGE_SIZE = 20;
const hasPending = (p: PageResponse<PurchaseDto> | null) => Boolean(p?.content.some((c) => c.status === 'PENDING'));

const History: React.FC<{ refreshKey: number }> = ({ refreshKey }) => {
  const { scope } = useScope();
  const canVoid = can(scope.role, 'consumption.void');
  const [employeeId, setEmployeeId] = useState('');
  const [status, setStatus] = useState<'ALL' | PurchaseStatusDto>('ALL');
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const [page, setPage] = useState(0);
  const employee = useDebouncedValue(employeeId);
  const [toVoid, setToVoid] = useState<PurchaseDto | null>(null);

  useEffect(() => setPage(0), [employee, status, from, to]);

  // El servidor limita por empresa/farmacia según el JWT; aquí solo enviamos los filtros del usuario.
  const q = useApiQuery(
    () => consumptionApi.listPurchases({ employeeId: employee || undefined, status: status === 'ALL' ? undefined : status, from: from || undefined, to: to || undefined, page, size: PAGE_SIZE }),
    [employee, status, from, to, page, refreshKey, scope.tenantId],
    { refreshMs: 4000, shouldPoll: hasPending } // mientras haya compras PENDING, se actualiza solo
  );
  const rows = q.data?.content ?? [];
  const totalPages = q.data?.totalPages ?? 0;
  const pending = hasPending(q.data);

  return (
    <Card flush>
      <div className="fl-toolbar">
        <SearchBox value={employeeId} onChange={setEmployeeId} placeholder="Employee ID (e.g. EMP-…)" />
        <select className="fl-select" style={{ width: 170 }} value={status} onChange={(e) => setStatus(e.target.value as 'ALL' | PurchaseStatusDto)} aria-label="Status">
          <option value="ALL">All</option><option value="PENDING">Pending</option><option value="CONFIRMED">Confirmed</option><option value="REJECTED">Rejected</option>
        </select>
        <input className="fl-input" type="date" style={{ width: 160 }} value={from} max={to || undefined} onChange={(e) => setFrom(e.target.value)} aria-label="From date" />
        <input className="fl-input" type="date" style={{ width: 160 }} value={to} min={from || undefined} onChange={(e) => setTo(e.target.value)} aria-label="To date" />
      </div>
      {pending && <div style={{ padding: '0 22px 10px' }}><Alert tone="info" title="Validating purchases">Some purchases are still being validated. This list refreshes automatically.</Alert></div>}
      {q.error && q.data && <div style={{ padding: '0 22px 10px' }}><Alert tone="warn" title="Could not refresh">{q.error}</Alert></div>}
      {q.loading ? <TableSkeleton /> : q.error && !q.data ? <div style={{ padding: 20 }}><ErrorState message={q.error} onRetry={q.refetch} /></div> : rows.length === 0 ? (
        <EmptyState icon={<Receipt size={26} />} title="No purchases found" message="Purchases will appear here once they are recorded." />
      ) : (
        <div className="fl-table-wrap">
          <table className="fl-table">
            <thead><tr><th>Ticket</th><th>Date</th><th>Employee</th><th>{scope.role === 'PHARMACY' ? 'Company' : 'Pharmacy'}</th><th>Details</th><th className="num">Total</th><th>Status</th>{canVoid && <th>Void <MockDataBadge /></th>}</tr></thead>
            <tbody>
              {rows.map((c) => (
                <tr key={c.id}>
                  <td className="fl-cell-main">{c.id}</td>
                  <td style={{ whiteSpace: 'nowrap' }}>{dateTime(c.occurredAt)}</td>
                  <td>{c.employeeId}<div className="fl-cell-sub">{c.branchId}</div></td>
                  <td>{scope.role === 'PHARMACY' ? c.companyId : c.pharmacyId}</td>
                  <td className="fl-cell-sub" style={{ maxWidth: 260 }}>{c.items.map((i) => `${i.qty}× ${i.name}`).join(', ')}</td>
                  <td className="num fl-strong">{money(c.total)}</td>
                  <td><PurchaseStatusBadge status={c.status} /></td>
                  {canVoid && <td>{c.status === 'CONFIRMED' && <Button size="sm" variant="ghost" icon={<Ban size={14} />} onClick={() => setToVoid(c)}>Void</Button>}</td>}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {rows.length > 0 && (
        <div className="fl-table-foot">
          <span>{q.data?.totalElements ?? 0} purchase(s) · page {page + 1} of {Math.max(totalPages, 1)}</span>
          <span className="fl-row">
            <Button size="sm" variant="ghost" icon={<ChevronLeft size={14} />} disabled={page === 0} onClick={() => setPage(page - 1)} aria-label="Previous page" />
            <Button size="sm" variant="ghost" icon={<ChevronRight size={14} />} disabled={page + 1 >= totalPages} onClick={() => setPage(page + 1)} aria-label="Next page" />
          </span>
        </div>
      )}
      {toVoid && (
        <ConfirmDialog title={`Void ${toVoid.id} (Mock data)`} tone="danger" confirmLabel="Void purchase" reasonLabel="Reason for voiding"
          message="Voiding is not connected to the backend yet: this action is simulated and does not change the real purchase."
          onCancel={() => setToVoid(null)}
          onConfirm={async () => { setToVoid(null); }} />
      )}
    </Card>
  );
};

// ------------------------------ Registro (real: Workforce + Consumption) ------------------------------
interface Line { productId: string; qty: number }

/** Sigue una compra recién creada hasta que queda CONFIRMED o REJECTED. */
const PurchaseTracker: React.FC<{ purchaseId: string; onNew: () => void; onHistory: () => void }> = ({ purchaseId, onNew, onHistory }) => {
  const q = useApiQuery(() => consumptionApi.getPurchase(purchaseId), [purchaseId], {
    refreshMs: 3000,
    shouldPoll: (p) => p.status === 'PENDING'
  });
  const p = q.data;
  return (
    <Card title="Purchase status" subtitle={purchaseId}>
      {q.loading ? <TableSkeleton rows={2} /> : q.error && !p ? <ErrorState message={q.error} onRetry={q.refetch} /> : p && (
        <div className="fl-form">
          <div className="fl-summary-box">
            <div className="fl-summary-row"><span>Status</span><PurchaseStatusBadge status={p.status} /></div>
            <div className="fl-summary-row"><span>Total</span><strong>{money(p.total)}</strong></div>
          </div>
          {p.status === 'PENDING' && <Alert tone="info" title="Validating…">We are checking the employee’s benefit limit. This page updates automatically.</Alert>}
          {p.status === 'CONFIRMED' && <Alert tone="ok" title="Purchase confirmed">The benefit limit was validated and the purchase was recorded.</Alert>}
          {p.status === 'REJECTED' && <Alert tone="danger" title="Purchase rejected">{p.voidReason && p.voidReason !== 'STATUS:PENDING' ? p.voidReason : 'The purchase could not be validated (for example, the benefit limit is not enough).'}</Alert>}
          {q.error && <Alert tone="warn" title="Could not refresh status">{q.error}</Alert>}
          <div className="fl-row">
            <Button onClick={onNew}>Record another purchase</Button>
            <Button variant="secondary" onClick={onHistory}>View history</Button>
          </div>
        </div>
      )}
    </Card>
  );
};

const Register: React.FC<{ onDone: () => void }> = ({ onDone }) => {
  const { scope } = useScope();
  const { run, busy } = useRun();
  // Catálogo de sucursales y productos: aún no existe servicio real (Mock data).
  const catalog = useMockQuery(() => mockApi.consumptionForm({ ...scope, role: 'PHARMACY', tenantId: 'PHARM-001' }), []);
  const [empSearch, setEmpSearch] = useState('');
  const term = useDebouncedValue(empSearch.trim());
  const found = useApiQuery(() => workforceApi.listEmployees({ q: term, status: 'ACTIVE', size: 6 }), [term], { enabled: term.length >= 2 });
  const [emp, setEmp] = useState<EmployeeDto | null>(null);
  const [pharmacyId, setPharmacyId] = useState(scope.role === 'PHARMACY' ? scope.tenantId : '');
  const [branchId, setBranchId] = useState('');
  const [lines, setLines] = useState<Line[]>([{ productId: '', qty: 1 }]);
  const [rx, setRx] = useState(false);
  const [trackedId, setTrackedId] = useState<string | null>(null);
  const quota = useApiQuery(() => workforceApi.getQuota(emp!.id), [emp?.id], { enabled: Boolean(emp) });

  if (trackedId) return <PurchaseTracker purchaseId={trackedId} onNew={() => setTrackedId(null)} onHistory={onDone} />;
  if (catalog.loading) return <Card><TableSkeleton rows={4} /></Card>;
  if (catalog.error || !catalog.data) return <ErrorState message={catalog.error ?? 'No data'} onRetry={catalog.refetch} />;
  const { branches, products } = catalog.data;
  const matches = found.data?.content ?? [];
  const priced = lines.map((l) => ({ ...l, p: products.find((x) => x.id === l.productId) }));
  const total = priced.reduce((s, l) => s + (l.p ? l.p.price * l.qty : 0), 0);
  const needsRx = priced.some((l) => l.p?.requiresPrescription);
  const remaining = quota.data?.availableQuota ?? 0;
  const blocked = !emp ? null : quota.data && total > remaining ? `Exceeds the available benefit limit (${money(Math.max(remaining, 0))}).` : null;
  const canSubmit = Boolean(emp && pharmacyId.trim() && branchId && total > 0 && quota.data && !blocked && (!needsRx || rx));

  const reset = () => { setEmp(null); setEmpSearch(''); setLines([{ productId: '', qty: 1 }]); setRx(false); };

  return (
    <div className="fl-grid fl-grid-21">
      <Card title="New purchase" subtitle="The benefit limit is validated before confirmation.">
        <form className="fl-form" onSubmit={async (e) => {
          e.preventDefault();
          if (!emp) return;
          const r = await run(() => consumptionApi.registerPurchase({
            companyId: emp.companyId,
            pharmacyId: pharmacyId.trim(),
            branchId,
            employeeId: emp.id,
            items: priced.filter((l) => l.p).map((l) => ({ productId: l.p!.id, name: l.p!.name, category: l.p!.category ?? 'GENERAL', qty: l.qty, unitPrice: l.p!.price }))
          }), { title: 'Purchase sent', message: 'We are validating the benefit limit.' });
          if (r.ok) { setTrackedId(r.value.id); reset(); }
        }}>
          <div className="fl-form-grid">
            <Field label="Employee" span2>
              {emp ? (
                <div className="fl-summary-box">
                  <div className="fl-summary-row"><strong>{emp.name}</strong><Button size="sm" variant="ghost" onClick={reset}>Change</Button></div>
                  <div className="fl-summary-row"><span className="fl-muted">{emp.companyId} · {emp.id}</span>
                    <span>{quota.loading ? 'Checking limit…' : quota.error ? 'Limit unavailable' : <>Available: <strong>{money(Math.max(remaining, 0))}</strong> of {money(quota.data?.assignedQuota ?? emp.quota)}</>}</span></div>
                </div>
              ) : (
                <>
                  <input className="fl-input" placeholder="Search by employee name or ID…" value={empSearch} onChange={(e) => setEmpSearch(e.target.value)} />
                  {found.loading && term.length >= 2 && <span className="hint">Searching…</span>}
                  {found.error && <span className="hint">{found.error}</span>}
                  {matches.length > 0 && (
                    <div className="fl-card" style={{ boxShadow: 'none' }}>
                      {matches.map((m) => (
                        <button key={m.id} type="button" className="fl-menu-item" onClick={() => setEmp(m)} style={{ justifyContent: 'space-between' }}>
                          <span>{m.name} <span className="fl-cell-sub">· {m.id}</span></span>
                          <span className="fl-cell-sub">{m.department}</span>
                        </button>
                      ))}
                    </div>
                  )}
                  {term.length >= 2 && !found.loading && !found.error && matches.length === 0 && <span className="hint">No active employees match this search.</span>}
                </>
              )}
            </Field>
            {scope.role !== 'PHARMACY' && (
              <Field label="Pharmacy ID" span2 hint="Organization ID of the pharmacy that sells.">
                <input className="fl-input" required value={pharmacyId} onChange={(e) => setPharmacyId(e.target.value)} />
              </Field>
            )}
            <Field label="Branch (Mock data)" span2>
              <select className="fl-select" required value={branchId} onChange={(e) => setBranchId(e.target.value)}>
                <option value="">Select a branch…</option>
                {branches.map((b) => <option key={b.id} value={b.id}>{b.name} — {b.city}</option>)}
              </select>
            </Field>
          </div>

          <div className="fl-ticket-lines">
            <strong style={{ fontSize: '0.84rem' }}>Products <MockDataBadge /></strong>
            {priced.map((l, i) => (
              <div className="fl-ticket-line" key={i}>
                <select className="fl-select" aria-label="Product" required value={l.productId} onChange={(e) => setLines(lines.map((x, k) => (k === i ? { ...x, productId: e.target.value } : x)))}>
                  <option value="">Product…</option>
                  {products.map((p) => <option key={p.id} value={p.id} disabled={p.stock === 0}>{p.name} — {money(p.price)}{p.requiresPrescription ? ' (prescription)' : ''}{p.stock === 0 ? ' · out of stock' : ''}</option>)}
                </select>
                <input className="fl-input" type="number" min={1} max={l.p?.stock ?? 99} aria-label="Quantity" value={l.qty} onChange={(e) => setLines(lines.map((x, k) => (k === i ? { ...x, qty: Math.max(1, Math.floor(Number(e.target.value) || 1)) } : x)))} />
                <span className="line-price fl-strong fl-right">{l.p ? money(l.p.price * l.qty) : '—'}</span>
                <Button variant="ghost" size="sm" icon={<Trash2 size={15} />} aria-label="Remove" disabled={lines.length === 1} onClick={() => setLines(lines.filter((_, k) => k !== i))} />
              </div>
            ))}
            <div><Button variant="secondary" size="sm" icon={<Plus size={14} />} onClick={() => setLines([...lines, { productId: '', qty: 1 }])}>Add product</Button></div>
          </div>

          {needsRx && <label className="fl-checkbox"><input type="checkbox" checked={rx} onChange={(e) => setRx(e.target.checked)} /><span>I confirm that I verified the prescription for all products that require one.</span></label>}
          {quota.error && <Alert tone="danger" title="Could not check the benefit limit">{quota.error}</Alert>}
          {blocked && <Alert tone="danger" title="Unable to record purchase">{blocked}</Alert>}
          {!canSubmit && <p className="fl-form-guidance">Select an employee, branch and at least one product. If a prescription is required, confirm that it has been verified.</p>}
          <Button type="submit" block loading={busy} disabled={!canSubmit} icon={<CheckCircle2 size={17} />}>Validate and record purchase</Button>
        </form>
      </Card>

      <Card title="Purchase summary">
        <div className="fl-summary-box">
          {priced.filter((l) => l.p).map((l, i) => <div className="fl-summary-row" key={i}><span>{l.qty}× {l.p!.name}</span><span>{money(l.p!.price * l.qty)}</span></div>)}
          {priced.every((l) => !l.p) && <span className="fl-muted" style={{ fontSize: '0.86rem' }}>Add products to see the total.</span>}
          <div className="fl-summary-row total"><span>Total</span><span>{money(total)}</span></div>
          {emp && quota.data && <div className="fl-summary-row"><span className="fl-muted">Balance after purchase</span><span className="fl-strong" style={{ color: blocked ? 'var(--fl-red-600)' : undefined }}>{money(remaining - total)}</span></div>}
        </div>
      </Card>
    </div>
  );
};

// ------------------------------ Conciliación (empresa) ------------------------------
const Reconciliation: React.FC = () => {
  const { scope } = useScope();
  const { run } = useRun();
  const toast = useToast();
  const [confirm, setConfirm] = useState(false);
  const q = useMockQuery(() => mockApi.reconciliation(scope), [scope.tenantId]);
  if (q.loading) return <><SkeletonCards /><Card><TableSkeleton /></Card></>;
  if (q.error || !q.data) return <ErrorState message={q.error ?? 'No data'} onRetry={q.refetch} />;
  const d = q.data;
  const approved = d.record.status === 'APPROVED';

  const exportCsv = async () => {
    const r = await run(() => mockApi.reports(scope, 'conciliacion-nomina'));
    if (r.ok) { downloadText(r.value.filename, toCsv(r.value.headers, r.value.rows)); toast.success('File generated', r.value.filename); }
  };

  return (
    <>
      <div className="fl-grid fl-grid-kpis">
        <KpiCard kpi={{ label: 'Total purchases for this period', value: money(d.totals.consumed), hint: `${d.totals.tickets} validated tickets`, tone: 'info', icon: 'money' }} />
        <KpiCard kpi={{ label: 'Payroll deduction', value: money(d.totals.deductible), hint: 'Active employees', tone: 'ok', icon: 'wallet' }} />
        <KpiCard kpi={{ label: 'Final settlement', value: money(d.totals.settlement), hint: 'Offboarded employees', tone: d.totals.settlement ? 'danger' : 'ok', icon: 'alert' }} />
        <KpiCard kpi={{ label: 'Status', value: approved ? 'Approved' : 'Draft', hint: approved ? `By ${d.record.approvedBy}` : periodLabel(d.period), tone: approved ? 'ok' : 'warn', icon: 'clock' }} />
      </div>

      <Card title={`Reconciliation · ${periodLabel(d.period)}`} subtitle="Employee breakdown for payroll deductions" actions={
        <div className="fl-row">
          <MockDataBadge />
          <ReconciliationBadge status={d.record.status} />
          <Button variant="secondary" size="sm" icon={<Download size={15} />} onClick={exportCsv}>Payroll file</Button>
          {can(scope.role, 'consumption.reconcile') && !approved && <Button size="sm" variant="success" icon={<CheckCircle2 size={15} />} onClick={() => setConfirm(true)} disabled={d.rows.length === 0}>Approve reconciliation</Button>}
        </div>} flush>
        {approved && <div style={{ padding: '0 22px 14px' }}><Alert tone="ok" title="Period closed">Purchases for this period are locked. Pharmacies can no longer void or record purchases.</Alert></div>}
        {d.rows.length === 0 ? <EmptyState icon={<Receipt size={26} />} title="No purchases in this period" message="Purchases recorded by pharmacies will appear here for reconciliation." /> : (
          <div className="fl-table-wrap">
            <table className="fl-table">
              <thead><tr><th>Employee</th><th>Department</th><th className="num">Tickets</th><th className="num">Used</th><th>Action</th></tr></thead>
              <tbody>
                {d.rows.map((r) => (
                  <tr key={r.employeeId}>
                    <td className="fl-cell-main">{r.employeeName}<div className="fl-cell-sub">{r.employeeId}</div></td><td>{r.department}</td><td className="num">{r.tickets}</td><td className="num fl-strong">{money(r.consumed)}</td>
                    <td>{r.action === 'DEDUCT' ? <Badge tone="info">Deduct through payroll</Badge> : <Badge tone="danger">Settle in final payroll</Badge>}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>

      <div className="fl-grid fl-grid-2">
        <Card title="By pharmacy" flush>
          {d.byPharmacy.length === 0 ? <EmptyState title="No data" /> : <div className="fl-table-wrap"><table className="fl-table"><tbody>{d.byPharmacy.map((p) => <tr key={p.pharmacyName}><td className="fl-cell-main">{p.pharmacyName}</td><td className="num">{p.tickets} tickets</td><td className="num fl-strong">{money(p.amount)}</td></tr>)}</tbody></table></div>}
        </Card>
        <Card title="Previous periods" flush>
          {d.history.length === 0 ? <EmptyState title="No history yet" /> : <div className="fl-table-wrap"><table className="fl-table"><tbody>{d.history.map((h) => <tr key={h.period}><td className="fl-cell-main">{periodLabel(h.period)}</td><td className="num">{h.tickets} tickets</td><td className="num fl-strong">{money(h.consumed)}</td><td><ReconciliationBadge status={h.status} /></td></tr>)}</tbody></table></div>}
        </Card>
      </div>

      {confirm && (
        <ConfirmDialog title="Approve reconciliation" confirmLabel="Approve and close period"
          message={`This will approve ${money(d.totals.consumed)} (${money(d.totals.deductible)} to deduct through payroll and ${money(d.totals.settlement)} to settle). Purchases for this period will be locked.`}
          onCancel={() => setConfirm(false)}
          onConfirm={async () => { const r = await run(() => mockApi.approveReconciliation(scope), { title: 'Reconciliation approved', message: 'You can now download the payroll file.' }); if (r.ok) setConfirm(false); }} />
      )}
    </>
  );
};

export const ConsumptionReconciliationPage: React.FC = () => {
  const { scope } = useScope();
  const pharmacy = scope.role === 'PHARMACY';
  const [tab, setTab] = useState(pharmacy ? 'register' : 'reconciliation');
  const [refresh, setRefresh] = useState(0);
  const canRegister = can(scope.role, 'consumption.register');
  return (
    <>
      <PageHeader
        title={pharmacy ? 'Purchases' : 'Reconciliation & Purchases'}
        subtitle={pharmacy ? 'Record employee purchases with real-time benefit limit validation.' : 'Purchases recorded by pharmacies, ready for payroll deductions.'}
        source="live" />
      <Tabs value={tab} onChange={setTab} tabs={pharmacy
        ? [{ id: 'register', label: 'Record purchase', icon: <ShoppingBag size={16} /> }, { id: 'history', label: 'History', icon: <Receipt size={16} /> }]
        : [{ id: 'reconciliation', label: 'Monthly reconciliation', icon: <CheckCircle2 size={16} /> }, ...(canRegister ? [{ id: 'register', label: 'Record purchase', icon: <ShoppingBag size={16} /> }] : []), { id: 'history', label: 'Purchases', icon: <Receipt size={16} /> }]} />
      {tab === 'register' && <Register onDone={() => { setRefresh((n) => n + 1); setTab('history'); }} />}
      {tab === 'reconciliation' && !pharmacy && <Reconciliation />}
      {tab === 'history' && <History refreshKey={refresh} />}
    </>
  );
};
