import React, { useState } from 'react';
import { LayoutShell } from './components/LayoutShell';
import { AgreementsPage } from './pages/AgreementsPage';
import { CampaignsPage } from './pages/CampaignsPage';
import { ConsumptionReconciliationPage } from './pages/ConsumptionReconciliationPage';
import { DashboardPage } from './pages/DashboardPage';
import { EmployeesQuotaPage } from './pages/EmployeesQuotaPage';
import { IdentityDirectoryPage } from './pages/IdentityDirectoryPage';
import { NavSection, UserRole } from './types/farmalink';

export const App: React.FC = () => {
  const [selectedRole, setSelectedRole] = useState<UserRole>('COMPANY');
  const [activeSection, setActiveSection] = useState<NavSection>('dashboard');

  const renderSection = () => {
    switch (activeSection) {
      case 'dashboard':
        return <DashboardPage role={selectedRole} />;
      case 'agreements':
        return <AgreementsPage />;
      case 'employees-quota':
        return <EmployeesQuotaPage />;
      case 'consumption':
        return <ConsumptionReconciliationPage />;
      case 'campaigns':
        return <CampaignsPage />;
      case 'identity-ad':
        return <IdentityDirectoryPage />;
      default:
        return <DashboardPage role={selectedRole} />;
    }
  };

  return (
    <LayoutShell
      activeSection={activeSection}
      onNavigate={setActiveSection}
      selectedRole={selectedRole}
      onSelectRole={setSelectedRole}
    >
      {renderSection()}
    </LayoutShell>
  );
};

export default App;