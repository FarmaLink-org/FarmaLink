import React, { useEffect, useRef, useState } from 'react';
import { API_BASE_URL, getAuthToken } from '../../services/httpClient';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import {
  AlertTriangle, BarChart3, Bell, Handshake, Info, LayoutDashboard, LogOut, Megaphone, Menu, Package, ShieldCheck, ShoppingBag, Users, type LucideIcon
} from 'lucide-react';
import { useAuth } from '../../auth/AuthContext';
import { MODULES, ROLE_LABEL, ROLE_SHORT } from '../../config/modules';
import { mockApi } from '../../mocks/mockApi';
import { getDb } from '../../mocks/store';
import { useMockQuery } from '../../hooks/useMockQuery';
import { initials } from '../../utils/format';
import type { NavSection } from '../../types/farmalink';
import { LogoMark } from './Logo';
import { Badge } from '../ui/Primitives';

const ICONS: Record<NavSection, LucideIcon> = {
  dashboard: LayoutDashboard, consumption: ShoppingBag, 'employees-quota': Users, catalog: Package, campaigns: Megaphone,
  agreements: Handshake, 'identity-ad': ShieldCheck, reports: BarChart3
};

function useOutsideClose(open: boolean, close: () => void) {
  const ref = useRef<HTMLDivElement>(null);
  useEffect(() => {
    if (!open) return;
    const h = (e: MouseEvent) => ref.current && !ref.current.contains(e.target as Node) && close();
    document.addEventListener('mousedown', h);
    return () => document.removeEventListener('mousedown', h);
  }, [open, close]);
  return ref;
}

