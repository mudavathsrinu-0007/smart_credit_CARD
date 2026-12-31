import React from 'react';
import { Link } from 'react-router-dom';

const CARD_TIERS = [
  {
    name: 'Platinum',
    limit: '$40,000',
    score: 'Score 500',
    accent: 'from-blue-950 via-blue-900 to-indigo-900 text-white border-blue-800',
    badge: 'bg-white/15 text-sky-200',
    description: 'Premier credit limit for top-tier income profiles.',
  },
  {
    name: 'Gold',
    limit: '$20,000',
    score: 'Score 300',
    accent: 'from-white to-sky-50 text-slate-900 border-sky-200',
    badge: 'bg-blue-100 text-blue-800',
    description: 'Balanced limit tailored for experienced cardholders.',
  },
  {
    name: 'Visa',
    limit: '$10,000',
    score: 'Score 150',
    accent: 'from-white to-blue-50 text-slate-900 border-blue-200',
    badge: 'bg-sky-100 text-sky-800',
    description: 'Reliable everyday credit line for eligible applicants.',
  },
];

export const HomePage: React.FC = () => {
  return (
    <div className="space-y-14">
      {/* Public Landing Hero — clean white layout with soft blue gradients */}
      <section className="relative overflow-hidden rounded-3xl border border-blue-100 bg-gradient-to-br from-white via-sky-50/70 to-blue-100/60 px-6 py-16 shadow-sm sm:px-12 sm:py-24">
        <div
          className="pointer-events-none absolute -top-24 right-0 h-80 w-80 rounded-full bg-blue-400/15 blur-3xl"
          aria-hidden="true"
        />
        <div
          className="pointer-events-none absolute -bottom-24 left-0 h-72 w-72 rounded-full bg-sky-300/20 blur-3xl"
          aria-hidden="true"
        />

        <div className="relative mx-auto max-w-3xl text-center">
          <span className="inline-flex items-center rounded-full border border-blue-200 bg-white/80 px-4 py-1.5 text-xs font-semibold tracking-wide text-blue-700 shadow-2xs">
            SmartCredit Digital Banking
          </span>

          <h1 className="mt-6 text-4xl font-extrabold tracking-tight text-slate-900 sm:text-6xl">
            Smart Credit Cards,
            <span className="block bg-gradient-to-r from-blue-600 to-indigo-600 bg-clip-text text-transparent">
              Built for Simplicity
            </span>
          </h1>

          <p className="mx-auto mt-5 max-w-xl text-base leading-relaxed text-slate-600">
            Create your SmartCredit account, apply online in minutes, receive
            instant credit score evaluation, and activate your card with
            secure one-time PIN setup.
          </p>

          <div className="mt-9 flex flex-wrap items-center justify-center gap-4">
            <Link
              to="/register"
              className="inline-flex items-center justify-center rounded-xl bg-blue-600 px-7 py-3.5 text-sm font-semibold text-white shadow-md shadow-blue-600/20 transition hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-blue-600 focus:ring-offset-2"
            >
              Get Started
            </Link>

            <Link
              to="/apply"
              className="inline-flex items-center justify-center rounded-xl border border-blue-200 bg-white px-6 py-3.5 text-sm font-semibold text-blue-700 shadow-2xs transition hover:bg-blue-50"
            >
              Apply Now
            </Link>

            <Link
              to="/login"
              className="inline-flex items-center justify-center rounded-xl px-5 py-3.5 text-sm font-semibold text-slate-700 transition hover:text-blue-700"
            >
              Login &rarr;
            </Link>
          </div>
        </div>
      </section>

      {/* Illustrative Card Tiers */}
      <section className="space-y-5">
        <div>
          <h2 className="text-xl font-bold text-slate-900">
            Illustrative Card Tiers
          </h2>
          <p className="text-sm text-slate-500">
            Synthetic demonstration limits mapped to your evaluated credit
            score.
          </p>
        </div>

        <div className="grid gap-6 sm:grid-cols-3">
          {CARD_TIERS.map((tier) => (
            <div
              key={tier.name}
              className={`rounded-2xl border bg-gradient-to-br p-6 shadow-xs ${tier.accent}`}
            >
              <div className="flex items-center justify-between">
                <h3 className="text-lg font-bold">{tier.name}</h3>
                <span
                  className={`rounded-full px-2.5 py-1 text-xs font-semibold ${tier.badge}`}
                >
                  {tier.score}
                </span>
              </div>
              <p className="mt-4 text-3xl font-extrabold tracking-tight">
                {tier.limit}
              </p>
              <p className="mt-2 text-sm opacity-80">{tier.description}</p>
            </div>
          ))}
        </div>
      </section>
    </div>
  );
};
