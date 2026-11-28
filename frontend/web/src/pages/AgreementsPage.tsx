import React from 'react';
import { AgreementItem } from '../types/farmalink';

const SAMPLE_AGREEMENTS: AgreementItem[] = [
  {
    id: 'CONV-001',
    companyName: 'Andina Corporativa S.A.',
    pharmacyName: 'Boticas Salud Central',
    branchesCount: 4,
    monthlyQuotaLimit: 150,
    status: 'ACTIVE'
  },
  {
    id: 'CONV-002',
    companyName: 'Logística del Valle Cía. Ltda.',
    pharmacyName: 'Farmacia Cruz Verde Norte',
    branchesCount: 3,
    monthlyQuotaLimit: 120,
    status: 'PENDING_REVIEW'
  }
];

export const AgreementsPage: React.FC = () => {
  return (
    <section className="fl-card">
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12 }}>
        <div>
          <h2 style={{ margin: 0, color: 'var(--fl-primary-dark)' }}>
            Convenios Corporativos, Empresas, Farmacias y Sucursales
          </h2>
          <p style={{ margin: '4px 0 0', color: 'var(--fl-text-muted)' }}>
            RF-01 y RF-02: Vigencia de convenios, cupos mensuales y sucursales habilitadas.
          </p>
        </div>
        <button type="button" className="fl-btn">
          + Nuevo Convenio
        </button>
      </div>

      <table className="fl-table">
        <thead>
          <tr>
            <th>Código</th>
            <th>Empresa</th>
            <th>Farmacia</th>
            <th>Sucursales</th>
            <th>Cupo Mensual</th>
            <th>Estado</th>
          </tr>
        </thead>
        <tbody>
          {SAMPLE_AGREEMENTS.map((item) => (
            <tr key={item.id}>
              <td>{item.id}</td>
              <td>{item.companyName}</td>
              <td>{item.pharmacyName}</td>
              <td>{item.branchesCount}</td>
              <td>${item.monthlyQuotaLimit.toFixed(2)}</td>
              <td>
                <span className={item.status === 'ACTIVE' ? 'fl-status-ok' : 'fl-status-warn'}>
                  {item.status}
                </span>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
};