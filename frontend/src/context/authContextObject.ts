import { createContext } from 'react';
import type { ApplicationResponse } from '../types/application';
import type { AuthResponse, AuthScope } from '../types/auth';

export interface AuthContextValue {
  isAuthenticated: boolean;
  scope: AuthScope | null;
  expiresAt: number | null;
  applicationResult: ApplicationResponse | null;
  pinChangedSuccess: boolean;
  setSetupSession: (auth: AuthResponse) => void;
  clearSetupSession: () => void;
  logout: () => Promise<void>;
  setApplicationResult: (result: ApplicationResponse | null) => void;
  markPinChangedSuccess: () => void;
  clearPinChangedSuccess: () => void;
}

export const AuthContext = createContext<AuthContextValue | undefined>(
  undefined,
);
