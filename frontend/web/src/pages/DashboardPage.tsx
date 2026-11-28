import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, CheckCircle2, PlusCircle, XCircle } from 'lucide-react';
import { useScope } from '../auth/AuthContext';
import { mockApi } from '../mocks/mockApi';
import { useMockQuery } from '../hooks/useMockQuery';
import { farmaLinkApi } from '../services/apiClient';
import { money, periodLabel, dateTime } from '../utils/format';
import type { AdminDashboard, CompanyDashboard, PharmacyDashboard, ServiceHealthResponse } from '../types/farmalink';
import { Badge, Button, Card, EmptyState, ErrorState, PageHeader, Progress, SkeletonCards, SourceTag, Skeleton } from '../components/ui/Primitives';
import { KpiCard } from '../components/ui/Kpi';
import { AreaChart, BarChart, Donut, HBarList } from '../components/ui/Charts';
import { AgreementBadge, ConsumptionBadge, EmploymentBadge, ReconciliationBadge } from '../components/ui/StatusBadges';
import { can } from '../config/permissions';
import { ROLE_LABEL } from '../config/modules';

const ServicesCard: React.FC<{ orgOnline: boolean }> = ({ orgOnline }) => {
  const [identity, setIdentity] = useState<ServiceHealthResponse | null | 'down'>(null);
  const [org, setOrg] = useState<ServiceHealthResponse | null | 'down'>(null);
  useEffect(() => {
    farmaLinkApi.getIdentityHealth().then(setIdentity).catch(() => setIdentity('down'));
    farmaLinkApi.getOrganizationHealth().then(setOrg).catch(() => setOrg('down'));
  }, []);
  const row = (name: string, s: ServiceHealthResponse | null | 'down') => (
    <div className="fl-list-item">
      <span className="fl-row" style={{ gap: 12 }}>
        {s === null ? <span className="fl-spinner dark" /> : s === 'down' ? <XCircle size={20} color="#c93a3a" /> : <CheckCircle2 size={20} color="#0b8a7a" />}
        <span><span className="fl-cell-main">{name}</span><div className="fl-cell-sub">Live connection status</div></span>
      </span>
      {s === null ? <Skeleton h={20} w={60} /> : s === 'down' ? <Badge tone="danger">Unavailable</Badge> : <Badge tone="ok">{s.status}</Badge>}
    </div>
  );
  return (
    <Card title="Platform availability" subtitle="Live status of the services powering your workspace" actions={<SourceTag kind="live" label="Live" />}>
      <div className="fl-list">
        {row('Authentication', identity)}
        {row('Workspace', org === null && !orgOnline ? 'down' : org)}
      </div>
    </Card>
  );
};

