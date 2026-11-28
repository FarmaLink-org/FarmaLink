import React, { useMemo, useState } from 'react';
import { LayoutShell } from './components/LayoutShell';
import { farmaLinkApi } from './services/apiClient';
import { AgreementsPage } from './pages/AgreementsPage';
import { CampaignsPage } from './pages/CampaignsPage';
import { ConsumptionReconciliationPage } from './pages/ConsumptionReconciliationPage';
import { DashboardPage } from './pages/DashboardPage';
import { EmployeesQuotaPage } from './pages/EmployeesQuotaPage';
import { IdentityDirectoryPage } from './pages/IdentityDirectoryPage';
import { LoginPage } from './pages/LoginPage';
import { LoginResult, NavSection, UserRole } from './types/farmalink';

const ROLE_MODULES: Record<UserRole, NavSection[]> = {
  PHARMACY: ['dashboard', 'consumption', 'campaigns'],
  COMPANY: ['dashboard', 'employees-quota', 'consumption', 'campaigns'],
  ADMIN: ['dashboard', 'agreements', 'campaigns', 'identity-ad']
};

export const App: React.FC = () => {
  const [loginResult, setLoginResult] = useState<LoginResult | null>(null);
  const [activeSection, setActiveSection] = useState<NavSection>('dashboard');

  const allowedSections = useMemo<NavSection[]>(() => {
    if (!loginResult) return ['dashboard'];
    const fromOrg = loginResult.organizationContext?.allowedModules;
    if (fromOrg && fromOrg.length > 0) return fromOrg;
    return ROLE_MODULES[loginResult.identityUser.role];
  }, [loginResult]);

  const handleLoginSuccess = (result: LoginResult) => {
    setLoginResult(result);
    setActiveSection('dashboard');
  };

  const handleLogout = async () => {
    if (loginResult) {
      await farmaLinkApi.logout(loginResult.identityUser.token);
    }
    setLoginResult(null);
    setActiveSection('dashboard');
  };

  if (!loginResult) {
    return <LoginPage onLoginSuccess={handleLoginSuccess} />;
  }

  const role = loginResult.identityUser.role;
  const safeSection = allowedSections.includes(activeSection) ? activeSection : 'dashboard';

  const renderSection = () => {
    switch (safeSection) {
      case 'dashboard':
        return <DashboardPage role={role} loginResult={loginResult} />;
      case 'agreements':
        return <AgreementsPage />;
      case 'employees-quota':
        return <EmployeesQuotaPage />;
      case 'consumption':
        return <ConsumptionReconciliationPage role={role} />;
      case 'campaigns':
        return <CampaignsPage />;
      case 'identity-ad':
        return <IdentityDirectoryPage />;
      default:
        return <DashboardPage role={role} loginResult={loginResult} />;
    }
  };

  return (
    <LayoutShell
      session={loginResult.identityUser}
      allowedSections={allowedSections}
      activeSection={safeSection}
      onNavigate={setActiveSection}
      onLogout={handleLogout}
    >
      {renderSection()}
    </LayoutShell>
  );
};

export default App;