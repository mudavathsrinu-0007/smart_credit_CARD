import { axiosInstance } from '../api/axiosInstance';
import type {
  AccountLoginRequest,
  AuthResponse,
  CustomerLoginRequest,
  FirstTimeLoginRequest,
  RegisterRequest,
} from '../types/auth';

export const authService = {
  async firstTimeLogin(payload: FirstTimeLoginRequest): Promise<AuthResponse> {
    const response = await axiosInstance.post<AuthResponse>(
      '/auth/first-time-login',
      payload,
    );
    return response.data;
  },

  async login(payload: CustomerLoginRequest): Promise<AuthResponse> {
    const response = await axiosInstance.post<AuthResponse>(
      '/auth/login',
      payload,
    );
    return response.data;
  },

  async register(payload: RegisterRequest): Promise<AuthResponse> {
    const response = await axiosInstance.post<AuthResponse>(
      '/auth/register',
      payload,
    );
    return response.data;
  },

  async accountLogin(payload: AccountLoginRequest): Promise<AuthResponse> {
    const response = await axiosInstance.post<AuthResponse>(
      '/auth/account-login',
      payload,
    );
    return response.data;
  },

  async logout(): Promise<void> {
    await axiosInstance.post('/auth/logout');
  },
};
