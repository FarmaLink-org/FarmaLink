import React, { useEffect, useState } from 'react';
import { farmaLinkApi } from '../services/apiClient';
import { AuthProvidersResponse } from '../types/farmalink';

interface DirectoryGroupMapping {
  adGroup: string;
  role: string;
  scope: string;
  sampleAccount: string;
}

const DIRECTORY_MAPPINGS: DirectoryGroupMapping[] = [
  {
    adGroup: 'CN=GRP_FL_PHARMACY,OU=Roles,DC=corp,DC=farmalink,DC=local',
    role: 'PHARMACY',
    scope: 'Registro de consumo en sucursal, validación de cupo y campañas',
    sampleAccount: 'farmacia@farmalink.local'
  },
  {
    adGroup: 'CN=GRP_FL_COMPANY_HR,OU=Roles,DC=corp,DC=farmalink,DC=local',
    role: 'COMPANY',
    scope: 'Empleados, cupos, desvinculaciones y conciliación de rol de pagos',
    sampleAccount: 'rrhh@empresa.local'
  },
  {
    adGroup: 'CN=GRP_FL_PLATFORM_ADMIN,OU=Roles,DC=corp,DC=farmalink,DC=local',
    role: 'ADMIN',
    scope: 'Empresas, farmacias, sucursales, convenios y federación AD',
    sampleAccount: 'admin@farmalink.local'
  }
];

export const IdentityDirectoryPage: React.FC = () => {
  const [providerInfo, setProviderInfo] = useState<AuthProvidersResponse | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  useEffect(() => {
    farmaLinkApi
      .getAuthProviders()
      .then((data) => {
        setProviderInfo(data);
        setErrorMsg(null);
      })
      .catch(() => {
        setErrorMsg(
          'Identity Service (:8081) no está encendido todavía. Mostrando configuración base esperada.'
        );
      });
  }, []);

  return (
    <section className="fl-card">
      <h2 style={{ marginTop: 0, color: 'var(--fl-primary-dark)' }}>
        Usuarios, Roles y Federación con Active Directory
      </h2>
      <p style={{ color: 'var(--fl-text-muted)' }}>
        RF-16 y RNF-01: Control de acceso por rol (Farmacia, Empresa, Administrador) e integración con Active Directory.
      </p>

      {errorMsg && <p className="fl-status-warn">{errorMsg}</p>}

      <ul style={{ paddingLeft: 20 }}>
        <li>
          <strong>Estado Active Directory:</strong>{' '}
          {providerInfo
            ? providerInfo.activeDirectoryEnabled
              ? 'Habilitado'
              : 'Modo base deshabilitado'
            : 'Pendiente de consulta'}
        </li>
        <li>
          <strong>Dominio corporativo:</strong>{' '}
          {providerInfo ? providerInfo.directoryDomain : 'corp.farmalink.local'}
        </li>
        <li>
          <strong>Tipo de proveedor:</strong>{' '}
          {providerInfo ? providerInfo.providerType : 'LDAP_OIDC'}
        </li>
        <li>
          <strong>Roles soportados:</strong>{' '}
          {providerInfo ? providerInfo.roles.join(', ') : 'PHARMACY, COMPANY, ADMIN'}
        </li>
      </ul>

      <h3 style={{ marginTop: 20, marginBottom: 6, color: 'var(--fl-primary-dark)' }}>
        Mapeo Base de Grupos / Roles
      </h3>
      <div className="fl-table-wrap">
        <table className="fl-table">
          <thead>
            <tr>
              <th>Rol</th>
              <th>Grupo / DN en Directorio</th>
              <th>Alcance Operativo</th>
              <th>Cuenta Demo</th>
            </tr>
          </thead>
          <tbody>
            {DIRECTORY_MAPPINGS.map((item) => (
              <tr key={item.role}>
                <td>
                  <span className="fl-status-ok">{item.role}</span>
                </td>
                <td>{item.adGroup}</td>
                <td>{item.scope}</td>
                <td>{item.sampleAccount}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  );
};