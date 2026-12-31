import React, { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useNavigate } from 'react-router-dom';
import { extractApiError } from '../api/axiosInstance';
import { Button } from '../components/common/Button';
import { Input } from '../components/common/Input';
import { useAuth } from '../hooks/useAuth';
import { pinSchema, type PinFormValues } from '../schemas/pinSchema';
import { cardService } from '../services/cardService';

export const ChangePinPage: React.FC = () => {
  const navigate = useNavigate();
  const { clearSetupSession } = useAuth();
  const [serverError, setServerError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<PinFormValues>({
    resolver: zodResolver(pinSchema),
    defaultValues: {
      newPin: '',
      confirmPin: '',
    },
  });

  const onSubmit = async (values: PinFormValues) => {
    setServerError(null);
    try {
      await cardService.changePin(values);
      reset();
      navigate('/success', { replace: true });
    } catch (err) {
      const apiError = extractApiError(err);
      if (apiError.status === 401 || apiError.status === 403) {
        clearSetupSession();
        navigate('/first-time-login', { replace: true });
        return;
      }
      setServerError(apiError.message);
    }
  };

  return (
    <div className="mx-auto max-w-md">
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
        <h1 className="text-2xl font-bold text-[#0a1628]">
          Set Your Personal PIN
        </h1>
        <p className="mt-1 text-sm text-slate-600">
          Choose a new 4-digit numeric PIN different from your temporary PIN to
          activate your card.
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
            label="New 4-Digit PIN"
            type="password"
            inputMode="numeric"
            maxLength={4}
            placeholder="••••"
            autoComplete="new-password"
            error={errors.newPin?.message}
            {...register('newPin')}
          />

          <Input
            label="Confirm New PIN"
            type="password"
            inputMode="numeric"
            maxLength={4}
            placeholder="••••"
            autoComplete="new-password"
            error={errors.confirmPin?.message}
            {...register('confirmPin')}
          />

          <div className="pt-2">
            <Button
              type="submit"
              className="w-full"
              isLoading={isSubmitting}
            >
              Activate Card &amp; Save PIN
            </Button>
          </div>
        </form>
      </div>
    </div>
  );
};
