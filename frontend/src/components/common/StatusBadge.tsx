import React from 'react';
import type { ApplicationStatus } from '../../types/application';

export const StatusBadge: React.FC<{ status: ApplicationStatus }> = ({
  status,
}) => {
  const isApproved = status === 'APPROVED';
  return (
    <span
      className={`inline-flex items-center rounded-full px-3 py-1 text-xs font-semibold tracking-wide ${
        isApproved
          ? 'bg-emerald-100 text-emerald-800'
          : 'bg-amber-100 text-amber-800'
      }`}
    >
      {isApproved ? 'Approved' : 'Documents Required'}
    </span>
  );
};
