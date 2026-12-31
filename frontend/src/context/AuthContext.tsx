import React, {
  useCallback,
  useEffect,
  useMemo,
  useRef,
  useState,
} from 'react';
import { registerAuthHandlers } from '../api/axiosInstance';
import { authService } from '../services/authService';
import type { ApplicationResponse } from '../types/application';
import type { AuthResponse, AuthScope } from '../types/auth';
import { AuthContext, type AuthContextValue } from './authContextObject';

interface AuthSession {
  accessToken: string;
  expiresAt: number;
  scope: AuthScope;
}

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({
  children,
}) => {
  const [session, setSession] = useState<AuthSession | null>(null);
  const [applicationResult, setApplicationResult] =
    useState<ApplicationResponse | null>(null);
  const [pinChangedSuccess, setPinChangedSuccess] = useState(false);

  const sessionRef = useRef<AuthSession | null>(null);

  useEffect(() => {
    sessionRef.current = session;
    if (!session) {
      return;
    }
    const remainingMs = session.expiresAt - Date.now();
    if (remainingMs <= 0) {
      setSession(null);
      return;
    }
    // Automatically clear expired in-memory session when token lifetime elapses.
    const timer = window.setTimeout(() => {
      setSession(null);
    }, remainingMs);
    return () => window.clearTimeout(timer);
  }, [session]);

  const clearSetupSession = useCallback(() => {
    setSession(null);
  }, []);

  const setSetupSession = useCallback((auth: AuthResponse) => {
    setSession({
      accessToken: auth.accessToken,
      expiresAt: Date.now() + auth.expiresIn * 1000,
      scope: auth.scope,
    });
  }, []);

  const logout = useCallback(async () => {
    try {
      if (sessionRef.current) {
        await authService.logout();
      }
    } finally {
      setSession(null);
    }
  }, []);

  const markPinChangedSuccess = useCallback(() => {
    setPinChangedSuccess(true);
    setSession(null);
    setApplicationResult(null);
  }, []);

  const clearPinChangedSuccess = useCallback(() => {
    setPinChangedSuccess(false);
  }, []);

  // Register in-memory token getter and 401/403 handler with Axios.
  useEffect(() => {
    registerAuthHandlers(
      () => {
        const current = sessionRef.current;
        if (!current || current.expiresAt <= Date.now()) {
          return null;
        }
        return current.accessToken;
      },
      () => {
        setSession(null);
      },
    );
  }, []);

  const isAuthenticated = session !== null;

  const value = useMemo<AuthContextValue>(
    () => ({
      isAuthenticated,
      scope: session?.scope ?? null,
      expiresAt: session?.expiresAt ?? null,
      applicationResult,
      pinChangedSuccess,
      setSetupSession,
      clearSetupSession,
      logout,
      setApplicationResult,
      markPinChangedSuccess,
      clearPinChangedSuccess,
    }),
    [
      isAuthenticated,
      session,
      applicationResult,
      pinChangedSuccess,
      setSetupSession,
      clearSetupSession,
      logout,
      markPinChangedSuccess,
      clearPinChangedSuccess,
    ],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};