export const AppShell: React.FC = () => {
  const { session, scope, allowedModules, signOut } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [mobileOpen, setMobileOpen] = useState(false);
  const [bellOpen, setBellOpen] = useState(false);
  const [userOpen, setUserOpen] = useState(false);
  const [remoteOrgName, setRemoteOrgName] = useState<string | null>(null);
  const bellRef = useOutsideClose(bellOpen, () => setBellOpen(false));
  const userRef = useOutsideClose(userOpen, () => setUserOpen(false));

  useEffect(() => setMobileOpen(false), [location.pathname]);

  const notifs = useMockQuery(() => (scope ? mockApi.notifications(scope) : []), [scope?.tenantId, scope?.role]);

  const db = getDb();
  const orgName = !scope
    ? undefined
    : scope.role === 'COMPANY'
    ? db.companies.find((c) => c.id === scope.tenantId)?.name
    : scope.role === 'PHARMACY'
    ? db.pharmacies.find((p) => p.id === scope.tenantId)?.name
    : 'Administration FarmaLink';

  useEffect(() => {
    if (!scope || orgName) {
      setRemoteOrgName(null);
      return;
    }

    let cancelled = false;
    const url =
      scope.role === 'COMPANY'
        ? `${API_BASE_URL}/api/v1/organizations/companies`
        : scope.role === 'PHARMACY'
        ? `${API_BASE_URL}/api/v1/organizations/pharmacies`
        : null;

    if (!url) return;

    fetch(url, { headers: { Authorization: `Bearer ${getAuthToken() ?? ''}` } })
      .then((res) => (res.ok ? res.json() : null))
      .then((data) => {
        if (cancelled || !data) return;
        const item = Array.isArray(data)
          ? data.find((row) => String(row.id) === String(scope.tenantId))
          : data;
        const resolved =
          item?.tradeName ??
          item?.trade_name ??
          item?.name ??
          item?.legalName ??
          item?.legal_name ??
          null;
        setRemoteOrgName(resolved);
      })
      .catch(() => {
        if (!cancelled) setRemoteOrgName(null);
      });

    return () => {
      cancelled = true;
    };
  }, [scope?.tenantId, scope?.role, orgName]);

  const handleSignOut = () => {
    setMobileOpen(false);
    setUserOpen(false);
    setBellOpen(false);
    void signOut();
  };

  if (!session || !scope) return null;
  const u = session.identityUser;
  const visible = MODULES.filter((m) => allowedModules.includes(m.id));
  const groups = (['Overview', 'Operations', 'Administration'] as const).map((g) => ({ g, items: visible.filter((m) => m.group === g) })).filter((x) => x.items.length);
  const count = notifs.data?.length ?? 0;

  return (
    <div className="fl-app">
      <aside className={`fl-sidebar ${mobileOpen ? 'open' : ''}`} aria-label="Main navigation">
        <div className="fl-brand">
          <div className="fl-brand-mark"><LogoMark /></div>
          <div>
            <div className="fl-brand-title">FarmaLink</div>
            <div className="fl-brand-sub">AGREEMENTS · PAYROLL</div>
          </div>
        </div>

        <nav className="fl-nav">
          {groups.map(({ g, items }) => (
            <React.Fragment key={g}>
              <div className="fl-nav-group">{g}</div>
              {items.map((m) => {
                const Icon = ICONS[m.id];
                return (
                  <NavLink key={m.id} to={m.path} className={({ isActive }) => `fl-nav-link ${isActive ? 'active' : ''}`}>
                    <Icon size={19} />
                    {m.label}
                  </NavLink>
                );
              })}
            </React.Fragment>
          ))}
        </nav>

        <div className="fl-sidebar-footer">
          <button type="button" className="fl-sidebar-signout" onClick={handleSignOut}>
            <LogOut size={19} />
            <span>Sign out</span>
          </button>
        </div>
      </aside>
      {mobileOpen && <div className="fl-scrim" onClick={() => setMobileOpen(false)} />}

      <div className="fl-main">
        <header className="fl-topbar">
          <div className="fl-topbar-left">
            <button type="button" className="fl-icon-btn fl-burger" aria-label="Open menu" onClick={() => setMobileOpen((v) => !v)}><Menu size={20} /></button>
            <div className="fl-org-chip">
              <strong>{orgName ?? remoteOrgName ?? u.tenantId}</strong>
              <span>{session.organizationContext?.scopeTitle ?? ROLE_LABEL[u.role]}</span>
            </div>
          </div>

          <div className="fl-topbar-right">
            <div className="fl-menu-wrap" ref={bellRef}>
              <button type="button" className="fl-icon-btn" aria-label="Notifications" onClick={() => { setBellOpen((v) => !v); setUserOpen(false); }}>
                <Bell size={19} />
                {count > 0 && <span className="fl-dot-badge">{count > 9 ? '9+' : count}</span>}
              </button>
              {bellOpen && (
                <div className="fl-popover" role="menu">
                  <div className="fl-popover-head"><h4>Notifications</h4><Badge tone="neutral" dot={false}>{count}</Badge></div>
                  <div className="fl-popover-body">
                    {count === 0 && <div className="fl-empty" style={{ padding: 28 }}><p>All caught up. No pending alerts.</p></div>}
                    {notifs.data?.map((n) => (
                      <button key={n.id} type="button" className="fl-notif" onClick={() => { setBellOpen(false); navigate(n.link); }}>
                        <span className={`fl-notif-ico ${n.severity}`}>{n.severity === 'info' ? <Info size={17} /> : <AlertTriangle size={17} />}</span>
                        <span><strong>{n.title}</strong><span>{n.detail}</span></span>
                      </button>
                    ))}
                  </div>
                </div>
              )}
            </div>

            <div className="fl-menu-wrap" ref={userRef}>
              <button type="button" className="fl-user-btn" aria-label="User menu" onClick={() => { setUserOpen((v) => !v); setBellOpen(false); }}>
                <span className="fl-avatar">{initials(u.fullName)}</span>
                <span className="fl-user-name">{u.fullName.split('·')[0].trim()}</span>
              </button>
              {userOpen && (
                <div className="fl-popover" style={{ width: 300 }} role="menu">
                  <div className="fl-menu-meta">
                    <strong>{u.fullName.split('·')[0].trim()}</strong>
                    <span>{u.username} · {u.authSource}</span>
                    <div style={{ marginTop: 8 }}><Badge tone="info">{ROLE_SHORT[u.role]}</Badge></div>
                  </div>
                  <button type="button" className="fl-menu-item danger" onClick={handleSignOut}><LogOut size={17} />Sign out</button>
                </div>
              )}
            </div>
          </div>
        </header>

        <main className="fl-content">
          <Outlet />
        </main>
      </div>
    </div>
  );
};