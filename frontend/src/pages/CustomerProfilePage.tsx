import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { extractApiError } from '../api/axiosInstance';
import { Button } from '../components/common/Button';
import { CreditCard } from '../components/common/CreditCard';
import { LoadingSpinner } from '../components/common/LoadingSpinner';
import { useAuth } from '../hooks/useAuth';
import { customerService } from '../services/customerService';
import type { CustomerProfileResponse } from '../types/customer';

export const CustomerProfilePage: React.FC = () => {
  const navigate = useNavigate();
  const { logout } = useAuth();
  const [profile, setProfile] = useState<CustomerProfileResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    const loadProfile = async () => {
      try {
        const data = await customerService.getMyProfile();
        if (active) {
          setProfile(data);
        }
      } catch (err) {
        if (active) {
          setError(extractApiError(err).message);
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };
    void loadProfile();
    return () => {
      active = false;
    };
  }, []);

  const handleLogout = async () => {
    navigate('/', { replace: true });
    await logout();
  };

  if (loading) {
    return <LoadingSpinner label="Loading your profile..." />;
  }

  if (error || !profile) {
    return (
      <div className="mx-auto max-w-lg rounded-2xl border border-red-200 bg-white p-6 text-center shadow-sm">
        <p role="alert" className="text-sm font-medium text-red-700">
          {error || 'Unable to load customer profile.'}
        </p>
        <div className="mt-4">
          <Button variant="outline" onClick={handleLogout}>
            Return to Login
          </Button>
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-8">
      <div className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <div>
          <p className="text-xs font-semibold tracking-wider text-slate-500 uppercase">
            Customer Profile
          </p>
          <h1 className="mt-1 text-2xl font-bold text-[#0a1628]">
            {profile.fullName}
          </h1>
          <p className="mt-1 text-sm text-slate-600">{profile.email}</p>
        </div>
        <div className="flex items-center gap-4">
          {profile.creditScore != null && (
            <div className="rounded-xl bg-slate-50 px-4 py-2 text-right">
              <p className="text-xs font-medium text-slate-500 uppercase">
                Credit Score
              </p>
              <p className="text-xl font-bold text-[#0f2342]">
                {profile.creditScore}
              </p>
            </div>
          )}
          <Button variant="outline" onClick={handleLogout}>
            Logout
          </Button>
        </div>
      </div>

      <section className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <h2 className="text-lg font-bold text-[#0a1628]">Account Details</h2>
        <dl className="mt-4 grid gap-4 sm:grid-cols-3">
          <div>
            <dt className="text-xs font-medium text-slate-500 uppercase">
              Phone
            </dt>
            <dd className="mt-1 text-sm font-semibold text-slate-900">
              {profile.phone || 'Not provided yet'}
            </dd>
          </div>
          <div>
            <dt className="text-xs font-medium text-slate-500 uppercase">
              Employment Type
            </dt>
            <dd className="mt-1 text-sm font-semibold text-slate-900">
              {profile.employmentType
                ? profile.employmentType.replace('_', ' ')
                : 'Not provided yet'}
            </dd>
          </div>
          <div>
            <dt className="text-xs font-medium text-slate-500 uppercase">
              Employer
            </dt>
            <dd className="mt-1 text-sm font-semibold text-slate-900">
              {profile.employerName || 'Not applicable'}
            </dd>
          </div>
        </dl>
      </section>

      <section className="space-y-4">
        <h2 className="text-lg font-bold text-[#0a1628]">Your Credit Cards</h2>
        {profile.cards.length === 0 ? (
          <div className="rounded-2xl border border-slate-200 bg-white p-6 text-sm text-slate-600">
            No cards found on this profile.
          </div>
        ) : (
          <div className="grid gap-6 md:grid-cols-2">
            {profile.cards.map((card) => (
              <div key={card.cardId} className="space-y-3">
                <CreditCard
                  cardType={card.cardType}
                  maskedCardNumber={card.maskedCardNumber}
                  creditLimit={card.creditLimit}
                  cardholderName={card.cardholderName}
                />
                <div className="flex items-center justify-between rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-xs">
                  <span className="font-medium text-slate-600">
                    Card Status
                  </span>
                  <span className="rounded-full bg-emerald-100 px-2.5 py-0.5 font-semibold text-emerald-800">
                    {card.status}
                  </span>
                </div>
              </div>
            ))}
          </div>
        )}
      </section>
    </div>
  );
};
