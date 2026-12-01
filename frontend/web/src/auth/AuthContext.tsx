import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { farmaLinkApi } from '../services/apiClient';
import { resolveAllowedModules } from '../config/modules';
import type { LoginResult, NavSection, Scope } from '../types/farmalink';

const STORAGE_KEY = 'farmalink.session.token';

function readToken(): string | null {
  try {
    return sessionStorage.getItem(STORAGE_KEY);
  } catch {
    return null;
  }
}
function writeToken(token: string | null) {
  try {
    if (token) sessionStorage.setItem(STORAGE_KEY, token);
    else sessionStorage.removeItem(STORAGE_KEY);
  } catch {
    // almacenamiento no disponible: la sesión vive solo en memoria
  }
}

interface AuthState {
  session: LoginResult | null;
  /** true mientras se revalida un token guardado contra Identity */
  restoring: boolean;
  scope: Scope | null;
  allowedModules: NavSection[];
  signIn: (result: LoginResult) => void;
  signOut: () => Promise<void>;
}

const AuthContext = createContext<AuthState | null>(null);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [session, setSession] = useState<LoginResult | null>(null);
  const [restoring, setRestoring] = useState<boolean>(() => readToken() !== null);

  // Restaurar sesión tras recargar: SIEMPRE se valida contra Identity (no se confía en el almacenamiento).
  useEffect(() => {
    const token = readToken();
    if (!token) return;
    let cancelled = false;
    farmaLinkApi
      .restoreSession(token)
      .then((res) => !cancelled && setSession(res))
      .catch(() => writeToken(null))
      .finally(() => !cancelled && setRestoring(false));
    return () => {
      cancelled = true;
    };
  }, []);

  const signIn = useCallback((result: LoginResult) => {
    writeToken(result.identityUser.token);
    setSession(result);
  }, []);

  const signOut = useCallback(async () => {
    const token = session?.identityUser.token;
    writeToken(null);
    setSession(null);
    if (token) await farmaLinkApi.logout(token);
  }, [session]);

  const value = useMemo<AuthState>(() => {
    const u = session?.identityUser;
    return {
      session,
      restoring,
      scope: u ? { role: u.role, tenantId: u.tenantId, username: u.username, fullName: u.fullName } : null,
      allowedModules: u ? resolveAllowedModules(u.role, session?.organizationContext?.allowedModules) : [],
      signIn,
      signOut
    };
  }, [session, restoring, signIn, signOut]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}

/** Para pantallas protegidas: devuelve scope y sesión garantizados. */
export function useScope(): { scope: Scope; session: LoginResult } {
  const { scope, session } = useAuth();
  if (!scope || !session) throw new Error('Protected page accessed without an active session');
  return { scope, session };
}
