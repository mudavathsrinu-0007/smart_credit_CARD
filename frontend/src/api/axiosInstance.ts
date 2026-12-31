import axios, { AxiosError } from 'axios';
import { API_BASE_URL } from '../config/apiConfig';
import type { ErrorResponse } from '../types/api';

// In-memory token getter registered by AuthContext so tokens are never stored in browser storage.
let inMemoryTokenGetter: () => string | null = () => null;
let unauthorizedHandler: (() => void) | null = null;

export function registerAuthHandlers(
  tokenGetter: () => string | null,
  onUnauthorized: () => void,
) {
  inMemoryTokenGetter = tokenGetter;
  unauthorizedHandler = onUnauthorized;
}

export const axiosInstance = axios.create({
  baseURL: API_BASE_URL,
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json',
  },
});

axiosInstance.interceptors.request.use((config) => {
  const url = config.url ?? '';
  const token = inMemoryTokenGetter();
  const isAuthEndpoint =
    url.includes('/cards/change-pin') ||
    url.includes('/auth/logout') ||
    url.includes('/customers/me') ||
    url.includes('/cards/me') ||
    url.includes('/applications');
  if (isAuthEndpoint && token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

axiosInstance.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ErrorResponse>) => {
    const status = error.response?.status;
    const url = error.config?.url ?? '';
    const isProtected =
      url.includes('/cards/change-pin') ||
      url.includes('/customers/me') ||
      url.includes('/cards/me') ||
      url.includes('/applications/me');
    if ((status === 401 || status === 403) && isProtected) {
      unauthorizedHandler?.();
    }
    return Promise.reject(error);
  },
);

export function extractApiError(err: unknown): ErrorResponse {
  if (axios.isAxiosError<ErrorResponse>(err)) {
    const responseData = err.response?.data;
    if (
      responseData &&
      typeof responseData === 'object' &&
      typeof responseData.message === 'string'
    ) {
      return {
        ...responseData,
        status: responseData.status ?? err.response?.status ?? 0,
        code:
          typeof responseData.code === 'string'
            ? responseData.code
            : 'UNKNOWN_ERROR',
      };
    }
    return {
      status: err.response?.status ?? 0,
      code: err.response ? 'UNKNOWN_ERROR' : 'NETWORK_ERROR',
      message: err.response
        ? 'The SmartCredit server returned an invalid error response.'
        : 'Unable to reach the SmartCredit server. Please try again.',
    };
  }
  return {
    status: 500,
    code: 'UNEXPECTED_ERROR',
    message: 'An unexpected error occurred. Please try again.',
  };
}
