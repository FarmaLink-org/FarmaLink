import React, { useEffect, useState } from 'react';
import { farmaLinkApi } from '../services/apiClient';
import { AuthProvidersResponse } from '../types/farmalink';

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
          {providerInfo ? (providerInfo.activeDirectoryEnabled ? 'Habilitado' : 'Modo base deshabilitado') : 'Pendiente de consulta'}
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
    </section>
  );
};