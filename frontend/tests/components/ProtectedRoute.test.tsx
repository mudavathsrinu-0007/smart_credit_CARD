import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { AuthProvider } from '../../src/context/AuthContext';
import { ProtectedRoute } from '../../src/routes/ProtectedRoute';

describe('ProtectedRoute', () => {
  it('redirects unauthenticated users to first-time login', () => {
    render(
      <MemoryRouter initialEntries={['/change-pin']}>
        <AuthProvider>
          <Routes>
            <Route path="/first-time-login" element={<div>Login Page</div>} />
            <Route
              path="/change-pin"
              element={
                <ProtectedRoute>
                  <div>Protected PIN Page</div>
                </ProtectedRoute>
              }
            />
          </Routes>
        </AuthProvider>
      </MemoryRouter>,
    );

    expect(screen.getByText(/login page/i)).toBeInTheDocument();
    expect(screen.queryByText(/protected pin page/i)).not.toBeInTheDocument();
  });

  it('redirects unauthenticated customer profile access to /login', () => {
    render(
      <MemoryRouter initialEntries={['/profile']}>
        <AuthProvider>
          <Routes>
            <Route path="/login" element={<div>Customer Login Page</div>} />
            <Route
              path="/profile"
              element={
                <ProtectedRoute requiredScope="CUSTOMER_AUTH">
                  <div>Customer Profile Page</div>
                </ProtectedRoute>
              }
            />
          </Routes>
        </AuthProvider>
      </MemoryRouter>,
    );

    expect(screen.getByText(/customer login page/i)).toBeInTheDocument();
    expect(
      screen.queryByText(/customer profile page/i),
    ).not.toBeInTheDocument();
  });
});
