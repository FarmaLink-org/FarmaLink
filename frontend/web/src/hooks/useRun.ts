import { useCallback, useState } from 'react';
import { useToast } from '../components/ui/Toast';

/** Ejecuta una acción (mock o real), muestra toast de éxito/error y devuelve si tuvo éxito. */
export function useRun() {
  const toast = useToast();
  const [busy, setBusy] = useState(false);
  const run = useCallback(
    async <T,>(action: () => Promise<T>, success?: { title: string; message?: string }): Promise<{ ok: true; value: T } | { ok: false }> => {
      setBusy(true);
      try {
        const value = await action();
        if (success) toast.success(success.title, success.message);
        return { ok: true, value };
      } catch (e) {
        toast.error('Unable to complete the action', e instanceof Error ? e.message : 'Unexpected error');
        return { ok: false };
      } finally {
        setBusy(false);
      }
    },
    [toast]
  );
  return { run, busy };
}
