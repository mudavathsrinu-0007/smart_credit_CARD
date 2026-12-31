import React, { useRef, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useNavigate } from 'react-router-dom';
import { extractApiError } from '../api/axiosInstance';
import { Button } from '../components/common/Button';
import { Input } from '../components/common/Input';
import { useAuth } from '../hooks/useAuth';
import {
  applicationSchema,
  type ApplicationFormValues,
} from '../schemas/applicationSchema';
import { applicationService } from '../services/applicationService';

function generateSubmissionKey(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID();
  }
  return `sub-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
}

export const ApplyCardPage: React.FC = () => {
  const navigate = useNavigate();
  const { setApplicationResult } = useAuth();
  const [serverError, setServerError] = useState<string | null>(null);
  // Keep a stable idempotency key per application attempt so retries do not create duplicate cards.
  const submissionKeyRef = useRef<string>(generateSubmissionKey());

  const {
    register,
    handleSubmit,
    watch,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<ApplicationFormValues>({
    resolver: zodResolver(applicationSchema) as never,
    defaultValues: {
      fullName: '',
      email: '',
      phone: '',
      employmentType: 'EMPLOYED',
      employerName: '',
      annualSalary: undefined,
      existingCardCount: 0,
      documentType: 'DEMO_ID',
      documentNumber: '',
    },
  });

  const employmentType = watch('employmentType');
  const requiresEmployer =
    employmentType === 'EMPLOYED' || employmentType === 'SELF_EMPLOYED';

  const onSubmit = async (values: ApplicationFormValues) => {
    setServerError(null);
    try {
      const response = await applicationService.submitApplication({
        ...values,
        employerName: values.employerName?.trim() || undefined,
        submissionKey: submissionKeyRef.current,
      });
      setApplicationResult(response);
      navigate('/application-result', { replace: true });
    } catch (err) {
      const apiError = extractApiError(err);
      if (apiError.fieldErrors) {
        for (const [field, message] of Object.entries(apiError.fieldErrors)) {
          setError(field as keyof ApplicationFormValues, {
            type: 'server',
            message,
          });
        }
      }
      setServerError(apiError.message);
    }
  };

  return (
    <div className="mx-auto max-w-2xl">
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
        <div className="border-b border-slate-200 pb-5">
          <h1 className="text-2xl font-bold text-[#0a1628]">
            Credit Card Application
          </h1>
          <p className="mt-1 text-sm text-slate-600">
            Enter synthetic demonstration details only. All fields are
            validated on the server.
          </p>
        </div>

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
          className="mt-6 space-y-6"
          noValidate
        >
          <fieldset className="space-y-4">
            <legend className="text-sm font-semibold tracking-wide text-[#0f2342] uppercase">
              Personal Details
            </legend>
            <Input
              label="Full Name"
              placeholder="Alex Mercer"
              error={errors.fullName?.message}
              {...register('fullName')}
            />
            <div className="grid gap-4 sm:grid-cols-2">
              <Input
                label="Email Address"
                type="email"
                placeholder="alex@example.test"
                error={errors.email?.message}
                {...register('email')}
              />
              <Input
                label="Phone Number"
                placeholder="5551234567"
                error={errors.phone?.message}
                {...register('phone')}
              />
            </div>
          </fieldset>

          <fieldset className="space-y-4 border-t border-slate-200 pt-5">
            <legend className="text-sm font-semibold tracking-wide text-[#0f2342] uppercase">
              Employment &amp; Financial
            </legend>
            <div className="grid gap-4 sm:grid-cols-2">
              <div className="flex flex-col gap-1.5">
                <label
                  htmlFor="employmentType"
                  className="text-sm font-medium text-slate-800"
                >
                  Employment Type
                </label>
                <select
                  id="employmentType"
                  className="rounded-lg border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 focus:border-[#0f2342] focus:outline-none focus:ring-2 focus:ring-[#0f2342]/20"
                  {...register('employmentType')}
                >
                  <option value="EMPLOYED">Employed</option>
                  <option value="SELF_EMPLOYED">Self-Employed</option>
                  <option value="STUDENT">Student</option>
                  <option value="RETIRED">Retired</option>
                  <option value="UNEMPLOYED">Unemployed</option>
                </select>
                {errors.employmentType && (
                  <p role="alert" className="text-xs font-medium text-red-600">
                    {errors.employmentType.message}
                  </p>
                )}
              </div>

              <Input
                label={
                  requiresEmployer
                    ? 'Employer Name *'
                    : 'Employer Name (Optional)'
                }
                placeholder="Acme Corp"
                error={errors.employerName?.message}
                {...register('employerName')}
              />
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <Input
                label="Annual Salary (USD)"
                type="number"
                step="0.01"
                min="0"
                placeholder="120000"
                error={errors.annualSalary?.message}
                {...register('annualSalary')}
              />
              <Input
                label="Existing Credit Card Count"
                type="number"
                step="1"
                min="0"
                placeholder="0"
                error={errors.existingCardCount?.message}
                {...register('existingCardCount')}
              />
            </div>
          </fieldset>

          <fieldset className="space-y-4 border-t border-slate-200 pt-5">
            <legend className="text-sm font-semibold tracking-wide text-[#0f2342] uppercase">
              Identity Verification (Synthetic)
            </legend>
            <div className="grid gap-4 sm:grid-cols-2">
              <div className="flex flex-col gap-1.5">
                <label
                  htmlFor="documentType"
                  className="text-sm font-medium text-slate-800"
                >
                  Document Type
                </label>
                <select
                  id="documentType"
                  className="rounded-lg border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 focus:border-[#0f2342] focus:outline-none focus:ring-2 focus:ring-[#0f2342]/20"
                  {...register('documentType')}
                >
                  <option value="DEMO_ID">Demo ID</option>
                  <option value="PASSPORT">Passport</option>
                  <option value="NATIONAL_ID">National ID</option>
                  <option value="DRIVING_LICENSE">Driving License</option>
                </select>
              </div>
              <Input
                label="Document Number"
                placeholder="DEMO-1001"
                error={errors.documentNumber?.message}
                {...register('documentNumber')}
              />
            </div>
          </fieldset>

          <div className="flex justify-end border-t border-slate-200 pt-5">
            <Button type="submit" isLoading={isSubmitting}>
              Submit Application
            </Button>
          </div>
        </form>
      </div>
    </div>
  );
};
