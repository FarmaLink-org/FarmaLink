import React, { useMemo, useRef, useState } from 'react';
import { Pencil, Plus, Upload, UserMinus, UserPlus, Users, CheckCheck } from 'lucide-react';
import { useScope } from '../auth/AuthContext';
import { mockApi } from '../mocks/mockApi';
import { useMockQuery } from '../hooks/useMockQuery';
import { useRun } from '../hooks/useRun';
import { useToast } from '../components/ui/Toast';
import { can } from '../config/permissions';
import { money } from '../utils/format';
import type { EmployeeView, EmploymentStatus } from '../types/farmalink';
import { Alert, Button, Card, EmptyState, ErrorState, Field, PageHeader, Progress, SearchBox, TableSkeleton } from '../components/ui/Primitives';
import { ConfirmDialog, Modal } from '../components/ui/Modal';
import { EmploymentBadge } from '../components/ui/StatusBadges';

type Draft = { id?: string; name: string; department: string; position: string; quota: string };

export const EmployeesQuotaPage: React.FC = () => {
  const { scope } = useScope();
  const { run, busy } = useRun();
  const toast = useToast();
  const canManage = can(scope.role, 'employee.manage');
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState<'ALL' | EmploymentStatus>('ALL');
  const [draft, setDraft] = useState<Draft | null>(null);
  const [offboard, setOffboard] = useState<EmployeeView | null>(null);
  const [settle, setSettle] = useState<EmployeeView | null>(null);
  const fileRef = useRef<HTMLInputElement>(null);

  const q = useMockQuery(() => mockApi.employees(scope), [scope.tenantId]);
  const rows = useMemo(() => {
    const s = search.trim().toLowerCase();
    return (q.data ?? []).filter((e) => (status === 'ALL' || e.status === status) && (!s || `${e.id} ${e.name} ${e.department}`.toLowerCase().includes(s)));
  }, [q.data, search, status]);
  const open = (q.data ?? []).filter((e) => e.status === 'OFFBOARDED_PENDING');

  const newEmployee = () => setDraft({ name: '', department: '', position: '', quota: String(mockApi.defaultQuota(scope)) });

  const onCsv = async (file: File) => {
    const text = (await file.text()).replace(/^﻿/, '');
    const lines = text.split(/\r?\n/).filter((l) => l.trim());
    if (lines.length < 2) return toast.error('Empty file', 'Include a header row and at least one data row.');
    const sep = lines[0].includes(';') ? ';' : ',';
    const head = lines[0].split(sep).map((h) => h.trim().toLowerCase());
    const idx = (k: string[]) => head.findIndex((h) => k.includes(h));
    const [iN, iD, iP, iQ] = [idx(['nombre', 'name']), idx(['area', 'área', 'department']), idx(['cargo', 'position']), idx(['cupo', 'quota'])];
    if (iN < 0 || iD < 0 || iQ < 0) return toast.error('Invalid headers', 'Required columns: name, department, job title and benefit limit.');
    const data = lines.slice(1).map((l) => { const c = l.split(sep); return { name: c[iN] ?? '', department: c[iD] ?? '', position: iP >= 0 ? c[iP] ?? '' : '', quota: Number((c[iQ] ?? '').replace(',', '.')) }; });
    const r = await run(() => mockApi.importEmployees(scope, data));
    if (r.ok) {
      const { created, skipped } = r.value;
      if (created) toast.success(`${created} employee(s) imported`, skipped.length ? `${skipped.length} row(s) skipped: ${skipped.slice(0, 3).map((s) => `line ${s.line} (${s.reason})`).join(', ')}` : undefined);
      else toast.warning('No employees were imported', skipped.slice(0, 3).map((s) => `line ${s.line}: ${s.reason}`).join(' · '));
    }
  };

  return (
    <>
      <PageHeader title="Employees & Benefits" subtitle="Assign monthly benefit limits, manage offboarding and identify outstanding balances before final settlement." source="mock"
        actions={canManage ? (
          <>
            <input ref={fileRef} type="file" accept=".csv,text/csv" hidden onChange={(e) => { const f = e.target.files?.[0]; if (f) void onCsv(f); e.target.value = ''; }} />
            <Button variant="secondary" icon={<Upload size={16} />} onClick={() => fileRef.current?.click()}>Import CSV</Button>
            <Button icon={<UserPlus size={17} />} onClick={newEmployee}>New employee</Button>
          </>
        ) : undefined} />

      {open.length > 0 && (
        <Alert tone="danger" title={`${open.length} offboarded employee(s) with open balances`}>
          A total of {money(open.reduce((s, e) => s + e.used, 0))} must be settled before final payroll: {open.map((e) => e.name).join(', ')}.
        </Alert>
      )}

      <Card flush>
        <div className="fl-toolbar">
          <SearchBox value={search} onChange={setSearch} placeholder="Search by name, ID or department" />
          <select className="fl-select" style={{ width: 230 }} value={status} onChange={(e) => setStatus(e.target.value as 'ALL' | EmploymentStatus)} aria-label="Filter by status">
            <option value="ALL">All statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="OFFBOARDED_PENDING">Offboarded with open balances</option>
            <option value="OFFBOARDED_SETTLED">Offboarded and settled</option>
          </select>
        </div>
        {q.loading ? <TableSkeleton /> : q.error ? <div style={{ padding: 20 }}><ErrorState message={q.error} onRetry={q.refetch} /></div> : rows.length === 0 ? (
          <EmptyState icon={<Users size={26} />} title={q.data?.length ? 'No results' : 'No employees yet'} message={q.data?.length ? 'Try another filter or search.' : 'Add employees manually or import them from a CSV (name, department, job title, benefit limit).'} action={canManage && !q.data?.length ? <Button icon={<Plus size={16} />} onClick={newEmployee}>New employee</Button> : undefined} />
        ) : (
          <div className="fl-table-wrap">
            <table className="fl-table">
              <thead><tr><th>Employee</th><th>Department</th><th className="num">Base limit</th><th>Benefit limit usage</th><th className="num">Used</th><th>Status</th>{canManage && <th />}</tr></thead>
              <tbody>
                {rows.map((e) => (
                  <tr key={e.id}>
                    <td><div className="fl-cell-main">{e.name}</div><div className="fl-cell-sub">{e.id} · {e.position}</div></td>
                    <td>{e.department}</td>
                    <td className="num">{money(e.quota)}{e.bonus > 0 && <div className="fl-cell-sub">+{money(e.bonus)} campaign bonuses</div>}</td>
                    <td style={{ minWidth: 170 }}><Progress value={e.usagePct} /></td>
                    <td className="num fl-strong">{money(e.used)}</td>
                    <td><EmploymentBadge status={e.status} /></td>
                    {canManage && (
                      <td><div className="fl-row-actions">
                        {e.status === 'ACTIVE' && <>
                          <Button size="sm" variant="ghost" icon={<Pencil size={14} />} aria-label={`Edit ${e.name}`} onClick={() => setDraft({ id: e.id, name: e.name, department: e.department, position: e.position, quota: String(e.quota) })} />
                          <Button size="sm" variant="ghost" icon={<UserMinus size={14} />} aria-label={`Offboard ${e.name}`} title="Record offboarding" onClick={() => setOffboard(e)} />
                        </>}
                        {e.status === 'OFFBOARDED_PENDING' && <Button size="sm" variant="secondary" icon={<CheckCheck size={14} />} onClick={() => setSettle(e)}>Settle</Button>}
                      </div></td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        {rows.length > 0 && <div className="fl-table-foot"><span>{rows.length} employee(s)</span><span>The effective benefit limit includes active campaign bonuses.</span></div>}
      </Card>

      {draft && (
        <Modal title={draft.id ? 'Edit employee' : 'New employee'} onClose={() => setDraft(null)}
          footer={<><Button variant="secondary" onClick={() => setDraft(null)}>Cancel</Button><Button type="submit" form="emp-form" loading={busy}>Save</Button></>}>
          <form id="emp-form" className="fl-form" onSubmit={async (e) => {
            e.preventDefault();
            const r = await run(() => mockApi.saveEmployee(scope, { ...draft, quota: Number(draft.quota) }), { title: draft.id ? 'Employee updated' : 'Employee created' });
            if (r.ok) setDraft(null);
          }}>
            <Field label="Full name"><input className="fl-input" required value={draft.name} onChange={(e) => setDraft({ ...draft, name: e.target.value })} /></Field>
            <div className="fl-form-grid">
              <Field label="Department"><input className="fl-input" required value={draft.department} onChange={(e) => setDraft({ ...draft, department: e.target.value })} /></Field>
              <Field label="Job title"><input className="fl-input" value={draft.position} onChange={(e) => setDraft({ ...draft, position: e.target.value })} /></Field>
            </div>
            <Field label="Monthly benefit limit (USD)" hint="The limit from your active agreement is suggested."><input className="fl-input" type="number" min="0" step="0.01" required value={draft.quota} onChange={(e) => setDraft({ ...draft, quota: e.target.value })} /></Field>
          </form>
        </Modal>
      )}

      {offboard && (
        <ConfirmDialog title={`Offboard a ${offboard.name}`} tone="warn" confirmLabel="Record offboarding"
          message={offboard.used > 0 ? `There are ${money(offboard.used)} in outstanding purchases. This employee will be flagged for settlement and cannot record new purchases.` : 'There are no outstanding purchases. This employee will no longer be able to record purchases.'}
          onCancel={() => setOffboard(null)}
          onConfirm={async () => { const r = await run(() => mockApi.offboardEmployee(scope, offboard.id), { title: 'Offboarding recorded' }); if (r.ok) setOffboard(null); }} />
      )}
      {settle && (
        <ConfirmDialog title={`Settle purchases for ${settle.name}`} confirmLabel="Mark as settled"
          message={`Confirm that ${money(settle.used)} was deducted in final payroll.`} onCancel={() => setSettle(null)}
          onConfirm={async () => { const r = await run(() => mockApi.settleEmployee(scope, settle.id), { title: 'Purchases settled' }); if (r.ok) setSettle(null); }} />
      )}
    </>
  );
};
