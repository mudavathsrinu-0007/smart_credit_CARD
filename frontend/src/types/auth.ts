export type AuthScope = 'PIN_SETUP' | 'CUSTOMER_AUTH' | 'ACCOUNT_AUTH';

export interface FirstTimeLoginRequest {
  cardNumber: string;
  temporaryPin: string;
  documentNumber: string;
}

export interface CustomerLoginRequest {
  cardNumber: string;
  pin: string;
}

export interface RegisterRequest {
  fullName: string;
  email: string;
  password: string;
}

export interface AccountLoginRequest {
  email: string;
  password: string;
}

export interface AuthResponse {
  accessToken: string;
  expiresIn: number;
  scope: AuthScope;
}

export interface ChangePinRequest {
  newPin: string;
  confirmPin: string;
}
