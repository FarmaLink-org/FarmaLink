import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { act, renderHook } from '@testing-library/react';
import { useApiQuery } from '../useApiQuery';

beforeEach(() => vi.useFakeTimers());
afterEach(() => vi.useRealTimers());

describe('useApiQuery', () => {
  it('loads data and exposes errors', async () => {
    const ok = renderHook(() => useApiQuery(async () => 'hi', []));
    await act(async () => { await vi.advanceTimersByTimeAsync(0); });
    expect(ok.result.current.data).toBe('hi');
    expect(ok.result.current.loading).toBe(false);

    const bad = renderHook(() => useApiQuery<string>(async () => { throw new Error('boom'); }, []));
    await act(async () => { await vi.advanceTimersByTimeAsync(0); });
    expect(bad.result.current.error).toBe('boom');
  });

  it('polls while shouldPoll is true and stops afterwards', async () => {
    const statuses = ['PENDING', 'PENDING', 'CONFIRMED'];
    const fn = vi.fn(async () => statuses[Math.min(fn.mock.calls.length - 1, 2)]);
    const { result } = renderHook(() => useApiQuery(fn, [], { refreshMs: 3000, shouldPoll: (s) => s === 'PENDING' }));
    await act(async () => { await vi.advanceTimersByTimeAsync(0); });
    expect(result.current.data).toBe('PENDING');
    await act(async () => { await vi.advanceTimersByTimeAsync(3000); });
    await act(async () => { await vi.advanceTimersByTimeAsync(3000); });
    expect(result.current.data).toBe('CONFIRMED');
    const calls = fn.mock.calls.length;
    await act(async () => { await vi.advanceTimersByTimeAsync(10000); });
    expect(fn.mock.calls.length).toBe(calls);
  });

  it('does not query when disabled', async () => {
    const fn = vi.fn(async () => 1);
    renderHook(() => useApiQuery(fn, [], { enabled: false }));
    await act(async () => { await vi.advanceTimersByTimeAsync(0); });
    expect(fn).not.toHaveBeenCalled();
  });
});
