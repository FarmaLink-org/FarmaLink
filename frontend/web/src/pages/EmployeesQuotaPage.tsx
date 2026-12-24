import React, { useEffect, useState } from 'react';
import { ChevronLeft, ChevronRight, Gauge, UserPlus, Users } from 'lucide-react';
import { useScope } from '../auth/AuthContext';
import { workforceApi } from '../services';
import { useApiQuery, useDebouncedValue } from '../hooks/useApiQuery';
import { useRun } from '../hooks/useRun';
import { can } from '../config/permissions';
import { money } from '../utils/format';
import type { EmployeeStatusDto } from '../types/api';
import { Alert, Button, Card, EmptyState, ErrorState, Field, PageHeader, SearchBox, TableSkeleton } from '../components/ui/Primitives';
import { Modal } from '../components/ui/Modal';
import { EmploymentBadge } from '../components/ui/StatusBadges';

const PAGE_SIZE = 20;
type Draft = { companyId: string; name: string; department: string; position: string; quota: string };

const QuotaDialog: React.FC<{ employeeId: string; employeeName: string; onClose: () => void }> = ({ employeeId, employeeName, onClose }) => {
  const q = useApiQuery(() => workforceApi.getQuota(employeeId), [employeeId]);
  return (
    <Modal title={`Benefit limit · ${employeeName}`} subtitle={employeeId} onClose={onClose} footer={<Button variant="secondary" onClick={onClose}>Close</Button>}>
      {q.loading ? <TableSkeleton rows={3} /> : q.error || !q.data ? <ErrorState message={q.error ?? 'No data'} onRetry={q.refetch} /> : (
        <div className="fl-summary-box">
          <div className="fl-summary-row"><span>Assigned monthly limit</span><strong>{money(q.data.assignedQuota)}</strong></div>
          <div className="fl-summary-row"><span>Available limit</span><strong>{money(q.data.availableQuota)}</strong></div>
          <div className="fl-summary-row"><span className="fl-muted">Evaluated on</span><span>{q.data.evaluatedOn}</span></div>
          <div className="fl-summary-row"><span className="fl-muted">Rule applied</span><span>{q.data.ruleApplied}</span></div>
        </div>
      )}
    </Modal>
  );
};

