import React from 'react';

export const LoadingSpinner: React.FC<{ label?: string }> = ({
  label = 'Loading...',
}) => (
  <div
    className="flex items-center justify-center gap-3 py-8 text-slate-600"
    role="status"
    aria-live="polite"
  >
    <div className="h-5 w-5 animate-spin rounded-full border-2 border-[#0f2342] border-t-transparent" />
    <span className="text-sm font-medium">{label}</span>
  </div>
);
