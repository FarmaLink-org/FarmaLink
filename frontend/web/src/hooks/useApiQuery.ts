import { useCallback, useEffect, useRef, useState } from 'react';

export interface ApiQueryState<T> {
  data: T | null;
  loading: boolean;
  error: string | null;
  refetch: () => void;
}

export interface ApiQueryOptions<T> {
  /** false pospone la consulta (por ejemplo, mientras el texto de búsqueda es muy corto). */
  enabled?: boolean;
  /** Si se indica, repite la consulta cada refreshMs mientras shouldPoll(data) sea true. */
  refreshMs?: number;
  shouldPoll?: (data: T) => boolean;
}

/**
 * Consulta a un servicio real. Muestra `loading` solo en la primera carga; en las recargas
 * (refetch o polling) conserva los datos anteriores. Si una recarga falla, deja de consultar.
 */
export function useApiQuery<T>(
  fn: () => Promise<T>,
  deps: unknown[] = [],
  options: ApiQueryOptions<T> = {}
): ApiQueryState<T> {
  const { enabled = true, refreshMs } = options;
  const [data, setData] = useState<T | null>(null);
  const [loading, setLoading] = useState<boolean>(enabled);
  const [error, setError] = useState<string | null>(null);
  const [tick, setTick] = useState(0);
  const fnRef = useRef(fn);
  fnRef.current = fn;
  const shouldPollRef = useRef(options.shouldPoll);
  shouldPollRef.current = options.shouldPoll;

  useEffect(() => {
    if (!enabled) {
      setLoading(false);
      return;
    }
    let cancelled = false;
    let timer: ReturnType<typeof setTimeout> | undefined;

    const load = async (initial: boolean) => {
      if (initial) setLoading(true);
      try {
        const result = await fnRef.current();
        if (cancelled) return;
        setData(result);
        setError(null);
        if (refreshMs && (shouldPollRef.current?.(result) ?? true)) {
          timer = setTimeout(() => void load(false), refreshMs);
        }
      } catch (e) {
        if (cancelled) return;
        setError(e instanceof Error ? e.message : 'Unexpected error');
      } finally {
        if (!cancelled) setLoading(false);
      }
    };
    void load(true);

    return () => {
      cancelled = true;
      if (timer) clearTimeout(timer);
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [tick, enabled, refreshMs, ...deps]);

  const refetch = useCallback(() => setTick((t) => t + 1), []);
  return { data, loading, error, refetch };
}

/** Devuelve `value` tras `delayMs` sin cambios (para búsquedas contra el servidor). */
export function useDebouncedValue<T>(value: T, delayMs = 350): T {
  const [debounced, setDebounced] = useState(value);
  useEffect(() => {
    const t = setTimeout(() => setDebounced(value), delayMs);
    return () => clearTimeout(t);
  }, [value, delayMs]);
  return debounced;
}
