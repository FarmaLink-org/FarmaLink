import React, { useEffect, useState } from 'react';
import { CheckCircle2, KeyRound, ShieldCheck, XCircle } from 'lucide-react';
import { useScope } from '../auth/AuthContext';
import { farmaLinkApi } from '../services/apiClient';
import { dateTime } from '../utils/format';
import type { AuthProvidersResponse, ServiceHealthResponse } from '../types/farmalink';
import { Alert, Badge, Card, PageHeader, Skeleton } from '../components/ui/Primitives';

/** Módulo 100 % real: consulta Identity y Organization. No contiene datos simulados. */
export const IdentityDirectoryPage: React.FC = () => {
  const { session } = useScope();
  const [providers, setProviders] = useState<AuthProvidersResponse | null>(null);
  const [identity, setIdentity] = useState<ServiceHealthResponse | null>(null);
  const [org, setOrg] = useState<ServiceHealthResponse | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    farmaLinkApi.getAuthProviders().then(setProviders).catch((e: Error) => setError(e.message));
    farmaLinkApi.getIdentityHealth().then(setIdentity).catch(() => undefined);
    farmaLinkApi.getOrganizationHealth().then(setOrg).catch(() => undefined);
  }, []);

  const u = session.identityUser;
  const ctx = session.organizationContext;
  const svc = (name: string, s: ServiceHealthResponse | null) => (
    <div className="fl-list-item">
      <span className="fl-row" style={{ gap: 12 }}>{s ? <CheckCircle2 size={20} color="#0b8a7a" /> : <XCircle size={20} color="#8397ad" />}<span><span className="fl-cell-main">{name}</span><div className="fl-cell-sub">{s ? `v${s.version} · ${s.environment} · ${dateTime(s.timestamp)}` : 'Unavailable'}</div></span></span>
      {s ? <Badge tone="ok">{s.status}</Badge> : <Badge tone="danger">Offline</Badge>}
    </div>
  );

  return (
    <>
      <PageHeader title="Identity & Access" subtitle="Identity status, directory provider and active session. Information provided by live microservices." source="live" />
      {error && <Alert tone="danger" title="Unable to retrieve Identity information">{error}</Alert>}
      <div className="fl-grid fl-grid-2">
        <Card title="Authentication provider" subtitle="GET /api/v1/identity/auth/providers" actions={<KeyRound size={18} color="#1d63b8" />}>
          {!providers ? <Skeleton h={90} /> : (
            <dl className="fl-kv">
              <dt>Provider type</dt><dd>{providers.providerType}</dd>
              <dt>Active Directory</dt><dd>{providers.activeDirectoryEnabled ? <Badge tone="ok">Enabled</Badge> : <Badge tone="neutral">Simulated (disabled)</Badge>}</dd>
              <dt>Domain</dt><dd>{providers.directoryDomain}</dd>
              <dt>Configured roles</dt><dd className="fl-row">{providers.roles.map((r) => <Badge key={r} tone="info" dot={false}>{r}</Badge>)}</dd>
            </dl>
          )}
        </Card>
        <Card title="Services" subtitle="Integrated microservice health" actions={<ShieldCheck size={18} color="#1d63b8" />}>
          <div className="fl-list">{svc('Identity Service :8081', identity)}{svc('Organization Service :8082', org)}</div>
        </Card>
      </div>
      <div className="fl-grid fl-grid-2">
        <Card title="Current session">
          <dl className="fl-kv">
            <dt>Username</dt><dd>{u.username}</dd><dt>Full name</dt><dd>{u.fullName}</dd><dt>Role</dt><dd>{u.role}</dd><dt>Workspace</dt><dd>{u.tenantId}</dd>
            <dt>Source</dt><dd>{u.authSource}</dd><dt>Expires</dt><dd>{dateTime(u.expiresAt)}</dd>
          </dl>
        </Card>
        <Card title="Organization context">
          {ctx ? (
            <dl className="fl-kv">
              <dt>Scope</dt><dd>{ctx.scopeTitle}</dd><dt>Synchronized</dt><dd>{dateTime(ctx.syncedAt)}</dd>
              <dt>Available modules</dt><dd className="fl-row">{ctx.allowedModules.map((m) => <Badge key={m} tone="info" dot={false}>{m}</Badge>)}</dd>
            </dl>
          ) : <Alert tone="warn" title="Organization service unavailable">Default role permissions are being applied.</Alert>}
        </Card>
      </div>
    </>
  );
};
