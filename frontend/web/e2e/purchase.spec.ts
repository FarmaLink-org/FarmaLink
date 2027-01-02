import { test, expect, type Page } from '@playwright/test';

const COMPANY = '55555555-5555-5555-5555-555555555501';
const PHARMACY = '44444444-4444-4444-4444-444444444401';
const json = (body: unknown, status = 200) => ({ status, contentType: 'application/json', body: JSON.stringify(body) });

async function mockBackend(page: Page) {
  let createdAt = 0; // el dev server (StrictMode) consulta dos veces: confirmamos por tiempo, no por número de consultas
  let registered: Record<string, unknown> | null = null;
  const employee = { id: 'EMP-ANA1', companyId: COMPANY, name: 'Ana Torres', department: 'Finance', position: null, quota: 150, status: 'ACTIVE', offboardedAt: null };
  const purchase = (status: string) => ({ ...(registered ?? {}), id: 'PUR-E2E', companyId: COMPANY, pharmacyId: PHARMACY, branchId: 'BR-001', employeeId: 'EMP-ANA1', total: 12, occurredAt: new Date().toISOString(), period: '2026-12', status, registeredBy: null, voidReason: null, items: [] });

  await page.route('**/api/v1/identity/auth/login', (r) => r.fulfill(json({ token: 'e2e-jwt', username: 'pharmacy.test', fullName: 'E2E Pharmacy', role: 'PHARMACY', tenantId: PHARMACY, authSource: 'LOCAL', expiresAt: '2027-01-01T00:00:00Z' })));
  await page.route('**/api/v1/organizations/auth/session', (r) => r.fulfill(json({ role: 'PHARMACY', tenantId: PHARMACY, scopeTitle: 'Pharmacy workspace', allowedModules: ['dashboard', 'consumption'], syncedAt: new Date().toISOString() })));
  await page.route('**/api/v1/workforce/employees**', (r) => {
    expect(r.request().headers().authorization).toBe('Bearer e2e-jwt');
    return r.fulfill(json({ content: [employee], page: 0, size: 6, totalElements: 1, totalPages: 1 }));
  });
  await page.route('**/api/v1/workforce/employees/*/quota', (r) => r.fulfill(json({ employeeId: 'EMP-ANA1', companyId: COMPANY, status: 'ACTIVE', assignedQuota: 150, availableQuota: 150, offboardedAt: null, evaluatedOn: '2026-12-13', ruleApplied: 'ACTIVE_FULL' })));
  await page.route('**/api/v1/consumption/purchases', (r) => {
    if (r.request().method() === 'POST') { registered = r.request().postDataJSON(); createdAt = Date.now(); return r.fulfill(json(purchase('PENDING'), 201)); }
    return r.fulfill(json({ content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 }));
  });
  await page.route('**/api/v1/consumption/purchases/PUR-E2E', (r) => r.fulfill(json(purchase(Date.now() - createdAt > 4000 ? 'CONFIRMED' : 'PENDING'))));
  return { registeredBody: () => registered };
}

test('pharmacy registers a purchase and sees it go from pending to confirmed', async ({ page }) => {
  const backend = await mockBackend(page);
  await page.goto('/');
  await page.getByLabel('Email or username').fill('pharmacy.test');
  await page.locator('#password').fill('TestPassword123!');
  await page.getByRole('button', { name: 'Sign in to your workspace' }).click();
  await expect(page).toHaveURL(/#\/dashboard/);

  await page.goto('/#/consumption');
  await page.getByPlaceholder('Search by employee name or ID…').fill('ana');
  await page.getByRole('button', { name: /Ana Torres/ }).click();
  await page.getByLabel('Branch (Mock data)').selectOption({ index: 1 });
  await page.getByLabel('Product').first().selectOption({ index: 1 });
  await page.getByRole('button', { name: 'Validate and record purchase' }).click();

  await expect(page.getByText('Validating…')).toBeVisible();
  await expect(page.getByText('Purchase confirmed')).toBeVisible({ timeout: 15_000 });
  expect(backend.registeredBody()).toMatchObject({ companyId: COMPANY, pharmacyId: PHARMACY, employeeId: 'EMP-ANA1' });
});

test('an expired session (401) sends the user back to login with a notice', async ({ page }) => {
  await mockBackend(page);
  await page.route('**/api/v1/consumption/purchases?**', (r) => r.fulfill(json({ message: 'Jwt expired' }, 401)));
  await page.goto('/');
  await page.getByLabel('Email or username').fill('pharmacy.test');
  await page.locator('#password').fill('TestPassword123!');
  await page.getByRole('button', { name: 'Sign in to your workspace' }).click();
  await expect(page).toHaveURL(/#\/dashboard/);
  await page.goto('/#/consumption');
  await page.getByRole('tab', { name: 'History' }).click();
  await expect(page.getByText('Your session has expired. Please sign in again.')).toBeVisible();
});
