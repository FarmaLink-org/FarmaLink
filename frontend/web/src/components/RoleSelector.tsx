import React from 'react';
import { UserRole } from '../types/farmalink';

interface RoleSelectorProps {
  selectedRole: UserRole;
  onSelectRole: (role: UserRole) => void;
}

const ROLE_LABELS: Record<UserRole, string> = {
  PHARMACY: 'Farmacia',
  COMPANY: 'Empresa (RR. HH. / Nómina)',
  ADMIN: 'Administrador'
};

export const RoleSelector: React.FC<RoleSelectorProps> = ({
  selectedRole,
  onSelectRole
}) => {
  const roles: UserRole[] = ['PHARMACY', 'COMPANY', 'ADMIN'];

  return (
    <div className="fl-role-group" aria-label="Selector de rol">
      <span style={{ fontSize: '0.85rem', color: 'var(--fl-text-muted)', fontWeight: 600 }}>
        Rol activo:
      </span>
      {roles.map((role) => (
        <button
          key={role}
          type="button"
          className={`fl-role-pill ${selectedRole === role ? 'active' : ''}`}
          onClick={() => onSelectRole(role)}
        >
          {ROLE_LABELS[role]}
        </button>
      ))}
    </div>
  );
};