import React, { useState } from 'react';
import { Calendar, Check, Megaphone, Plus, Users, X, XCircle, Building2, Store } from 'lucide-react';
import { useScope } from '../auth/AuthContext';
import { mockApi } from '../mocks/mockApi';
import { useMockQuery } from '../hooks/useMockQuery';
import { useRun } from '../hooks/useRun';
import { can } from '../config/permissions';
import { dateOnly, money, ymd } from '../utils/format';
import type { CampaignView } from '../types/farmalink';
import { Badge, Button, Card, EmptyState, ErrorState, Field, PageHeader, Skeleton, Tabs } from '../components/ui/Primitives';
import { ConfirmDialog, Modal } from '../components/ui/Modal';
import { CampaignBadge } from '../components/ui/StatusBadges';

const CATEGORIES = ['Pain relief', 'Antibiotics', 'Allergy relief', 'Gastrointestinal', 'Vitamins', 'Respiratory care', 'First aid', 'Medical devices', 'Dermocosmetics', 'Cardiometabolic care'];

export const CampaignsPage: React.FC = () => {
  const { scope } = useScope();
  const { run, busy } = useRun();
  const [filter, setFilter] = useState('ALL');
  const [creating, setCreating] = useState(false);
  const [reject, setReject] = useState<CampaignView | null>(null);
  const [close, setClose] = useState<CampaignView | null>(null);
  const today = ymd(new Date());
  const [f, setF] = useState({ name: '', description: '', counterpartId: '', startDate: today, endDate: today, category: 'Vitamins', bonusQuota: '20' });

  const q = useMockQuery(() => mockApi.campaigns(scope), [scope.tenantId, scope.role]);
  const all = q.data ?? [];
  const list = all.filter((c) => filter === 'ALL' || c.status === filter);
  const counterparts = mockApi.campaignCounterparts(scope);
  const canCreate = can(scope.role, 'campaign.create');
  const waitingMe = (c: CampaignView) => c.status === 'PENDING_APPROVAL' && can(scope.role, 'campaign.approve') && c.proposedBy !== scope.role && (scope.role === 'COMPANY' ? !c.companyApproved : !c.pharmacyApproved);

  return (
    <>
      <PageHeader title="Campaigns" subtitle="Temporary benefits agreed between companies and pharmacies: additional limits by product category." source="mock"
        actions={canCreate ? <Button icon={<Plus size={17} />} onClick={() => setCreating(true)}>New campaign</Button> : undefined} />
      <Tabs value={filter} onChange={setFilter} tabs={[
        { id: 'ALL', label: 'All', count: all.length },
        { id: 'PENDING_APPROVAL', label: 'Awaiting approval', count: all.filter((c) => c.status === 'PENDING_APPROVAL').length },
        { id: 'ACTIVE', label: 'Active', count: all.filter((c) => c.status === 'ACTIVE').length },
        { id: 'CLOSED', label: 'Closed', count: all.filter((c) => c.status === 'CLOSED' || c.status === 'REJECTED').length }
      ].map((t) => t)} />

      {q.loading ? <div className="fl-camp-grid">{[0, 1, 2].map((i) => <Card key={i}><Skeleton h={120} /></Card>)}</div> : q.error ? <ErrorState message={q.error} onRetry={q.refetch} /> : list.length === 0 ? (
        <Card><EmptyState icon={<Megaphone size={26} />} title="No campaigns in this view" message={canCreate ? 'Propose a campaign to your partner organization and offer an additional benefit limit.' : 'Campaigns agreed between companies and pharmacies will appear here.'} action={canCreate ? <Button icon={<Plus size={16} />} onClick={() => setCreating(true)}>New campaign</Button> : undefined} /></Card>
      ) : (
        <div className="fl-camp-grid">
          {list.filter((c) => filter !== 'CLOSED' || c.status === 'CLOSED' || c.status === 'REJECTED').map((c) => (
            <article className="fl-card fl-camp" key={c.id}>
              <div className="fl-row fl-between" style={{ alignItems: 'flex-start', flexWrap: 'nowrap' }}>
                <div><div className="fl-cell-sub">{c.id}</div><h4>{c.name}</h4></div>
                <CampaignBadge status={c.status} />
              </div>
              <p className="fl-muted" style={{ fontSize: '0.86rem' }}>{c.description}</p>
              <div className="fl-camp-meta">
                <div><Building2 size={15} />{c.companyName}</div>
                <div><Store size={15} />{c.pharmacyName}</div>
                <div><Calendar size={15} />{dateOnly(c.startDate)} → {dateOnly(c.endDate)}</div>
                <div><Megaphone size={15} />{c.benefitRule}</div>
                {c.status === 'ACTIVE' && <div><Users size={15} />{c.participants} participant(s) · {money(c.amountConsumed)} used in this category</div>}
              </div>
              {c.status === 'PENDING_APPROVAL' && (
                <div className="fl-approvals">
                  <Badge tone={c.companyApproved ? 'ok' : 'warn'}>Company {c.companyApproved ? 'approved' : 'pending'}</Badge>
                  <Badge tone={c.pharmacyApproved ? 'ok' : 'warn'}>Pharmacy {c.pharmacyApproved ? 'approved' : 'pending'}</Badge>
                </div>
              )}
              <div className="fl-camp-actions">
                {waitingMe(c) && <>
                  <Button size="sm" variant="success" icon={<Check size={15} />} onClick={() => run(() => mockApi.respondCampaign(scope, c.id, true), { title: 'Campaign approved' })}>Approve</Button>
                  <Button size="sm" variant="secondary" icon={<X size={15} />} onClick={() => setReject(c)}>Reject</Button>
                </>}
                {c.status === 'PENDING_APPROVAL' && !waitingMe(c) && scope.role !== 'ADMIN' && <span className="fl-cell-sub">Waiting for the other organization’s response.</span>}
                {c.status === 'ACTIVE' && can(scope.role, 'campaign.close') && <Button size="sm" variant="secondary" icon={<XCircle size={15} />} onClick={() => setClose(c)}>Close campaign</Button>}
              </div>
            </article>
          ))}
        </div>
      )}

      {creating && (
        <Modal title="New campaign" subtitle="It will remain pending until the other organization approves it." onClose={() => setCreating(false)}
          footer={<><Button variant="secondary" onClick={() => setCreating(false)}>Cancel</Button><Button type="submit" form="camp-form" loading={busy}>Submit campaign</Button></>}>
          <form id="camp-form" className="fl-form" onSubmit={async (e) => {
            e.preventDefault();
            const r = await run(() => mockApi.createCampaign(scope, { ...f, bonusQuota: Number(f.bonusQuota) }), { title: 'Campaign submitted', message: 'The other organization has been notified for approval.' });
            if (r.ok) setCreating(false);
          }}>
            <Field label="Name"><input className="fl-input" required minLength={4} value={f.name} onChange={(e) => setF({ ...f, name: e.target.value })} /></Field>
            <Field label="Description"><textarea className="fl-textarea" value={f.description} onChange={(e) => setF({ ...f, description: e.target.value })} /></Field>
            <div className="fl-form-grid">
              <Field label={scope.role === 'COMPANY' ? 'Pharmacy' : 'Company'} hint="Only organizations with an active agreement.">
                <select className="fl-select" required value={f.counterpartId} onChange={(e) => setF({ ...f, counterpartId: e.target.value })}>
                  <option value="">Select…</option>{counterparts.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
                </select>
              </Field>
              <Field label="Eligible category">
                <select className="fl-select" value={f.category} onChange={(e) => setF({ ...f, category: e.target.value })}>{CATEGORIES.map((c) => <option key={c}>{c}</option>)}</select>
              </Field>
              <Field label="Start date"><input className="fl-input" type="date" required value={f.startDate} onChange={(e) => setF({ ...f, startDate: e.target.value })} /></Field>
              <Field label="End date"><input className="fl-input" type="date" required min={f.startDate} value={f.endDate} onChange={(e) => setF({ ...f, endDate: e.target.value })} /></Field>
              <Field label="Additional benefit limit per employee (USD)"><input className="fl-input" type="number" min="1" step="0.01" required value={f.bonusQuota} onChange={(e) => setF({ ...f, bonusQuota: e.target.value })} /></Field>
            </div>
          </form>
        </Modal>
      )}
      {reject && <ConfirmDialog title="Reject campaign" tone="danger" confirmLabel="Reject" message={`"${reject.name}" will be rejected and cannot be reactivated.`} onCancel={() => setReject(null)}
        onConfirm={async () => { const r = await run(() => mockApi.respondCampaign(scope, reject.id, false), { title: 'Campaign rejected' }); if (r.ok) setReject(null); }} />}
      {close && <ConfirmDialog title="Close campaign" tone="warn" confirmLabel="Close campaign" message={`The additional benefit limit of ${money(close.bonusQuota)} will be removed for employees of ${close.companyName}.`} onCancel={() => setClose(null)}
        onConfirm={async () => { const r = await run(() => mockApi.closeCampaign(scope, close.id), { title: 'Campaign closed' }); if (r.ok) setClose(null); }} />}
    </>
  );
};
