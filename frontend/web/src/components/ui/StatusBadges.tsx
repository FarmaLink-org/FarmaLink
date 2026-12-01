import React from 'react';
import { Badge } from './Primitives';
import type { AgreementStatus, CampaignStatus, ConsumptionStatus, EmploymentStatus, ReconciliationStatus } from '../../types/farmalink';

export const AgreementBadge: React.FC<{ status: AgreementStatus }> = ({ status }) => {
  const map = { ACTIVE: ['ok', 'Active'], PENDING_REVIEW: ['warn', 'Under review'], SUSPENDED: ['danger', 'Suspended'], EXPIRED: ['neutral', 'Expired'] } as const;
  return <Badge tone={map[status][0]}>{map[status][1]}</Badge>;
};

export const EmploymentBadge: React.FC<{ status: EmploymentStatus }> = ({ status }) => {
  const map = { ACTIVE: ['ok', 'Active'], OFFBOARDED_PENDING: ['danger', 'Offboarded · open balance'], OFFBOARDED_SETTLED: ['neutral', 'Offboarded · settled'] } as const;
  return <Badge tone={map[status][0]}>{map[status][1]}</Badge>;
};

export const CampaignBadge: React.FC<{ status: CampaignStatus }> = ({ status }) => {
  const map = { PENDING_APPROVAL: ['warn', 'Pending approval'], ACTIVE: ['ok', 'Active'], REJECTED: ['danger', 'Rejected'], CLOSED: ['neutral', 'Closed'] } as const;
  return <Badge tone={map[status][0]}>{map[status][1]}</Badge>;
};

export const ConsumptionBadge: React.FC<{ status: ConsumptionStatus }> = ({ status }) =>
  status === 'VALIDATED' ? <Badge tone="ok">Validated</Badge> : <Badge tone="neutral">Voided</Badge>;

export const ReconciliationBadge: React.FC<{ status: ReconciliationStatus }> = ({ status }) =>
  status === 'APPROVED' ? <Badge tone="ok">Approved</Badge> : <Badge tone="warn">Draft</Badge>;
