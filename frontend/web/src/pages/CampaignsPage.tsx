import React from 'react';
import { CampaignItem } from '../types/farmalink';

const SAMPLE_CAMPAIGNS: CampaignItem[] = [
  {
    id: 'CMP-2026-01',
    name: 'Prevención Respiratoria y Vitaminas',
    period: '2026-11-01 a 2026-11-30',
    benefitRule: '+$30 de cupo adicional en antigripales y vitamina C',
    participants: 48,
    status: 'ACTIVE'
  }
];

export const CampaignsPage: React.FC = () => {
  return (
    <section className="fl-card">
      <h2 style={{ marginTop: 0, color: 'var(--fl-primary-dark)' }}>
        Campañas de Consumo de Medicamentos
      </h2>
      <p style={{ color: 'var(--fl-text-muted)' }}>
        RF-12: Creación, aprobación entre empresa y farmacia, seguimiento y cierre de campañas.
      </p>

      <table className="fl-table">
        <thead>
          <tr>
            <th>Código</th>
            <th>Campaña</th>
            <th>Vigencia</th>
            <th>Beneficio</th>
            <th>Participantes</th>
            <th>Estado</th>
          </tr>
        </thead>
        <tbody>
          {SAMPLE_CAMPAIGNS.map((c) => (
            <tr key={c.id}>
              <td>{c.id}</td>
              <td>{c.name}</td>
              <td>{c.period}</td>
              <td>{c.benefitRule}</td>
              <td>{c.participants}</td>
              <td>
                <span className="fl-status-ok">{c.status}</span>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
};