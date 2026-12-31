import React from 'react';
import { Footer } from './Footer';
import { Navbar } from './Navbar';

export const MainLayout: React.FC<{ children: React.ReactNode }> = ({
  children,
}) => (
  <div className="flex min-h-screen flex-col bg-slate-50">
    <Navbar />
    <main className="mx-auto w-full max-w-5xl flex-1 px-4 py-8 sm:px-6">
      {children}
    </main>
    <Footer />
  </div>
);
