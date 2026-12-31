import React, { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { Link, useNavigate } from 'react-router-dom';
import { extractApiError } from '../api/axiosInstance';
import { Button } from '../components/common/Button';
import { Input } from '../components/common/Input';
import {
  registerSchema,
  type RegisterFormValues,
} from '../schemas/registerSchema';
import { authService } from '../services/authService';

export const RegisterPage: React.FC = () => {
  const navigate = useNavigate();
  const [serverError, setServerError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<RegisterFormValues>({
    resolver: zodResolver(registerSchema),
    defaultValues: {
      fullName: '',
      email: '',
      password: '',
      confirmPassword: '',
    },
  });

  const onSubmit = async (values: RegisterFormValues) => {
    setServerError(null);
    try {
      await authService.register({
        fullName: values.fullName,
        email: values.email,
        password: values.password,
      });
      navigate('/login', { replace: true, state: { registered: true } });
    } catch (err) {
      setServerError(extractApiError(err).message);
    }
  };

  return (
    <div className="mx-auto max-w-md py-4">
      <div className="rounded-3xl border border-blue-100 bg-gradient-to-b from-white to-sky-50/40 p-6 shadow-sm sm:p-8">
        <h1 className="text-2xl font-bold text-slate-900">Create Account</h1>
        <p className="mt-1 text-sm text-slate-600">
          Register your SmartCredit customer account to apply for cards and
          track application status.
        </p>

        {serverError && (
          <div
            role="alert"
            className="mt-5 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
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
            label="Full Name"
            placeholder="Elena Rostova"
            error={errors.fullName?.message}
            {...register('fullName')}
          />

          <Input
            label="Email Address"
            type="email"
            placeholder="elena@example.test"
            error={errors.email?.message}
            {...register('email')}
          />

          <Input
            label="Password"
            type="password"
            placeholder="At least 8 characters"
            autoComplete="new-password"
            error={errors.password?.message}
            {...register('password')}
          />

          <Input
            label="Confirm Password"
            type="password"
            placeholder="Re-enter password"
            autoComplete="new-password"
            error={errors.confirmPassword?.message}
            {...register('confirmPassword')}
          />

          <div className="pt-2">
            <Button
              type="submit"
              className="w-full rounded-xl bg-blue-600 hover:bg-blue-700 focus:ring-blue-600"
              isLoading={isSubmitting}
            >
              Register
            </Button>
          </div>
        </form>

        <p className="mt-5 text-center text-xs text-slate-500">
          Already have an account?{' '}
          <Link
            to="/login"
            className="font-semibold text-blue-700 hover:underline"
          >
            Login
          </Link>
        </p>
      </div>
    </div>
  );
};
