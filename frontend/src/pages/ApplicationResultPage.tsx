import React from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { Button } from '../components/common/Button';
import { CreditCard } from '../components/common/CreditCard';
import { StatusBadge } from '../components/common/StatusBadge';
import { useAuth } from '../hooks/useAuth';
import { formatCardNumberDisplay } from '../utils/formatters';

export const ApplicationResultPage: React.FC = () => {
  const navigate = useNavigate();
  const { applicationResult, setApplicationResult } = useAuth();

  if (!applicationResult) {
    return <Navigate to="/apply" replace />;
  }

  const isApproved = applicationResult.status === 'APPROVED';

  return (
    <div className="mx-auto max-w-2xl space-y-6">
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 pb-5">
          <div>
            <p className="text-xs font-medium text-slate-500 uppercase">
              Application #{applicationResult.applicationId}
            </p>
            <h1 className="mt-1 text-2xl font-bold text-[#0a1628]">
              Application Decision
            </h1>
          </div>
          <StatusBadge status={applicationResult.status} />
        </div>

        <div className="mt-6 rounded-xl bg-slate-50 p-4">
          <p className="text-xs font-semibold text-slate-500 uppercase">
            Evaluated Credit Score
          </p>
          <p className="mt-1 text-3xl font-bold text-[#0f2342]">
            {applicationResult.creditScore}
          </p>
        </div>

        {isApproved &&
        applicationResult.cardType &&
        applicationResult.creditLimit != null &&
        applicationResult.maskedCardNumber ? (
          <div className="mt-6 space-y-6">
            <CreditCard
              cardType={applicationResult.cardType}
              maskedCardNumber={applicationResult.maskedCardNumber}
              creditLimit={applicationResult.creditLimit}
              cardholderName={applicationResult.cardholderName ?? undefined}
            />

            <div className="rounded-xl border border-amber-200 bg-amber-50 p-5">
              <h2 className="text-sm font-bold text-amber-900">
                One-Time Synthetic Issuance Credentials
              </h2>
              <p className="mt-1 text-xs text-amber-800">
                Save these synthetic demo credentials now to complete your
                first-time PIN setup. They will not be shown again once you
                leave or refresh this page.
              </p>

              <dl className="mt-4 grid gap-4 sm:grid-cols-2">
                <div className="rounded-lg bg-white p-3 shadow-2xs">
                  <dt className="text-xs font-medium text-slate-500">
                    Demo Card Number
                  </dt>
                  <dd className="mt-1 font-mono text-base font-bold text-[#0a1628]">
                    {applicationResult.demoCardNumber
                      ? formatCardNumberDisplay(applicationResult.demoCardNumber)
                      : applicationResult.maskedCardNumber}
                  </dd>
                </div>
                <div className="rounded-lg bg-white p-3 shadow-2xs">
                  <dt className="text-xs font-medium text-slate-500">
                    Temporary 4-Digit PIN
                  </dt>
                  <dd className="mt-1 font-mono text-base font-bold text-[#0a1628]">
                    {applicationResult.temporaryPin}
                  </dd>
                </div>
              </dl>
            </div>

            <div className="flex flex-wrap justify-end gap-3">
              <Link to="/" onClick={() => setApplicationResult(null)}>
                <Button variant="outline">Back to Home</Button>
              </Link>
              <Button
                variant="primary"
                onClick={() => navigate('/first-time-login')}
              >
                Continue to First-Time Login
              </Button>
            </div>
          </div>
        ) : (
          <div className="mt-6 space-y-5">
            <div className="rounded-xl border border-amber-200 bg-amber-50 p-5 text-sm text-amber-900">
              <p className="font-semibold">Additional Documents Required</p>
              <p className="mt-1">
                Based on your credit score of {applicationResult.creditScore},
                your application requires additional supporting documents before
                a card can be issued. No card number or PIN has been generated.
              </p>
            </div>
            <div className="flex justify-end">
              <Link to="/" onClick={() => setApplicationResult(null)}>
                <Button variant="outline">Return Home</Button>
              </Link>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
