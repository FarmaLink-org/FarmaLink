import React, { useMemo, useState } from 'react';
import { Ban, Building2, CheckCircle2, Handshake, MapPin, Pencil, Plus, Store, Trash2 } from 'lucide-react';
import { useScope } from '../auth/AuthContext';
import { mockApi } from '../mocks/mockApi';
import { useMockQuery } from '../hooks/useMockQuery';
import { useRun } from '../hooks/useRun';
import { can } from '../config/permissions';
import { dateOnly, money, ymd } from '../utils/format';
import type { Agreement, AgreementStatus, AgreementView } from '../types/farmalink';
import { Badge, Button, Card, EmptyState, ErrorState, Field, PageHeader, SearchBox, TableSkeleton, Tabs } from '../components/ui/Primitives';
import { ConfirmDialog, Modal } from '../components/ui/Modal';
import { AgreementBadge } from '../components/ui/StatusBadges';

type Draft = { id?: string; companyId: string; pharmacyId: string; defaultQuota: string; startDate: string; endDate: string; status: AgreementStatus; notes: string };

const emptyDraft = (): Draft => {
  const y = new Date().getFullYear();
  return { companyId: '', pharmacyId: '', defaultQuota: '100', startDate: `${y}-01-01`, endDate: `${y}-12-31`, status: 'PENDING_REVIEW', notes: '' };
};