const PharmacyView: React.FC<{ d: PharmacyDashboard }> = ({ d }) => (
  <>
    <div className="fl-grid fl-grid-kpis">{d.kpis.map((k) => <KpiCard key={k.label} kpi={k} />)}</div>
    <div className="fl-grid fl-grid-21">
      <Card title="Daily spending" subtitle="Last 14 days · USD"><AreaChart data={d.daily} /></Card>
      <Card title="By branch" subtitle="Current month">
        {d.byBranch.length ? <HBarList data={d.byBranch} /> : <EmptyState title="No transactions this month" />}
      </Card>
    </div>
    <div className="fl-grid fl-grid-21">
      <Card title="Recent transactions" actions={<Link to="/consumption"><Button size="sm" variant="ghost" icon={<ArrowRight size={15} />}>View all</Button></Link>} flush>
        {d.recent.length === 0 ? <EmptyState title="No activity yet" message="Record an employee purchase to see it here." /> : (
          <div className="fl-table-wrap">
            <table className="fl-table">
              <thead><tr><th>Ticket</th><th>Employee</th><th>Branch</th><th>Date</th><th className="num">Amount</th><th>Status</th></tr></thead>
              <tbody>
                {d.recent.map((c) => (
                  <tr key={c.id}>
                    <td className="fl-cell-main">{c.id}</td><td>{c.employeeName}<div className="fl-cell-sub">{c.companyName}</div></td><td>{c.branchName}</td>
                    <td>{dateTime(c.date)}</td><td className="num fl-strong">{money(c.total)}</td><td><ConsumptionBadge status={c.status} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>
      <Card title="Top dispensed products" subtitle="Units this month">
        {d.topProducts.length ? <HBarList data={d.topProducts} format={(n) => `${n} units`} color="#0b8a7a" /> : <EmptyState title="No data" />}
      </Card>
    </div>
  </>
);

const CompanyView: React.FC<{ d: CompanyDashboard }> = ({ d }) => (
  <>
    <div className="fl-grid fl-grid-kpis">{d.kpis.map((k) => <KpiCard key={k.label} kpi={k} />)}</div>
    <div className="fl-grid fl-grid-21">
      <Card title="Spending by department" subtitle="Active employees · current month">
        {d.byDepartment.length ? <BarChart data={d.byDepartment} /> : <EmptyState title="No transactions this month" />}
      </Card>
      <Card title="Benefit usage" subtitle="Assigned benefits vs. spending">
        <Donut data={[{ label: 'Used', value: Math.round(d.consumed) }, { label: 'Available', value: Math.max(Math.round(d.assigned - d.consumed), 0) }]} centerValue={`${Math.round(d.usagePct)}%`} centerLabel="used" />
        <div className="fl-alert fl-alert-info fl-mt" style={{ alignItems: 'center' }}>
          <span style={{ flex: 1 }}>Reconciliation for <strong>{periodLabel(d.reconciliation.period)}</strong> <ReconciliationBadge status={d.reconciliation.status} /></span>
          <Link to="/consumption"><Button size="sm" variant="secondary">Open</Button></Link>
        </div>
      </Card>
    </div>
    <Card title="Employees requiring attention" subtitle="Near benefit limits or with outstanding balances" actions={<Link to="/employees"><Button size="sm" variant="ghost" icon={<ArrowRight size={15} />}>View employees</Button></Link>} flush>
      {d.atRisk.length === 0 ? <EmptyState icon={<CheckCircle2 size={26} />} title="All clear" message="No employees are close to their benefit limit and there are no outstanding purchases." /> : (
        <div className="fl-table-wrap">
          <table className="fl-table">
            <thead><tr><th>Employee</th><th>Status</th><th>Benefit limit usage</th><th className="num">Used</th></tr></thead>
            <tbody>
              {d.atRisk.map((e) => (
                <tr key={e.id}>
                  <td><div className="fl-cell-main">{e.name}</div><div className="fl-cell-sub">{e.department}</div></td>
                  <td><EmploymentBadge status={e.status} /></td>
                  <td style={{ minWidth: 180 }}><Progress value={e.usagePct} /></td>
                  <td className="num fl-strong">{money(e.used)} <span className="fl-cell-sub">/ {money(e.effectiveQuota)}</span></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </Card>
  </>
);

const AdminView: React.FC<{ d: AdminDashboard }> = ({ d }) => (
  <>
    <div className="fl-grid fl-grid-kpis">{d.kpis.map((k) => <KpiCard key={k.label} kpi={k} />)}</div>
    <div className="fl-grid fl-grid-21">
      <Card title="Processed purchases" subtitle="Last 6 months · all companies"><AreaChart data={d.trend} /></Card>
      <Card title="Agreements by status"><Donut data={d.agreementsByStatus} centerLabel="agreements" /></Card>
    </div>
    <div className="fl-grid fl-grid-2">
      <Card title="Agreements under review" actions={<Link to="/agreements"><Button size="sm" variant="ghost" icon={<ArrowRight size={15} />}>Manage</Button></Link>} flush>
        {d.pendingAgreements.length === 0 ? <EmptyState icon={<CheckCircle2 size={26} />} title="No pending items" message="There are no agreements waiting for review." /> : (
          <div className="fl-table-wrap"><table className="fl-table"><tbody>
            {d.pendingAgreements.map((a) => (
              <tr key={a.id}><td><div className="fl-cell-main">{a.id}</div><div className="fl-cell-sub">{a.companyName} ↔ {a.pharmacyName}</div></td><td className="num">{money(a.defaultQuota)}</td><td><AgreementBadge status={a.status} /></td></tr>
            ))}
          </tbody></table></div>
        )}
      </Card>
      <Card title="Companies with highest purchases" subtitle="Current month">
        {d.topCompanies.length ? <HBarList data={d.topCompanies} /> : <EmptyState title="No transactions this month" />}
      </Card>
    </div>
  </>
);

export const DashboardPage: React.FC = () => {
  const { scope, session } = useScope();
  const q = useMockQuery(() => mockApi.dashboard(scope), [scope.role, scope.tenantId]);
  const first = scope.fullName.split('·')[0].trim().split(' ')[0];

  return (
    <>
      <PageHeader
        title={`Hello, ${first}`}
        subtitle={`${ROLE_LABEL[scope.role]} · ${session.organizationContext?.scopeTitle ?? 'Your operational overview'}`}
        source="mock"
        actions={scope.role === 'PHARMACY' && can(scope.role, 'consumption.register') ? <Link to="/consumption"><Button icon={<PlusCircle size={17} />}>Record purchase</Button></Link> : undefined}
      />
      {q.loading && <SkeletonCards />}
      {q.error && <ErrorState message={q.error} onRetry={q.refetch} />}
      {q.data && q.data.kpis.length > 0 && !q.loading && (
        <>
          {q.data.kind === 'PHARMACY' && <PharmacyView d={q.data} />}
          {q.data.kind === 'COMPANY' && <CompanyView d={q.data} />}
          {q.data.kind === 'ADMIN' && <AdminView d={q.data} />}
        </>
      )}
      <div className="fl-grid fl-grid-2">
        <ServicesCard orgOnline={session.organizationServiceOnline} />
        <Card title="Active session" subtitle="Data returned by Identity and Organization" actions={<SourceTag kind="live" label="Live" />}>
          <dl className="fl-kv">
            <dt>Usuario</dt><dd>{session.identityUser.username}</dd>
            <dt>Rol</dt><dd>{session.identityUser.role}</dd>
            <dt>Organization (workspace)</dt><dd>{session.identityUser.tenantId}</dd>
            <dt>Authentication source</dt><dd>{session.identityUser.authSource}</dd>
            <dt>Organization context</dt><dd>{session.organizationContext ? 'Synchronized' : 'Unavailable (using default permissions)'}</dd>
            <dt>Session expires</dt><dd>{dateTime(session.identityUser.expiresAt)}</dd>
          </dl>
        </Card>
      </div>
    </>
  );
};
