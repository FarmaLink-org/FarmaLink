import React from 'react';
import { NavSection, UserRole } from '../types/farmalink';
import { RoleSelector } from './RoleSelector';

interface LayoutShellProps {
  activeSection: NavSection;
  onNavigate: (section: NavSection) => void;
  selectedRole: UserRole;
  onSelectRole: (role: UserRole) => void;
  children: React.ReactNode;
}

const NAV_ITEMS: { id: NavSection; label: string }[] = [
  { id: 'dashboard', label: 'Dashboard por Rol' },
  { id: 'agreements', label: 'Convenios y Sucursales' },
  { id: 'employees-quota', label: 'Empleados y Cupos' },
  { id: 'consumption', label: 'Consumos y Conciliación' },
  { id: 'campaigns', label: 'Campañas Farmacéuticas' },
  { id: 'identity-ad', label: 'Identidad y Active Directory' }
];

export const LayoutShell: React.FC<LayoutShellProps> = ({
  activeSection,
  onNavigate,
  selectedRole,
  onSelectRole,
  children
}) => {
  return (
    <div className="fl-app">
      <aside className="fl-sidebar">
        <div className="fl-brand">
          <div className="fl-brand-mark">FL</div>
          <div>
            <h1 className="fl-brand-title">FarmaLink</h1>
            <p className="fl-brand-sub">Convenios y Nómina · Web</p>
          </div>
        </div>

        <nav className="fl-nav" aria-label="Navegación principal">
          {NAV_ITEMS.map((item) => (
            <button
              key={item.id}
              type="button"
              className={`fl-nav-btn ${activeSection === item.id ? 'active' : ''}`}
              onClick={() => onNavigate(item.id)}
            >
              {item.label}
            </button>
          ))}
        </nav>
      </aside>

      <main className="fl-main">
        <header className="fl-topbar">
          <div>
            <strong style={{ color: 'var(--fl-primary-dark)' }}>
              Plataforma Multiempresa de Beneficios Farmacéuticos
            </strong>
            <div style={{ fontSize: '0.82rem', color: 'var(--fl-text-muted)' }}>
              Aislamiento por rol y trazabilidad de consumo para descuento en rol de pagos
            </div>
          </div>
          <RoleSelector selectedRole={selectedRole} onSelectRole={onSelectRole} />
        </header>

        {children}
      </main>
    </div>
  );
};