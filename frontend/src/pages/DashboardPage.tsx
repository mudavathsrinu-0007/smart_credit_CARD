import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { extractApiError } from '../api/axiosInstance';
import { Button } from '../components/common/Button';
import { CreditCard } from '../components/common/CreditCard';
import { LoadingSpinner } from '../components/common/LoadingSpinner';
import { StatusBadge } from '../components/common/StatusBadge';
import {
  DashboardSidebar,
  type DashboardSection,
} from '../components/layout/DashboardSidebar';
import { useAuth } from '../hooks/useAuth';
import { applicationService } from '../services/applicationService';
import { customerService } from '../services/customerService';
import type { ApplicationSummaryResponse } from '../types/application';
import type { CustomerProfileResponse } from '../types/customer';

export const DashboardPage: React.FC = () => {
  const navigate = useNavigate();
  const { scope, logout } = useAuth();
  const [activeSection, setActiveSection] =
    useState<DashboardSection>('overview');
  const [profile, setProfile] = useState<CustomerProfileResponse | null>(null);
  const [applications, setApplications] = useState<
    ApplicationSummaryResponse[]
  >([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    const loadDashboard = async () => {
      try {
        const profileData = await customerService.getMyProfile();
        let appsData: ApplicationSummaryResponse[] = [];
        if (scope === 'ACCOUNT_AUTH') {
          appsData = await applicationService.getMyApplications();
        }
        if (active) {
          setProfile(profileData);
          setApplications(appsData);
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
    void loadDashboard();
    return () => {
      active = false;
    };
  }, [scope]);

  const handleLogout = async () => {
    navigate('/', { replace: true });
    await logout();
  };

  if (loading) {
    return <LoadingSpinner label="Loading your SmartCredit dashboard..." />;
  }

  if (error || !profile) {
    return (
      <div className="mx-auto max-w-lg rounded-2xl border border-red-200 bg-white p-6 text-center shadow-sm">
        <p role="alert" className="text-sm font-medium text-red-700">
          {error || 'Unable to load dashboard.'}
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
    <div className="flex flex-col gap-6 lg:flex-row lg:items-start">
      <DashboardSidebar
        activeSection={activeSection}
        onSelectSection={setActiveSection}
        onLogout={handleLogout}
      />

      <div className="min-w-0 flex-1 space-y-6">
        {/* Overview Header */}
        <section className="rounded-2xl bg-gradient-to-br from-[#0a1628] via-[#0f2342] to-[#17345e] p-6 text-white shadow-md">
          <div className="flex flex-wrap items-center justify-between gap-4">
            <div>
              <p className="text-xs font-semibold tracking-wider text-[#e0b841] uppercase">
                Welcome Back
              </p>
              <h1 className="mt-1 text-2xl font-bold">{profile.fullName}</h1>
              <p className="mt-1 text-sm text-slate-300">{profile.email}</p>
            </div>
            <div className="flex items-center gap-3">
              {profile.creditScore != null && (
                <div className="rounded-xl bg-white/10 px-4 py-2 text-right">
                  <p className="text-xs text-slate-300 uppercase">
                    Credit Score
                  </p>
                  <p className="text-xl font-bold text-white">
                    {profile.creditScore}
                  </p>
                </div>
              )}
              <Link to="/apply">
                <Button variant="secondary">Apply for Card</Button>
              </Link>
            </div>
          </div>
        </section>

        {/* Overview quick stats */}
        {activeSection === 'overview' && (
          <div className="grid gap-4 sm:grid-cols-3">
            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-2xs">
              <p className="text-xs font-semibold text-slate-500 uppercase">
                My Applications
              </p>
              <p className="mt-2 text-2xl font-bold text-[#0a1628]">
                {applications.length}
              </p>
            </div>
            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-2xs">
              <p className="text-xs font-semibold text-slate-500 uppercase">
                My Credit Cards
              </p>
              <p className="mt-2 text-2xl font-bold text-[#0a1628]">
                {profile.cards.length}
              </p>
            </div>
            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-2xs">
              <p className="text-xs font-semibold text-slate-500 uppercase">
                Active Cards
              </p>
              <p className="mt-2 text-2xl font-bold text-emerald-700">
                {profile.cards.filter((c) => c.status === 'ACTIVE').length}
              </p>
            </div>
          </div>
        )}

        {/* My Applications & Application Status */}
        {(activeSection === 'overview' || activeSection === 'applications') && (
          <section className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
            <div className="flex items-center justify-between gap-3">
              <h2 className="text-lg font-bold text-[#0a1628]">
                My Applications &amp; Status
              </h2>
              <Link
                to="/apply"
                className="text-xs font-semibold text-[#ff6b1a] hover:underline"
              >
                New Application &rarr;
              </Link>
            </div>

            {applications.length === 0 ? (
              <p className="mt-4 text-sm text-slate-600">
                {scope === 'ACCOUNT_AUTH'
                  ? 'No credit card applications submitted yet.'
                  : 'Sign in with your email & password account to view full application history.'}
              </p>
            ) : (
              <div className="mt-4 divide-y divide-slate-100">
                {applications.map((app) => (
                  <div
                    key={app.applicationId}
                    className="flex flex-wrap items-center justify-between gap-3 py-3"
                  >
                    <div>
                      <p className="text-sm font-semibold text-slate-900">
                        Application #{app.applicationId}
                      </p>
                      <p className="text-xs text-slate-500">
                        Submitted{' '}
                        {new Date(app.createdAt).toLocaleDateString('en-US', {
                          year: 'numeric',
                          month: 'short',
                          day: 'numeric',
                        })}
                      </p>
                    </div>
                    <StatusBadge status={app.status} />
                  </div>
                ))}
              </div>
            )}
          </section>
        )}

        {/* My Credit Cards & Card Status */}
        {(activeSection === 'overview' || activeSection === 'cards') && (
          <section className="space-y-4">
            <h2 className="text-lg font-bold text-[#0a1628]">
              My Credit Cards
            </h2>
            {profile.cards.length === 0 ? (
              <div className="rounded-2xl border border-slate-200 bg-white p-6 text-sm text-slate-600">
                No credit cards issued yet. Submit an application to get
                started.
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
                      <div className="flex items-center gap-2">
                        <span
                          className={`rounded-full px-2.5 py-0.5 font-semibold ${
                            card.status === 'ACTIVE'
                              ? 'bg-emerald-100 text-emerald-800'
                              : 'bg-amber-100 text-amber-800'
                          }`}
                        >
                          {card.status === 'PENDING_PIN'
                            ? 'Pending PIN Setup'
                            : card.status}
                        </span>
                        {card.status === 'PENDING_PIN' && (
                          <Link
                            to="/first-time-login"
                            className="font-semibold text-[#0f2342] hover:underline"
                          >
                            Activate
                          </Link>
                        )}
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </section>
        )}

        {/* My Profile */}
        {(activeSection === 'overview' || activeSection === 'profile') && (
          <section className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
            <h2 className="text-lg font-bold text-[#0a1628]">My Profile</h2>
            <dl className="mt-4 grid gap-4 sm:grid-cols-2">
              <div>
                <dt className="text-xs font-medium text-slate-500 uppercase">
                  Full Name
                </dt>
                <dd className="mt-1 text-sm font-semibold text-slate-900">
                  {profile.fullName}
                </dd>
              </div>
              <div>
                <dt className="text-xs font-medium text-slate-500 uppercase">
                  Email
                </dt>
                <dd className="mt-1 text-sm font-semibold text-slate-900">
                  {profile.email}
                </dd>
              </div>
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
                  Employment
                </dt>
                <dd className="mt-1 text-sm font-semibold text-slate-900">
                  {profile.employmentType
                    ? `${profile.employmentType.replace('_', ' ')}${profile.employerName ? ` — ${profile.employerName}` : ''}`
                    : 'Not provided yet'}
                </dd>
              </div>
            </dl>
          </section>
        )}
      </div>
    </div>
  );
};
