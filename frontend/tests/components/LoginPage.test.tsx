import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { AuthProvider } from '../../src/context/AuthContext';
import { LoginPage } from '../../src/pages/LoginPage';
import { authService } from '../../src/services/authService';

jest.mock('../../src/services/authService', () => ({
  authService: {
    register: jest.fn(),
    accountLogin: jest.fn(),
    login: jest.fn(),
    firstTimeLogin: jest.fn(),
    logout: jest.fn(),
  },
}));

describe('LoginPage', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('logs in via email & password and redirects to /dashboard', async () => {
    const user = userEvent.setup();
    (authService.accountLogin as jest.Mock).mockResolvedValue({
      accessToken: 'mock-account-jwt',
      expiresIn: 900,
      scope: 'ACCOUNT_AUTH',
    });

    render(
      <MemoryRouter initialEntries={['/login']}>
        <AuthProvider>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
            <Route path="/dashboard" element={<div>Dashboard Reached</div>} />
          </Routes>
        </AuthProvider>
      </MemoryRouter>,
    );

    await user.type(screen.getByLabelText(/email address/i), 'elena@example.test');
    await user.type(screen.getByLabelText(/^password/i), 'Password123!');
    await user.click(screen.getByRole('button', { name: /^sign in$/i }));

    await waitFor(() => {
      expect(authService.accountLogin).toHaveBeenCalledWith({
        email: 'elena@example.test',
        password: 'Password123!',
      });
    });
    expect(await screen.findByText(/dashboard reached/i)).toBeInTheDocument();
  });

  it('logs in via Card & PIN tab and redirects to /dashboard', async () => {
    const user = userEvent.setup();
    (authService.login as jest.Mock).mockResolvedValue({
      accessToken: 'mock-customer-jwt',
      expiresIn: 900,
      scope: 'CUSTOMER_AUTH',
    });

    render(
      <MemoryRouter initialEntries={['/login']}>
        <AuthProvider>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
            <Route path="/dashboard" element={<div>Dashboard Reached</div>} />
          </Routes>
        </AuthProvider>
      </MemoryRouter>,
    );

    await user.click(screen.getByRole('button', { name: /card & pin/i }));
    await user.type(screen.getByLabelText(/card number/i), '4999000000001234');
    await user.type(screen.getByLabelText(/4-digit pin/i), '4321');
    await user.click(screen.getByRole('button', { name: /sign in with card/i }));

    await waitFor(() => {
      expect(authService.login).toHaveBeenCalledWith({
        cardNumber: '4999000000001234',
        pin: '4321',
      });
    });
    expect(await screen.findByText(/dashboard reached/i)).toBeInTheDocument();
  });
});
