
import { test, expect } from '@playwright/test';

test.describe('FarmaLink - Login E2E', () => {

  test.beforeEach(async ({ page }) => {
    await page.goto('/');
  });

  test('displays the login page', async ({ page }) => {
    await expect(
      page.getByRole('heading', { name: 'Welcome back' })
    ).toBeVisible();

    await expect(
      page.getByLabel('Email or username')
    ).toBeVisible();

    await expect(
    page.locator('#password')
    ).toBeVisible();
  });

  test('validates required login fields', async ({ page }) => {
    await page.getByRole('button', {
      name: 'Sign in to your workspace'
    }).click();

    await expect(
      page.getByText('Enter your email or username.')
    ).toBeVisible();

    await expect(
      page.getByText('Password is required.')
    ).toBeVisible();
  });

  test('allows a user to sign in and access the dashboard', async ({ page }) => {

    await page.route(
      'http://localhost:8081/api/v1/identity/auth/login',
      async route => {
        await route.fulfill({
          status: 200,
          contentType: 'application/json',
          body: JSON.stringify({
            token: 'e2e-test-token',
            username: 'company.test',
            fullName: 'E2E Test User',
            role: 'COMPANY',
            tenantId: 'TENANT-E2E',
            authSource: 'LOCAL',
            expiresAt: '2027-01-01T00:00:00Z'
          })
        });
      }
    );

    await page.route(
      'http://localhost:8082/api/v1/organizations/auth/session',
      async route => {
        await route.fulfill({
          status: 200,
          contentType: 'application/json',
          body: JSON.stringify({
            role: 'COMPANY',
            tenantId: 'TENANT-E2E',
            scopeTitle: 'Company workspace',
            allowedModules: [
              'dashboard',
              'employees-quota',
              'consumption',
              'campaigns'
            ],
            syncedAt: new Date().toISOString()
          })
        });
      }
    );

    await page.getByLabel('Email or username').fill('company.test');
    await page.locator('#password').fill('TestPassword123!');
    await page.getByRole('button', {
      name: 'Sign in to your workspace'
    }).click();

    await expect(page).toHaveURL(/#\/dashboard/);

    await expect(
      page.getByText('company.test')
    ).toBeVisible();

    await expect(
    page.getByRole('heading', { name: 'Hello, E2E' })
    ).toBeVisible();
  });
});
