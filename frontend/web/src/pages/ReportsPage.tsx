import React, { useState } from 'react';
import { Download, FileSpreadsheet } from 'lucide-react';
import { useScope } from '../auth/AuthContext';
import { mockApi } from '../mocks/mockApi';
import { useToast } from '../components/ui/Toast';
import { downloadText, toCsv } from '../utils/format';
import type { UserRole } from '../types/farmalink';
import { Button, PageHeader } from '../components/ui/Primitives';

const REPORTS: { kind: string; title: string; description: string; roles: UserRole[] }[] = [
  { kind: 'consumos', title: 'Purchases for the period', description: 'All tickets from the current month, including company, branch, employee and item details.', roles: ['PHARMACY', 'COMPANY'] },
  { kind: 'pending-conciliacion', title: 'Pending reconciliation', description: 'Validated purchases awaiting company approval.', roles: ['PHARMACY'] },
  { kind: 'productos-top', title: 'Top dispensed products', description: 'Monthly ranking of product quantities and amounts.', roles: ['PHARMACY'] },
  { kind: 'conciliacion-nomina', title: 'Payroll file', description: 'Employee deductions or final settlement amounts, ready for payroll.', roles: ['COMPANY'] },
  { kind: 'desvinculados', title: 'Offboarded employees with open balances', description: 'Employees who left with purchases pending settlement.', roles: ['COMPANY'] },
  { kind: 'convenios', title: 'Agreements', description: 'List of agreements, benefit limits, validity and status.', roles: ['ADMIN'] },
  { kind: 'resumen-plataforma', title: 'Platform overview', description: 'Transactions and processed purchases from the last 6 months.', roles: ['ADMIN'] }
];

export const ReportsPage: React.FC = () => {
  const { scope } = useScope();
  const toast = useToast();
  const [busy, setBusy] = useState<string | null>(null);

  const download = async (kind: string) => {
    setBusy(kind);
    try {
      const ds = await mockApi.reports(scope, kind);
      if (ds.rows.length === 0) return toast.warning('No data', 'The report has no rows for the current period.');
      downloadText(ds.filename, toCsv(ds.headers, ds.rows));
      toast.success('Report downloaded', `${ds.filename} · ${ds.rows.length} fila(s)`);
    } catch (e) {
      toast.error('Unable to generate report', e instanceof Error ? e.message : undefined);
    } finally { setBusy(null); }
  };

  return (
    <>
      <PageHeader title="Reports & Export" subtitle="Download CSV files compatible with Excel. You will only see reports available to your role." source="mock" />
      <div className="fl-grid fl-grid-3">
        {REPORTS.filter((r) => r.roles.includes(scope.role)).map((r) => (
          <article className="fl-card fl-report" key={r.kind}>
            <div className="fl-report-ico"><FileSpreadsheet size={22} /></div>
            <div><h3 style={{ fontSize: '1.02rem' }}>{r.title}</h3><p className="fl-muted" style={{ fontSize: '0.86rem', marginTop: 4 }}>{r.description}</p></div>
            <Button variant="secondary" icon={<Download size={16} />} loading={busy === r.kind} onClick={() => download(r.kind)}>Download CSV</Button>
          </article>
        ))}
      </div>
    </>
  );
};
