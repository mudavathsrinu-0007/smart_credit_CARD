import React from 'react';
import { Route, Routes } from 'react-router-dom';
import { ApplicationResultPage } from '../pages/ApplicationResultPage';
import { ApplyCardPage } from '../pages/ApplyCardPage';
import { ChangePinPage } from '../pages/ChangePinPage';
import { CustomerProfilePage } from '../pages/CustomerProfilePage';
import { DashboardPage } from '../pages/DashboardPage';
import { FirstTimeLoginPage } from '../pages/FirstTimeLoginPage';
import { HomePage } from '../pages/HomePage';
import { LoginPage } from '../pages/LoginPage';
import { NotFoundPage } from '../pages/NotFoundPage';
import { RegisterPage } from '../pages/RegisterPage';
import { SuccessPage } from '../pages/SuccessPage';
import { ProtectedRoute } from './ProtectedRoute';

export const AppRoutes: React.FC = () => (
  <Routes>
    <Route path="/" element={<HomePage />} />
    <Route path="/apply" element={<ApplyCardPage />} />
    <Route path="/application-result" element={<ApplicationResultPage />} />
    <Route path="/first-time-login" element={<FirstTimeLoginPage />} />
    <Route path="/register" element={<RegisterPage />} />
    <Route path="/login" element={<LoginPage />} />
    <Route
      path="/change-pin"
      element={
        <ProtectedRoute allowedScopes={['PIN_SETUP']}>
          <ChangePinPage />
        </ProtectedRoute>
      }
    />
    <Route
      path="/dashboard"
      element={
        <ProtectedRoute allowedScopes={['ACCOUNT_AUTH', 'CUSTOMER_AUTH']}>
          <DashboardPage />
        </ProtectedRoute>
      }
    />
    <Route
      path="/profile"
      element={
        <ProtectedRoute allowedScopes={['ACCOUNT_AUTH', 'CUSTOMER_AUTH']}>
          <CustomerProfilePage />
        </ProtectedRoute>
      }
    />
    <Route path="/success" element={<SuccessPage />} />
    <Route path="*" element={<NotFoundPage />} />
  </Routes>
);
