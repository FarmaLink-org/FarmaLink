import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { buildUrl, HttpError, httpRequest, setAuthToken, setUnauthorizedHandler } from '../httpClient';
import { workforceApi } from '../workforceApi';
import { consumptionApi } from '../consumptionApi';

const json = (status: number, body: unknown = {}) =>
  new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });

let fetchMock: ReturnType<typeof vi.fn>;
beforeEach(() => {
  fetchMock = vi.fn();
  vi.stubGlobal('fetch', fetchMock);
  setAuthToken(null);
  setUnauthorizedHandler(null);
});
afterEach(() => vi.unstubAllGlobals());

describe('httpClient', () => {
  it('builds URLs skipping empty params', () => {
    const url = buildUrl('/api/v1/x', { a: 'b', empty: '', none: undefined, n: 0 });
    expect(url).toMatch(/\/api\/v1\/x\?a=b&n=0$/);
  });

  it('sends the Bearer token when there is one', async () => {
    fetchMock.mockResolvedValue(json(200, { ok: true }));
    setAuthToken('jwt-123');
    await httpRequest('/api/v1/ping');
    expect(fetchMock.mock.calls[0][1].headers.Authorization).toBe('Bearer jwt-123');
  });

  it('does not send the token to public routes', async () => {
    fetchMock.mockResolvedValue(json(200));
    setAuthToken('jwt-123');
    await httpRequest('/api/v1/identity/auth/login', { method: 'POST', body: {}, auth: false });
    expect(fetchMock.mock.calls[0][1].headers.Authorization).toBeUndefined();
  });

  it('calls the unauthorized handler on 401 and throws a friendly message', async () => {
    const handler = vi.fn();
    setUnauthorizedHandler(handler);
    fetchMock.mockResolvedValue(json(401, { message: 'Jwt expired' }));
    await expect(httpRequest('/api/v1/ping')).rejects.toMatchObject({ status: 401, message: 'Your session has expired. Please sign in again.' });
    expect(handler).toHaveBeenCalledOnce();
  });

  it('turns network failures into HttpError status 0', async () => {
    fetchMock.mockRejectedValue(new TypeError('Failed to fetch'));
    const err = (await httpRequest('/api/v1/ping').catch((e) => e)) as HttpError;
    expect(err).toBeInstanceOf(HttpError);
    expect(err.status).toBe(0);
  });

  it('shows a generic message when the server error is too long', async () => {
    fetchMock.mockResolvedValue(json(500, { message: 'x'.repeat(400) }));
    await expect(httpRequest('/api/v1/ping')).rejects.toThrow('Request failed (500)');
  });
});

describe('workforceApi / consumptionApi', () => {
  it('lists employees with filters and paging', async () => {
    fetchMock.mockResolvedValue(json(200, { content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 }));
    await workforceApi.listEmployees({ q: 'ana', status: 'ACTIVE', page: 2 });
    const url = String(fetchMock.mock.calls[0][0]);
    expect(url).toContain('/api/v1/workforce/employees?');
    expect(url).toContain('q=ana');
    expect(url).toContain('status=ACTIVE');
    expect(url).toContain('page=2');
    expect(url).toContain('size=20');
  });

  it('registers a purchase with a generated id <= 20 chars', async () => {
    fetchMock.mockResolvedValue(json(201, { id: 'x', status: 'PENDING' }));
    await consumptionApi.registerPurchase({ companyId: 'c', pharmacyId: 'p', branchId: 'b', employeeId: 'e', items: [] });
    const [url, init] = fetchMock.mock.calls[0];
    expect(String(url)).toContain('/api/v1/consumption/purchases');
    expect(init.method).toBe('POST');
    const body = JSON.parse(init.body);
    expect(body.id).toMatch(/^PUR-/);
    expect(body.id.length).toBeLessThanOrEqual(20);
  });

  it('filters purchases by employee, status and dates', async () => {
    fetchMock.mockResolvedValue(json(200, { content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 }));
    await consumptionApi.listPurchases({ employeeId: ' EMP-1 ', status: 'PENDING', from: '2026-12-01', to: '2026-12-31' });
    const url = String(fetchMock.mock.calls[0][0]);
    expect(url).toContain('employeeId=EMP-1');
    expect(url).toContain('status=PENDING');
    expect(url).toContain('from=2026-12-01');
    expect(url).toContain('to=2026-12-31');
  });
});
