import React, { useEffect } from 'react';
import { Link } from 'react-router-dom';
import { Button } from '../components/common/Button';
import { useAuth } from '../hooks/useAuth';

export const SuccessPage: React.FC = () => {
  const { markPinChangedSuccess, clearPinChangedSuccess } = useAuth();

  useEffect(() => {
    markPinChangedSuccess();
  }, [markPinChangedSuccess]);

  return (
    <div className="mx-auto max-w-lg">
      <div className="rounded-2xl border border-emerald-200 bg-white p-8 text-center shadow-sm">
        <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-emerald-100 text-emerald-700">
          <svg
            className="h-6 w-6"
            fill="none"
            viewBox="0 0 24 24"
            strokeWidth={2}
            stroke="currentColor"
            aria-hidden="true"
          >
            <path
              strokeLinecap="round"
              strokeLinejoin="round"
              d="M4.5 12.75l6 6 9-13.5"
            />
          </svg>
        </div>
        <h1 className="mt-4 text-2xl font-bold text-[#0a1628]">
          Card Activated &amp; PIN Updated
        </h1>
        <p className="mt-2 text-sm text-slate-600">
          Your personal PIN has been saved, your temporary PIN has been
          invalidated, and the change has been recorded for auditing.
        </p>
        <div className="mt-6">
          <Link to="/" onClick={clearPinChangedSuccess}>
            <Button variant="primary">Return to Home</Button>
          </Link>
        </div>
      </div>
    </div>
  );
};
