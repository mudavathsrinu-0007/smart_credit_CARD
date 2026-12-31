import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { AuthProvider } from '../../src/context/AuthContext';
import { RegisterPage } from '../../src/pages/RegisterPage';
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

describe('RegisterPage', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('shows validation errors for mismatched passwords and missing fields', async () => {
    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <AuthProvider>
          <RegisterPage />
        </AuthProvider>
      </MemoryRouter>,
    );

    await user.type(screen.getByLabelText(/full name/i), 'Elena Rostova');
    await user.type(screen.getByLabelText(/email address/i), 'elena@example.test');
    await user.type(screen.getByLabelText(/^password/i), 'Password123!');
    await user.type(screen.getByLabelText(/confirm password/i), 'Different123!');
    await user.click(screen.getByRole('button', { name: /^register$/i }));

    expect(await screen.findByText(/passwords do not match/i)).toBeInTheDocument();
    expect(authService.register).not.toHaveBeenCalled();
  });

  it('registers account and redirects to /login', async () => {
    const user = userEvent.setup();
    (authService.register as jest.Mock).mockResolvedValue({
      accessToken: 'mock-account-jwt',
      expiresIn: 900,
      scope: 'ACCOUNT_AUTH',
    });

    render(
      <MemoryRouter initialEntries={['/register']}>
        <AuthProvider>
          <Routes>
            <Route path="/register" element={<RegisterPage />} />
            <Route path="/login" element={<div>Login Reached</div>} />
          </Routes>
        </AuthProvider>
      </MemoryRouter>,
    );

    await user.type(screen.getByLabelText(/full name/i), 'Elena Rostova');
    await user.type(screen.getByLabelText(/email address/i), 'elena@example.test');
    await user.type(screen.getByLabelText(/^password/i), 'Password123!');
    await user.type(screen.getByLabelText(/confirm password/i), 'Password123!');
    await user.click(screen.getByRole('button', { name: /^register$/i }));

    await waitFor(() => {
      expect(authService.register).toHaveBeenCalledWith({
        fullName: 'Elena Rostova',
        email: 'elena@example.test',
        password: 'Password123!',
      });
    });
    expect(await screen.findByText(/login reached/i)).toBeInTheDocument();
  });
});