export const EmployeesQuotaPage: React.FC = () => {
  const { scope } = useScope();
  const { run, busy } = useRun();
  const canManage = can(scope.role, 'employee.manage');
  const isAdmin = scope.role === 'ADMIN';
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState<'ALL' | EmployeeStatusDto>('ALL');
  const [page, setPage] = useState(0);
  const [draft, setDraft] = useState<Draft | null>(null);
  const [quotaOf, setQuotaOf] = useState<{ id: string; name: string } | null>(null);
  const term = useDebouncedValue(search);

  useEffect(() => setPage(0), [term, status]);

  // COMPANY: el servidor limita la lista a su empresa (claim organizationId); ADMIN y PHARMACY ven todas.
  const q = useApiQuery(
    () => workforceApi.listEmployees({ q: term, status: status === 'ALL' ? undefined : status, page, size: PAGE_SIZE }),
    [term, status, page, scope.tenantId]
  );
  const rows = q.data?.content ?? [];
  const total = q.data?.totalElements ?? 0;
  const totalPages = q.data?.totalPages ?? 0;
  const filtered = term.trim() !== '' || status !== 'ALL';

  const newEmployee = () => setDraft({ companyId: isAdmin ? '' : scope.tenantId, name: '', department: '', position: '', quota: '' });

  return (
    <>
      <PageHeader title="Employees & Benefits" subtitle="Register employees and review their monthly benefit limit." source="live"
        actions={canManage ? <Button icon={<UserPlus size={17} />} onClick={newEmployee}>New employee</Button> : undefined} />

      <Alert tone="info" title="Some actions are not available yet">
        Editing, offboarding, settlement and CSV import will be enabled when the Workforce service exposes them.
      </Alert>

      <Card flush>
        <div className="fl-toolbar">
          <SearchBox value={search} onChange={setSearch} placeholder="Search by name, ID or department" />
          <select className="fl-select" style={{ width: 230 }} value={status} onChange={(e) => setStatus(e.target.value as 'ALL' | EmployeeStatusDto)} aria-label="Filter by status">
            <option value="ALL">All statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="OFFBOARDED_PENDING">Offboarded with open balances</option>
            <option value="OFFBOARDED_SETTLED">Offboarded and settled</option>
          </select>
        </div>
        {q.loading ? <TableSkeleton /> : q.error && !q.data ? <div style={{ padding: 20 }}><ErrorState message={q.error} onRetry={q.refetch} /></div> : rows.length === 0 ? (
          <EmptyState icon={<Users size={26} />} title={filtered ? 'No results' : 'No employees yet'} message={filtered ? 'Try another filter or search.' : 'Add your first employee to assign a monthly benefit limit.'}
            action={canManage && !filtered ? <Button icon={<UserPlus size={16} />} onClick={newEmployee}>New employee</Button> : undefined} />
        ) : (
          <div className="fl-table-wrap">
            <table className="fl-table">
              <thead><tr><th>Employee</th><th>Department</th><th className="num">Monthly limit</th><th>Status</th><th /></tr></thead>
              <tbody>
                {rows.map((e) => (
                  <tr key={e.id}>
                    <td><div className="fl-cell-main">{e.name}</div><div className="fl-cell-sub">{e.id}{e.position ? ` · ${e.position}` : ''}</div></td>
                    <td>{e.department}</td>
                    <td className="num fl-strong">{money(e.quota)}</td>
                    <td><EmploymentBadge status={e.status} /></td>
                    <td><div className="fl-row-actions"><Button size="sm" variant="ghost" icon={<Gauge size={14} />} onClick={() => setQuotaOf({ id: e.id, name: e.name })}>View limit</Button></div></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        {rows.length > 0 && (
          <div className="fl-table-foot">
            <span>{total} employee(s) · page {page + 1} of {Math.max(totalPages, 1)}</span>
            <span className="fl-row">
              <Button size="sm" variant="ghost" icon={<ChevronLeft size={14} />} disabled={page === 0} onClick={() => setPage(page - 1)} aria-label="Previous page" />
              <Button size="sm" variant="ghost" icon={<ChevronRight size={14} />} disabled={page + 1 >= totalPages} onClick={() => setPage(page + 1)} aria-label="Next page" />
            </span>
          </div>
        )}
      </Card>

      {quotaOf && <QuotaDialog employeeId={quotaOf.id} employeeName={quotaOf.name} onClose={() => setQuotaOf(null)} />}

      {draft && (
        <Modal title="New employee" onClose={() => setDraft(null)}
          footer={<><Button variant="secondary" onClick={() => setDraft(null)}>Cancel</Button><Button type="submit" form="emp-form" loading={busy}>Save</Button></>}>
          <form id="emp-form" className="fl-form" onSubmit={async (e) => {
            e.preventDefault();
            const r = await run(() => workforceApi.createEmployee({
              companyId: draft.companyId.trim(),
              name: draft.name.trim(),
              department: draft.department.trim(),
              position: draft.position.trim() || undefined,
              quota: Number(draft.quota)
            }), { title: 'Employee created' });
            if (r.ok) { setDraft(null); q.refetch(); }
          }}>
            {isAdmin && <Field label="Company ID" hint="Organization ID of the company that employs this person."><input className="fl-input" required value={draft.companyId} onChange={(e) => setDraft({ ...draft, companyId: e.target.value })} /></Field>}
            <Field label="Full name"><input className="fl-input" required value={draft.name} onChange={(e) => setDraft({ ...draft, name: e.target.value })} /></Field>
            <div className="fl-form-grid">
              <Field label="Department"><input className="fl-input" required value={draft.department} onChange={(e) => setDraft({ ...draft, department: e.target.value })} /></Field>
              <Field label="Job title"><input className="fl-input" value={draft.position} onChange={(e) => setDraft({ ...draft, position: e.target.value })} /></Field>
            </div>
            <Field label="Monthly benefit limit (USD)"><input className="fl-input" type="number" min="0" step="0.01" required value={draft.quota} onChange={(e) => setDraft({ ...draft, quota: e.target.value })} /></Field>
          </form>
        </Modal>
      )}
    </>
  );
};
