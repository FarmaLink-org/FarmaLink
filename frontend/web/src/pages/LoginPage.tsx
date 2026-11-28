import React, { useState } from 'react';
import { farmaLinkApi } from '../services/apiClient';
import { LoginResult, UserRole } from '../types/farmalink';

interface LoginPageProps {
  onLoginSuccess: (result: LoginResult) => void;
}

const QUICK_CREDENTIALS: {
  label: string;
  role: UserRole;
  identifier: string;
  password: string;
}[] = [
  {
    label: 'Farmacia',
    role: 'PHARMACY',
    identifier: 'farmacia@farmalink.local',
    password: 'Farma2026!'
  },
  {
    label: 'Empresa (RR.HH.)',
    role: 'COMPANY',
    identifier: 'rrhh@empresa.local',
    password: 'Empresa2026!'
  },
  {
    label: 'Administrador',
    role: 'ADMIN',
    identifier: 'admin@farmalink.local',
    password: 'Admin2026!'
  }
];

export const LoginPage: React.FC<LoginPageProps> = ({ onLoginSuccess }) => {
  const [identifier, setIdentifier] = useState('rrhh@empresa.local');
  const [password, setPassword] = useState('Empresa2026!');
  const [useActiveDirectory, setUseActiveDirectory] = useState(false);
  const [requestedRole, setRequestedRole] = useState<UserRole>('COMPANY');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setError(null);
    try {
      const result = await farmaLinkApi.loginWithMicroservices({
        identifier,
        password,
        useActiveDirectory,
        requestedRole
      });
      onLoginSuccess(result);
    } catch (err) {
      setError(
        err instanceof Error
          ? `${err.message}. Verifica que identity-service (:8081) esté en ejecución.`
          : 'Error al iniciar sesión'
      );
    } finally {
      setLoading(false);
    }
  };

  const fillPreset = (preset: (typeof QUICK_CREDENTIALS)[number]) => {
    setIdentifier(preset.identifier);
    setPassword(preset.password);
    setRequestedRole(preset.role);
    setError(null);
  };

  return (
    <div className="fl-login-wrapper">
      <div className="fl-login-card">
        <div className="fl-login-header">
          <div className="fl-brand-mark">FL</div>
          <div>
            <h1 className="fl-login-title">FarmaLink</h1>
            <p className="fl-login-sub">
              Acceso Multiempresa · Convenios, Cupos y Conciliación
            </p>
          </div>
        </div>

        <p style={{ fontSize: '0.86rem', color: 'var(--fl-text-muted)', marginTop: 0 }}>
          El acceso se valida contra <strong>Identity Service (:8081)</strong> y sincroniza
          permisos con <strong>Organization Service (:8082)</strong>.
        </p>

        <div className="fl-preset-row">
          {QUICK_CREDENTIALS.map((p) => (
            <button
              key={p.role}
              type="button"
              className={`fl-preset-btn ${requestedRole === p.role ? 'active' : ''}`}
              onClick={() => fillPreset(p)}
            >
              {p.label}
            </button>
          ))}
        </div>

        <form onSubmit={handleSubmit} className="fl-form">
          <label className="fl-label">
            Correo o usuario corporativo
            <input
              type="text"
              className="fl-input"
              value={identifier}
              onChange={(e) => setIdentifier(e.target.value)}
              required
            />
          </label>

          <label className="fl-label">
            Contraseña
            <input
              type="password"
              className="fl-input"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
            />
          </label>

          <label className="fl-checkbox-row">
            <input
              type="checkbox"
              checked={useActiveDirectory}
              onChange={(e) => setUseActiveDirectory(e.target.checked)}
            />
            <span>Autenticar mediante Active Directory (LDAP / OIDC)</span>
          </label>

          {useActiveDirectory && (
            <label className="fl-label">
              Rol asignado en directorio
              <select
                className="fl-input"
                value={requestedRole}
                onChange={(e) => setRequestedRole(e.target.value as UserRole)}
              >
                <option value="PHARMACY">Farmacia (PHARMACY)</option>
                <option value="COMPANY">Empresa / RR.HH. (COMPANY)</option>
                <option value="ADMIN">Administrador (ADMIN)</option>
              </select>
            </label>
          )}

          {error && <div className="fl-alert-err">{error}</div>}

          <button type="submit" className="fl-btn fl-btn-block" disabled={loading}>
            {loading ? 'Validando con microservicios...' : 'Iniciar Sesión'}
          </button>
        </form>
      </div>
    </div>
  );
};