import React, { useState } from 'react';
import { AuthenticatedUserSession, NavSection } from '../types/farmalink';

interface LayoutShellProps {
  session: AuthenticatedUserSession;
  allowedSections: NavSection[];
  activeSection: NavSection;
  onNavigate: (section: NavSection) => void;
  onLogout: () => void;
  children: React.ReactNode;
}

const ALL_NAV_ITEMS: { id: NavSection; label: string }[] = [
  { id: 'dashboard', label: 'Dashboard por Rol' },
  { id: 'agreements', label: 'Convenios y Sucursales' },
  { id: 'employees-quota', label: 'Empleados y Cupos' },
  { id: 'consumption', label: 'Consumos y Conciliación' },
  { id: 'campaigns', label: 'Campañas Farmacéuticas' },
  { id: 'identity-ad', label: 'Identidad y Active Directory' }
];

const ROLE_BADGE: Record<string, string> = {
  PHARMACY: 'Rol: Farmacia',
  COMPANY: 'Rol: Empresa (RR.HH. / Nómina)',
  ADMIN: 'Rol: Administrador'
};

export const LayoutShell: React.FC<LayoutShellProps> = ({
  session,
  allowedSections,
  activeSection,
  onNavigate,
  onLogout,
  children
}) => {
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  const visibleNav = ALL_NAV_ITEMS.filter((item) => allowedSections.includes(item.id));

  const handleSelectSection = (sec: NavSection) => {
    onNavigate(sec);
    setMobileMenuOpen(false);
  };

  return (
    <div className="fl-app">
      <aside className={`fl-sidebar ${mobileMenuOpen ? 'open' : ''}`}>
        <div className="fl-brand">
          <div className="fl-brand-mark">FL</div>
          <div>
            <h1 className="fl-brand-title">FarmaLink</h1>
            <p className="fl-brand-sub">Convenios y Nómina · Web</p>
          </div>
        </div>

        <nav className="fl-nav" aria-label="Navegación principal">
          {visibleNav.map((item) => (
            <button
              key={item.id}
              type="button"
              className={`fl-nav-btn ${activeSection === item.id ? 'active' : ''}`}
              onClick={() => handleSelectSection(item.id)}
            >
              {item.label}
            </button>
          ))}
        </nav>

        <div className="fl-session-box">
          <div className="fl-session-user">{session.fullName}</div>
          <div className="fl-session-meta">{session.authSource}</div>
          <button type="button" className="fl-btn-logout" onClick={onLogout}>
            Cerrar sesión
          </button>
        </div>
      </aside>

      <main className="fl-main">
        <header className="fl-topbar">
          <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
            <button
              type="button"
              className="fl-burger-btn"
              aria-label="Abrir menú"
              onClick={() => setMobileMenuOpen((prev) => !prev)}
            >
              ☰
            </button>
            <div>
              <strong style={{ color: 'var(--fl-primary-dark)' }}>
                {ROLE_BADGE[session.role] || session.role}
              </strong>
              <div style={{ fontSize: '0.82rem', color: 'var(--fl-text-muted)' }}>
                Tenant: {session.tenantId} · Usuario: {session.username}
              </div>
            </div>
          </div>
        </header>

        {children}
      </main>
    </div>
  );
};