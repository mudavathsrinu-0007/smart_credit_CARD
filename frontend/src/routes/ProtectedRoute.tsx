import React from 'react';
import { Navigate } from 'react-router-dom';
import { useAuth } from '../hooks/useAuth';
import type { AuthScope } from '../types/auth';

interface ProtectedRouteProps {
  children: React.ReactNode;
  requiredScope?: AuthScope;
  allowedScopes?: AuthScope[];
}

export const ProtectedRoute: React.FC<ProtectedRouteProps> = ({
  children,
  requiredScope = 'PIN_SETUP',
  allowedScopes,
}) => {
  const { isAuthenticated, scope } = useAuth();
  const validScopes = allowedScopes ?? [requiredScope];

  if (!isAuthenticated || !scope || !validScopes.includes(scope)) {
    const redirectTo = validScopes.includes('PIN_SETUP') && validScopes.length === 1
      ? '/first-time-login'
      : '/login';
    return <Navigate to={redirectTo} replace />;
  }

  return <>{children}</>;
};
