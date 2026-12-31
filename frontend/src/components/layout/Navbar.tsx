import React from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';

export const Navbar: React.FC = () => {
  const { isAuthenticated, scope, logout } = useAuth();
  const navigate = useNavigate();

  const isPortalUser =
    isAuthenticated && (scope === 'CUSTOMER_AUTH' || scope === 'ACCOUNT_AUTH');

  const handleLogout = async () => {
    navigate(isPortalUser ? '/' : '/first-time-login', { replace: true });
    await logout();
  };

  const linkClass = ({ isActive }: { isActive: boolean }) =>
    `text-sm font-medium transition-colors ${
      isActive ? 'text-blue-600' : 'text-slate-600 hover:text-slate-900'
    }`;

  return (
    <header className="border-b border-blue-100 bg-white/95 backdrop-blur-xs">
      <div className="mx-auto flex max-w-5xl items-center justify-between px-4 py-4 sm:px-6">
        <Link to="/" className="flex items-center gap-2.5">
          <div className="flex h-8 w-8 items-center justify-center rounded-xl bg-gradient-to-br from-blue-600 to-indigo-600 text-xs font-bold text-white shadow-xs">
            SC
          </div>
          <span className="text-lg font-bold tracking-tight text-slate-900">
            SmartCredit
          </span>
        </Link>

        <nav
          className="flex flex-wrap items-center gap-4"
          aria-label="Primary navigation"
        >
          <NavLink to="/" className={linkClass}>
            Home
          </NavLink>
          <NavLink to="/apply" className={linkClass}>
            Apply Now
          </NavLink>
          <NavLink to="/first-time-login" className={linkClass}>
            First-Time Login
          </NavLink>

          {isPortalUser ? (
            <>
              <NavLink to="/dashboard" className={linkClass}>
                Dashboard
              </NavLink>
              <NavLink to="/profile" className={linkClass}>
                My Profile
              </NavLink>
              <button
                type="button"
                onClick={handleLogout}
                className="rounded-xl border border-slate-200 px-3.5 py-1.5 text-xs font-semibold text-slate-700 transition hover:bg-slate-100"
              >
                Logout
              </button>
            </>
          ) : (
            <>
              <NavLink
                to="/login"
                className="rounded-xl border border-blue-200 bg-white px-4 py-1.5 text-xs font-semibold text-blue-700 transition hover:bg-blue-50"
              >
                Login
              </NavLink>
              <NavLink
                to="/register"
                className="rounded-xl bg-blue-600 px-4 py-1.5 text-xs font-semibold text-white shadow-2xs transition hover:bg-blue-700"
              >
                Register
              </NavLink>
            </>
          )}

          {isAuthenticated && scope === 'PIN_SETUP' && (
            <button
              type="button"
              onClick={handleLogout}
              className="rounded-xl border border-slate-200 px-3.5 py-1.5 text-xs font-semibold text-slate-700 transition hover:bg-slate-100"
            >
              End Setup Session
            </button>
          )}
        </nav>
      </div>
    </header>
  );
};