export const AgreementsPage: React.FC = () => {
  const { scope } = useScope();
  const { run, busy } = useRun();
  const canManage = can(scope.role, 'agreement.manage');
  const [tab, setTab] = useState('agreements');
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState<'ALL' | AgreementStatus>('ALL');
  const [draft, setDraft] = useState<Draft | null>(null);
  const [formError, setFormError] = useState<string | null>(null);
  const [toDelete, setToDelete] = useState<AgreementView | null>(null);
  const [toToggle, setToToggle] = useState<{ a: AgreementView; next: AgreementStatus } | null>(null);
  const [branchFor, setBranchFor] = useState<{ id: string; name: string } | null>(null);
  const [branch, setBranch] = useState({ name: '', city: '', address: '' });

  const agreements = useMockQuery(() => mockApi.agreements(scope), [scope.role]);
  const companies = useMockQuery(() => mockApi.companies(scope), [scope.role]);
  const pharmacies = useMockQuery(() => mockApi.pharmacies(scope), [scope.role]);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return (agreements.data ?? []).filter((a) => (status === 'ALL' || a.status === status) && (!q || `${a.id} ${a.companyName} ${a.pharmacyName}`.toLowerCase().includes(q)));
  }, [agreements.data, search, status]);

  const openNew = () => { setFormError(null); setDraft(emptyDraft()); };
  const openEdit = (a: AgreementView) => { setFormError(null); setDraft({ id: a.id, companyId: a.companyId, pharmacyId: a.pharmacyId, defaultQuota: String(a.defaultQuota), startDate: a.startDate, endDate: a.endDate, status: a.status, notes: a.notes }); };

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!draft) return;
    setFormError(null);
    const payload: Omit<Agreement, 'id'> & { id?: string } = { ...draft, defaultQuota: Number(draft.defaultQuota) };
    try {
      const r = await run(() => mockApi.saveAgreement(scope, payload), { title: draft.id ? 'Agreement updated' : 'Agreement created', message: 'Changes have been saved.' });
      if (r.ok) setDraft(null);
    } catch { /* manejado en run */ }
    // run ya muestra el toast; además mostramos el error en el formulario para contexto
    if (!draft.id) { /* no-op */ }
  };

  return (
    <>
      <PageHeader
        title="Agreements, companies and branches"
        subtitle="Agreement validity, monthly employee benefit limits and branches enabled for purchases."
        source="mock"
        actions={canManage && tab === 'agreements' ? <Button icon={<Plus size={17} />} onClick={openNew}>New agreement</Button> : undefined}
      />

      <Tabs value={tab} onChange={setTab} tabs={[
        { id: 'agreements', label: 'Agreements', count: agreements.data?.length, icon: <Handshake size={16} /> },
        { id: 'companies', label: 'Companies', count: companies.data?.length, icon: <Building2 size={16} /> },
        { id: 'pharmacies', label: 'Pharmacies & branches', count: pharmacies.data?.length, icon: <Store size={16} /> }
      ]} />

      {tab === 'agreements' && (
        <Card flush>
          <div className="fl-toolbar">
            <SearchBox value={search} onChange={setSearch} placeholder="Search by code, company or pharmacy" />
            <select className="fl-select" style={{ width: 190 }} value={status} onChange={(e) => setStatus(e.target.value as 'ALL' | AgreementStatus)} aria-label="Filter by status">
              <option value="ALL">All statuses</option>
              <option value="ACTIVE">Active</option>
              <option value="PENDING_REVIEW">Under review</option>
              <option value="SUSPENDED">Suspended</option>
              <option value="EXPIRED">Expired</option>
            </select>
          </div>
          {agreements.loading ? <TableSkeleton /> : agreements.error ? <div style={{ padding: 20 }}><ErrorState message={agreements.error} onRetry={agreements.refetch} /></div> : filtered.length === 0 ? (
            <EmptyState icon={<Handshake size={26} />} title="No agreements to display" message="Adjust the filters or create a new agreement between a company and a pharmacy." action={canManage ? <Button onClick={openNew} icon={<Plus size={16} />}>New agreement</Button> : undefined} />
          ) : (
            <div className="fl-table-wrap">
              <table className="fl-table">
                <thead><tr><th>Code</th><th>Company</th><th>Pharmacy</th><th className="num">Branches</th><th className="num">Monthly benefit limit</th><th>Validity</th><th>Status</th>{canManage && <th />}</tr></thead>
                <tbody>
                  {filtered.map((a) => (
                    <tr key={a.id}>
                      <td className="fl-cell-main">{a.id}</td>
                      <td>{a.companyName}</td>
                      <td>{a.pharmacyName}</td>
                      <td className="num">{a.branchesCount}</td>
                      <td className="num fl-strong">{money(a.defaultQuota)}</td>
                      <td className="fl-cell-sub" style={{ whiteSpace: 'nowrap' }}>{dateOnly(a.startDate)} → {dateOnly(a.endDate)}</td>
                      <td><AgreementBadge status={a.status} /></td>
                      {canManage && (
                        <td>
                          <div className="fl-row-actions">
                            <Button size="sm" variant="ghost" icon={<Pencil size={14} />} onClick={() => openEdit(a)} aria-label={`Edit ${a.id}`} />
                            {a.status === 'ACTIVE' && <Button size="sm" variant="ghost" icon={<Ban size={14} />} onClick={() => setToToggle({ a, next: 'SUSPENDED' })} aria-label={`Suspend ${a.id}`} title="Suspend" />}
                            {(a.status === 'PENDING_REVIEW' || a.status === 'SUSPENDED') && <Button size="sm" variant="ghost" icon={<CheckCircle2 size={14} />} onClick={() => setToToggle({ a, next: 'ACTIVE' })} aria-label={`Activate ${a.id}`} title="Activate" />}
                            <Button size="sm" variant="ghost" icon={<Trash2 size={14} />} onClick={() => setToDelete(a)} aria-label={`Delete ${a.id}`} title="Delete" />
                          </div>
                        </td>
                      )}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Card>
      )}

      {tab === 'companies' && (
        <Card flush>
          {companies.loading ? <TableSkeleton /> : (
            <div className="fl-table-wrap"><table className="fl-table">
              <thead><tr><th>Company</th><th>Tax ID</th><th>Industry</th><th>Contact</th><th className="num">Active employees</th><th className="num">Active agreements</th></tr></thead>
              <tbody>
                {companies.data?.map((c) => (
                  <tr key={c.id}><td><div className="fl-cell-main">{c.name}</div><div className="fl-cell-sub">{c.id}</div></td><td>{c.ruc}</td><td>{c.sector}</td><td>{c.contactName}<div className="fl-cell-sub">{c.contactEmail}</div></td><td className="num">{c.employees}</td><td className="num">{c.agreements}</td></tr>
                ))}
              </tbody>
            </table></div>
          )}
        </Card>
      )}

      {tab === 'pharmacies' && (
        <div className="fl-grid fl-grid-2">
          {pharmacies.loading && <Card><TableSkeleton rows={3} /></Card>}
          {pharmacies.data?.map((p) => (
            <Card key={p.id} title={p.name} subtitle={`${p.id} · Tax ID ${p.ruc} · ${p.agreements} active agreement(s)`} actions={canManage && <Button size="sm" variant="secondary" icon={<Plus size={14} />} onClick={() => { setBranch({ name: '', city: '', address: '' }); setBranchFor({ id: p.id, name: p.name }); }}>Add branch</Button>}>
              <div className="fl-list">
                {p.branches.map((b) => (
                  <div className="fl-list-item" key={b.id}>
                    <span className="fl-row" style={{ gap: 10, flexWrap: 'nowrap' }}><MapPin size={17} color="#1d63b8" /><span><span className="fl-cell-main">{b.name}</span><div className="fl-cell-sub">{b.address} · {b.city}</div></span></span>
                    <Badge tone={b.active ? 'ok' : 'neutral'}>{b.active ? 'Active' : 'Inactive'}</Badge>
                  </div>
                ))}
              </div>
            </Card>
          ))}
        </div>
      )}

      {draft && (
        <Modal title={draft.id ? `Edit ${draft.id}` : 'New agreement'} subtitle="Agreement between a company and a pharmacy" onClose={() => setDraft(null)}
          footer={<><Button variant="secondary" onClick={() => setDraft(null)} disabled={busy}>Cancel</Button><Button type="submit" form="agreement-form" loading={busy}>{draft.id ? 'Save changes' : 'Create agreement'}</Button></>}>
          <form id="agreement-form" className="fl-form" onSubmit={submit}>
            <div className="fl-form-grid">
              <Field label="Company">
                <select className="fl-select" required value={draft.companyId} onChange={(e) => setDraft({ ...draft, companyId: e.target.value })}>
                  <option value="">Select…</option>
                  {companies.data?.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
                </select>
              </Field>
              <Field label="Pharmacy">
                <select className="fl-select" required value={draft.pharmacyId} onChange={(e) => setDraft({ ...draft, pharmacyId: e.target.value })}>
                  <option value="">Select…</option>
                  {pharmacies.data?.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
                </select>
              </Field>
              <Field label="Monthly benefit limit per employee (USD)" hint="Suggested when adding company employees.">
                <input className="fl-input" type="number" min="1" step="0.01" required value={draft.defaultQuota} onChange={(e) => setDraft({ ...draft, defaultQuota: e.target.value })} />
              </Field>
              <Field label="Status">
                <select className="fl-select" value={draft.status} onChange={(e) => setDraft({ ...draft, status: e.target.value as AgreementStatus })}>
                  <option value="PENDING_REVIEW">Under review</option>
                  <option value="ACTIVE">Active</option>
                  <option value="SUSPENDED">Suspended</option>
                  <option value="EXPIRED">Expired</option>
                </select>
              </Field>
              <Field label="Effective date"><input className="fl-input" type="date" required value={draft.startDate} onChange={(e) => setDraft({ ...draft, startDate: e.target.value })} /></Field>
              <Field label="Expiration date"><input className="fl-input" type="date" required min={draft.startDate || ymd(new Date())} value={draft.endDate} onChange={(e) => setDraft({ ...draft, endDate: e.target.value })} /></Field>
              <Field label="Notes" span2><textarea className="fl-textarea" value={draft.notes} onChange={(e) => setDraft({ ...draft, notes: e.target.value })} /></Field>
            </div>
            {formError && <span className="fl-alert fl-alert-danger">{formError}</span>}
          </form>
        </Modal>
      )}

      {toToggle && (
        <ConfirmDialog
          title={toToggle.next === 'ACTIVE' ? `Activate ${toToggle.a.id}` : `Suspend ${toToggle.a.id}`}
          tone={toToggle.next === 'ACTIVE' ? 'info' : 'warn'}
          confirmLabel={toToggle.next === 'ACTIVE' ? 'Activate agreement' : 'Suspend agreement'}
          message={toToggle.next === 'ACTIVE' ? `${toToggle.a.companyName} and ${toToggle.a.pharmacyName} can record purchases using their benefit limit.` : 'While suspended, company employees cannot record new purchases at this pharmacy.'}
          onCancel={() => setToToggle(null)}
          onConfirm={async () => { const r = await run(() => mockApi.setAgreementStatus(scope, toToggle.a.id, toToggle.next), { title: toToggle.next === 'ACTIVE' ? 'Agreement activated' : 'Agreement suspended' }); if (r.ok) setToToggle(null); }}
        />
      )}

      {toDelete && (
        <ConfirmDialog title={`Delete ${toDelete.id}`} tone="danger" confirmLabel="Delete" message="This action cannot be undone. If the agreement has recorded purchases, suspend it instead of deleting it." onCancel={() => setToDelete(null)}
          onConfirm={async () => { const r = await run(() => mockApi.deleteAgreement(scope, toDelete.id), { title: 'Agreement deleted' }); if (r.ok) setToDelete(null); }} />
      )}

      {branchFor && (
        <Modal title="New branch" subtitle={branchFor.name} onClose={() => setBranchFor(null)}
          footer={<><Button variant="secondary" onClick={() => setBranchFor(null)}>Cancel</Button><Button type="submit" form="branch-form" loading={busy}>Add branch</Button></>}>
          <form id="branch-form" className="fl-form" onSubmit={async (e) => { e.preventDefault(); const r = await run(() => mockApi.addBranch(scope, { pharmacyId: branchFor.id, ...branch }), { title: 'Branch added' }); if (r.ok) setBranchFor(null); }}>
            <Field label="Name"><input className="fl-input" required value={branch.name} onChange={(e) => setBranch({ ...branch, name: e.target.value })} placeholder="e.g. Quicentro branch" /></Field>
            <div className="fl-form-grid">
              <Field label="City"><input className="fl-input" required value={branch.city} onChange={(e) => setBranch({ ...branch, city: e.target.value })} /></Field>
              <Field label="Address"><input className="fl-input" value={branch.address} onChange={(e) => setBranch({ ...branch, address: e.target.value })} /></Field>
            </div>
          </form>
        </Modal>
      )}
    </>
  );
};
