import React from 'react';
import { Link } from 'react-router-dom';

export type DashboardSection =
  | 'overview'
  | 'applications'
  | 'cards'
  | 'profile';

interface DashboardSidebarProps {
  activeSection: DashboardSection;
  onSelectSection: (section: DashboardSection) => void;
  onLogout: () => void;
}

const NAV_ITEMS: { id: DashboardSection; label: string }[] = [
  { id: 'overview', label: 'Overview' },
  { id: 'applications', label: 'My Applications' },
  { id: 'cards', label: 'My Credit Cards' },
  { id: 'profile', label: 'My Profile' },
];

export const DashboardSidebar: React.FC<DashboardSidebarProps> = ({
  activeSection,
  onSelectSection,
  onLogout,
}) => {
  return (
    <aside className="w-full rounded-2xl border border-slate-200 bg-white p-4 shadow-xs lg:w-64 lg:shrink-0">
      <p className="px-3 text-xs font-semibold tracking-wider text-slate-400 uppercase">
        Customer Portal
      </p>

      <nav className="mt-3 flex flex-wrap gap-1.5 lg:flex-col" aria-label="Dashboard navigation">
        {NAV_ITEMS.map((item) => {
          const active = activeSection === item.id;
          return (
            <button
              key={item.id}
              type="button"
              onClick={() => onSelectSection(item.id)}
              className={`rounded-xl px-3.5 py-2.5 text-left text-sm font-medium transition-colors ${
                active
                  ? 'bg-[#0f2342] text-white'
                  : 'text-slate-700 hover:bg-slate-100'
              }`}
            >
              {item.label}
            </button>
          );
        })}

        <Link
          to="/apply"
          className="rounded-xl px-3.5 py-2.5 text-left text-sm font-semibold text-[#ff6b1a] transition-colors hover:bg-orange-50"
        >
          + Apply for Card
        </Link>

        <button
          type="button"
          onClick={onLogout}
          className="mt-2 rounded-xl border border-slate-200 px-3.5 py-2.5 text-left text-sm font-medium text-red-600 transition-colors hover:bg-red-50 lg:mt-4"
        >
          Logout
        </button>
      </nav>
    </aside>
  );
};
