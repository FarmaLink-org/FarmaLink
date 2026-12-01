import React from 'react';
import { Activity, AlertTriangle, Building2, Clock, DollarSign, Handshake, Pill, Receipt, Target, Users, Wallet, type LucideIcon } from 'lucide-react';
import type { Kpi } from '../../types/farmalink';

const ICONS: Record<Kpi['icon'], LucideIcon> = {
  money: DollarSign, receipt: Receipt, pill: Pill, clock: Clock, users: Users, alert: AlertTriangle,
  building: Building2, handshake: Handshake, activity: Activity, target: Target, wallet: Wallet
};

export const KpiCard: React.FC<{ kpi: Kpi }> = ({ kpi }) => {
  const Icon = ICONS[kpi.icon];
  return (
    <article className={`fl-card fl-kpi tone-${kpi.tone}`}>
      <div className="fl-kpi-top">
        <span className="fl-kpi-label">{kpi.label}</span>
        <span className="fl-kpi-ico"><Icon size={18} /></span>
      </div>
      <div className="fl-kpi-value">{kpi.value}</div>
      <div className="fl-kpi-hint">{kpi.hint}</div>
    </article>
  );
};
