import React, { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useNavigate } from 'react-router-dom';
import { extractApiError } from '../api/axiosInstance';
import { Button } from '../components/common/Button';
import { Input } from '../components/common/Input';
import { useAuth } from '../hooks/useAuth';
import { loginSchema, type LoginFormValues } from '../schemas/loginSchema';
import { authService } from '../services/authService';

export const FirstTimeLoginPage: React.FC = () => {
  const navigate = useNavigate();
  const { setSetupSession, setApplicationResult } = useAuth();
  const [serverError, setServerError] = useState<string | null>(null);

  useEffect(() => {
    setApplicationResult(null);
  }, [setApplicationResult]);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<LoginFormValues>({
    resolver: zodResolver(loginSchema),
    defaultValues: {
      cardNumber: '',
      temporaryPin: '',
      documentNumber: '',
    },
  });

  const onSubmit = async (values: LoginFormValues) => {
    setServerError(null);
    try {
      const auth = await authService.firstTimeLogin(values);
      setSetupSession(auth);
      navigate('/change-pin', { replace: true });
    } catch (err) {
      const apiError = extractApiError(err);
      setServerError(apiError.message);
    }
  };

  return (
    <div className="mx-auto max-w-md">
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
        <h1 className="text-2xl font-bold text-[#0a1628]">First-Time Login</h1>
        <p className="mt-1 text-sm text-slate-600">
          Verify your synthetic card number, temporary PIN, and original
          document ID to set your personal PIN.
        </p>

        {serverError && (
          <div
            role="alert"
            className="mt-5 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
          >
            {serverError}
          </div>
        )}

        <form
          onSubmit={handleSubmit(onSubmit)}
          className="mt-6 space-y-4"
          noValidate
        >
          <Input
            label="Synthetic Card Number"
            placeholder="4999 0000 0000 0000"
            autoComplete="off"
            error={errors.cardNumber?.message}
            {...register('cardNumber')}
          />

          <Input
            label="Temporary 4-Digit PIN"
            type="password"
            inputMode="numeric"
            maxLength={4}
            placeholder="••••"
            autoComplete="off"
            error={errors.temporaryPin?.message}
            {...register('temporaryPin')}
          />

          <Input
            label="Original Document ID"
            placeholder="DEMO-1001"
            autoComplete="off"
            error={errors.documentNumber?.message}
            {...register('documentNumber')}
          />

          <div className="pt-2">
            <Button
              type="submit"
              className="w-full"
              isLoading={isSubmitting}
            >
              Verify &amp; Continue
            </Button>
          </div>
        </form>
      </div>
    </div>
  );
};
