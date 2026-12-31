import React, { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { extractApiError } from '../api/axiosInstance';
import { Button } from '../components/common/Button';
import { Input } from '../components/common/Input';
import { useAuth } from '../hooks/useAuth';
import {
  accountLoginSchema,
  customerLoginSchema,
  type AccountLoginFormValues,
  type CustomerLoginFormValues,
} from '../schemas/customerLoginSchema';
import { authService } from '../services/authService';

export const LoginPage: React.FC = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const { setSetupSession } = useAuth();
  const [mode, setMode] = useState<'account' | 'card'>('account');
  const [serverError, setServerError] = useState<string | null>(null);
  const justRegistered = Boolean(
    (location.state as { registered?: boolean } | null)?.registered,
  );

  const accountForm = useForm<AccountLoginFormValues>({
    resolver: zodResolver(accountLoginSchema),
    defaultValues: { email: '', password: '' },
  });

  const cardForm = useForm<CustomerLoginFormValues>({
    resolver: zodResolver(customerLoginSchema),
    defaultValues: { cardNumber: '', pin: '' },
  });

  const onAccountSubmit = async (values: AccountLoginFormValues) => {
    setServerError(null);
    try {
      const auth = await authService.accountLogin(values);
      setSetupSession(auth);
      navigate('/dashboard', { replace: true });
    } catch (err) {
      setServerError(extractApiError(err).message);
    }
  };

  const onCardSubmit = async (values: CustomerLoginFormValues) => {
    setServerError(null);
    try {
      const auth = await authService.login(values);
      setSetupSession(auth);
      navigate('/dashboard', { replace: true });
    } catch (err) {
      setServerError(extractApiError(err).message);
    }
  };

  return (
    <div className="mx-auto max-w-md">
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
        <h1 className="text-2xl font-bold text-[#0a1628]">Customer Login</h1>
        <p className="mt-1 text-sm text-slate-600">
          Sign in with your registered email &amp; password or an activated
          card &amp; PIN.
        </p>

        <div className="mt-5 grid grid-cols-2 rounded-xl bg-slate-100 p-1">
          <button
            type="button"
            onClick={() => {
              setMode('account');
              setServerError(null);
            }}
            className={`rounded-lg py-2 text-xs font-semibold transition-colors ${
              mode === 'account'
                ? 'bg-white text-[#0a1628] shadow-xs'
                : 'text-slate-600 hover:text-slate-900'
            }`}
          >
            Email &amp; Password
          </button>
          <button
            type="button"
            onClick={() => {
              setMode('card');
              setServerError(null);
            }}
            className={`rounded-lg py-2 text-xs font-semibold transition-colors ${
              mode === 'card'
                ? 'bg-white text-[#0a1628] shadow-xs'
                : 'text-slate-600 hover:text-slate-900'
            }`}
          >
            Card &amp; PIN
          </button>
        </div>

        {justRegistered && !serverError && (
          <div
            role="status"
            className="mt-5 rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800"
          >
            Registration successful. Please sign in with your email and
            password.
          </div>
        )}

        {serverError && (
          <div
            role="alert"
            className="mt-5 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
          >
            {serverError}
          </div>
        )}

        {mode === 'account' ? (
          <form
            onSubmit={accountForm.handleSubmit(onAccountSubmit)}
            className="mt-6 space-y-4"
            noValidate
          >
            <Input
              label="Email Address"
              type="email"
              placeholder="elena@example.test"
              error={accountForm.formState.errors.email?.message}
              {...accountForm.register('email')}
            />
            <Input
              label="Password"
              type="password"
              placeholder="Enter password"
              autoComplete="current-password"
              error={accountForm.formState.errors.password?.message}
              {...accountForm.register('password')}
            />
            <div className="pt-2">
              <Button
                type="submit"
                className="w-full"
                isLoading={accountForm.formState.isSubmitting}
              >
                Sign In
              </Button>
            </div>
          </form>
        ) : (
          <form
            onSubmit={cardForm.handleSubmit(onCardSubmit)}
            className="mt-6 space-y-4"
            noValidate
          >
            <Input
              label="Card Number"
              placeholder="4999 0000 0000 0000"
              autoComplete="off"
              error={cardForm.formState.errors.cardNumber?.message}
              {...cardForm.register('cardNumber')}
            />
            <Input
              label="4-Digit PIN"
              type="password"
              inputMode="numeric"
              maxLength={4}
              placeholder="••••"
              autoComplete="off"
              error={cardForm.formState.errors.pin?.message}
              {...cardForm.register('pin')}
            />
            <div className="pt-2">
              <Button
                type="submit"
                className="w-full"
                isLoading={cardForm.formState.isSubmitting}
              >
                Sign In with Card
              </Button>
            </div>
          </form>
        )}

        <div className="mt-5 flex flex-col gap-2 text-center text-xs text-slate-500">
          <p>
            New customer?{' '}
            <Link
              to="/register"
              className="font-semibold text-[#0f2342] hover:underline"
            >
              Create an account
            </Link>
          </p>
          <p>
            Need to activate a new card?{' '}
            <Link
              to="/first-time-login"
              className="font-semibold text-[#0f2342] hover:underline"
            >
              Complete First-Time Login
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
};
