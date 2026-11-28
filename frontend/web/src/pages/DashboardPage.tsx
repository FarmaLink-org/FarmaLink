import React, { useEffect, useState } from 'react';
import { farmaLinkApi } from '../services/apiClient';
import { KpiMetric, LoginResult, ServiceHealthResponse, UserRole } from '../types/farmalink';

interface DashboardPageProps {
  role: UserRole;
  loginResult: LoginResult;
}

const KPIS_BY_ROLE: Record<UserRole, KpiMetric[]> = {
  PHARMACY: [
    { label: 'Consumo Total por Sucursal', value: '$4,820.00', hint: 'Mes en curso · Sin Excel' },
    { label: 'Número de Atenciones', value: '134', hint: 'Validación de cupo en línea' },
    { label: 'Medicamentos Más Dispensados', value: 'Vitamina C / Analgésicos', hint: 'Top categorías del periodo' },
    { label: 'Pendiente de Conciliación', value: '$1,190.00', hint: 'Cierre mensual en curso' }
  ],
  COMPANY: [
    { label: 'Consumo vs. Cupo Asignado', value: '68.4%', hint: '$18,460 de $27,000 asignados' },
    { label: 'Empleados Cerca/Sobre Cupo', value: '5', hint: 'Requieren revisión de RR. HH.' },
    { label: 'Desvinculados con Consumo Abierto', value: '2', hint: 'Alerta previa a liquidación' },
    { label: 'Total a Descontar en Rol', value: '$17,910.00', hint: 'Pendiente de aprobación final' }
  ],
  ADMIN: [
    { label: 'Empresas y Farmacias Activas', value: '6 Emp. / 9 Far.', hint: 'Multi-tenant aislado' },
    { label: 'Convenios Vigentes', value: '11', hint: 'Reglas de cupo activas' },
    { label: 'Transacciones Procesadas', value: '1,420', hint: 'Canal API y eventos' },
    { label: 'Alertas e Incidencias', value: '1', hint: 'Monitoreo de servicios' }
  ]
};

export const DashboardPage: React.FC<DashboardPageProps> = ({ role, loginResult }) => {
  const [identityHealth, setIdentityHealth] = useState<string>('UP (:8081)');
  const [orgHealth, setOrgHealth] = useState<string>(
    loginResult.organizationServiceOnline ? 'UP (:8082)' : 'No conectado en :8082'
  );

  useEffect(() => {
    farmaLinkApi
      .getIdentityHealth()
      .then((res: ServiceHealthResponse) => setIdentityHealth(`${res.status} (${res.service})`))
      .catch(() => setIdentityHealth('Sin respuesta en :8081'));

    farmaLinkApi
      .getOrganizationHealth()
      .then((res: ServiceHealthResponse) => setOrgHealth(`${res.status} (${res.service})`))
      .catch(() => setOrgHealth('Sin respuesta en :8082'));
  }, []);

  return (
    <section>
      <div className="fl-grid-kpis">
        {KPIS_BY_ROLE[role].map((kpi) => (
          <article key={kpi.label} className="fl-card">
            <div className="fl-kpi-label">{kpi.label}</div>
            <div className="fl-kpi-value">{kpi.value}</div>
            <span className="fl-kpi-badge">{kpi.hint}</span>
          </article>
        ))}
      </div>

      <div className="fl-card">
        <h2 style={{ marginTop: 0, color: 'var(--fl-primary-dark)' }}>
          Estado de Microservicios y Sesión Activa
        </h2>
        <p style={{ color: 'var(--fl-text-muted)', marginTop: 0 }}>
          {loginResult.organizationContext?.scopeTitle || 'Contexto operativo de FarmaLink'}
        </p>
        <ul style={{ margin: 0, paddingLeft: 20 }}>
          <li>
            <strong>Identity Service (:8081):</strong>{' '}
            <span className="fl-status-ok">{identityHealth}</span>
          </li>
          <li>
            <strong>Organization Service (:8082):</strong>{' '}
            <span className={orgHealth.startsWith('UP') ? 'fl-status-ok' : 'fl-status-warn'}>
              {orgHealth}
            </span>
          </li>
          <li>
            <strong>Origen de autenticación:</strong> {loginResult.identityUser.authSource}
          </li>
        </ul>
      </div>
    </section>
  );
};