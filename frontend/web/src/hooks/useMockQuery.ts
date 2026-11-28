import { useCallback, useEffect, useRef, useState, useSyncExternalStore } from 'react';
import { getVersion, subscribe } from '../mocks/store';

export interface QueryState<T> {
  data: T | null;
  loading: boolean;
  error: string | null;
  refetch: () => void;
}

/**
 * Ejecuta una consulta (normalmente a mockApi) y la repite automáticamente cuando cambia
 * el almacén simulado, de modo que todas las pantallas se mantienen coherentes entre sí.
 * Solo muestra `loading` en la primera carga; las recargas posteriores conservan los datos.
 */
export function useMockQuery<T>(fn: () => Promise<T> | T, deps: unknown[] = []): QueryState<T> {
  const version = useSyncExternalStore(subscribe, getVersion);
  const [data, setData] = useState<T | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [tick, setTick] = useState(0);
  const fnRef = useRef(fn);
  fnRef.current = fn;
  const firstDone = useRef(false);

  useEffect(() => {
    let cancelled = false;
    if (!firstDone.current) setLoading(true);
    Promise.resolve()
      .then(() => fnRef.current())
      .then((res) => {
        if (cancelled) return;
        setData(res);
        setError(null);
        firstDone.current = true;
      })
      .catch((e: unknown) => {
        if (cancelled) return;
        setError(e instanceof Error ? e.message : 'Error inesperado');
      })
      .finally(() => !cancelled && setLoading(false));
    return () => {
      cancelled = true;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [version, tick, ...deps]);

  const refetch = useCallback(() => setTick((t) => t + 1), []);
  return { data, loading, error, refetch };
}
