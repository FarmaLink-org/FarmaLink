import React from 'react';
import { HashRouter, Link, Navigate, Route, Routes } from 'react-router-dom';
import { ShieldAlert, Compass } from 'lucide-react';
import { AuthProvider, useAuth } from './auth/AuthContext';
import { ToastProvider } from './components/ui/Toast';
import { AppShell } from './components/layout/AppShell';
import { EmptyState, Button } from './components/ui/Primitives';
import { MODULES } from './config/modules';
import type { NavSection } from './types/farmalink';
import { LoginPage } from './pages/LoginPage';
import { DashboardPage } from './pages/DashboardPage';
import { AgreementsPage } from './pages/AgreementsPage';
import { EmployeesQuotaPage } from './pages/EmployeesQuotaPage';
import { ConsumptionReconciliationPage } from './pages/ConsumptionReconciliationPage';
import { CampaignsPage } from './pages/CampaignsPage';
import { CatalogPage } from './pages/CatalogPage';
import { ReportsPage } from './pages/ReportsPage';
import { LogoMark } from './components/layout/Logo';

/** Protección de rutas: solo se renderiza el módulo si el rol (Organization + extras mock) lo permite. */
const Guard: React.FC<{ module: NavSection; children: React.ReactNode }> = ({ module, children }) => {
  const { allowedModules } = useAuth();
  if (!allowedModules.includes(module)) {
    return (
      <EmptyState
        icon={<ShieldAlert size={28} />}
        title="Access restricted"
        message="Your account does not have permission to access this page. Contact your administrator if you need access."
        action={<Link to="/dashboard"><Button variant="secondary">Back to Dashboard</Button></Link>}
      />
    );
  }
  return <>{children}</>;
};

const NotFound: React.FC = () => (
  <EmptyState icon={<Compass size={28} />} title="Page not found" message="The page you are looking for does not exist or has been moved." action={<Link to="/dashboard"><Button variant="secondary">Go to Dashboard</Button></Link>} />
);

const PAGES: Record<NavSection, React.ReactNode> = {
  dashboard: <DashboardPage />,
  consumption: <ConsumptionReconciliationPage />,
  'employees-quota': <EmployeesQuotaPage />,
  catalog: <CatalogPage />,
  campaigns: <CampaignsPage />,
  agreements: <AgreementsPage />,
  'identity-ad': (
    <EmptyState
      icon={<ShieldAlert size={28} />}
      title="Access Management"
      message="Identity and Active Directory management is not available yet."
    />
  ),
  reports: <ReportsPage />
};

const AppRoutes: React.FC = () => {
  const { session, restoring } = useAuth();

  if (restoring) {
    return (
      <div className="fl-splash" role="status">
        <div>
          <div className="fl-brand-mark" style={{ width: 52, height: 52 }}><LogoMark size={28} /></div>
          <span className="fl-spinner dark" style={{ width: 24, height: 24 }} />
          <span>Verifying your session…</span>
        </div>
      </div>
    );
  }
  if (!session) return <LoginPage />;

  return (
    <Routes>
      <Route element={<AppShell />}>
        <Route index element={<Navigate to="/dashboard" replace />} />
        {MODULES.map((m) => (
          <Route key={m.id} path={m.path} element={<Guard module={m.id}>{PAGES[m.id]}</Guard>} />
        ))}
        <Route path="*" element={<NotFound />} />
      </Route>
    </Routes>
  );
};

export const App: React.FC = () => (
  <AuthProvider>
    <ToastProvider>
      <HashRouter>
        <AppRoutes />
      </HashRouter>
    </ToastProvider>
  </AuthProvider>
);

export default App;
