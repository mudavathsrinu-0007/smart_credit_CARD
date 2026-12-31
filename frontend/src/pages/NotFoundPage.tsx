import React from 'react';
import { Link } from 'react-router-dom';
import { Button } from '../components/common/Button';

export const NotFoundPage: React.FC = () => (
  <div className="mx-auto max-w-md py-12 text-center">
    <h1 className="text-3xl font-bold text-[#0a1628]">Page Not Found</h1>
    <p className="mt-2 text-sm text-slate-600">
      The page you requested does not exist.
    </p>
    <div className="mt-6">
      <Link to="/">
        <Button variant="primary">Go Home</Button>
      </Link>
    </div>
  </div>
);
