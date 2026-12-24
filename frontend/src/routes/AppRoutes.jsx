import React from 'react';
import { Navigate, Route, Routes } from 'react-router-dom';
import ProtectedRoute from './ProtectedRoute';
import UserLayout from '../layouts/UserLayout';
import AdminLayout from '../layouts/AdminLayout';
import PoliceLayout from '../layouts/PoliceLayout';

import SplashPage from '../pages/SplashPage';
import WelcomePage from '../pages/WelcomePage';
import RegisterPage from '../pages/RegisterPage';
import LoginPage from '../pages/LoginPage';
import OtpVerifyPage from '../pages/OtpVerifyPage';
import AdminLoginPage from '../pages/AdminLoginPage';
import AccessDeniedPage from '../pages/AccessDeniedPage';

import UserDashboardPage from '../pages/UserDashboardPage';
import EmergencySosPage from '../pages/EmergencySosPage';
import ReportIncidentPage from '../pages/ReportIncidentPage';
import MyIncidentsPage from '../pages/MyIncidentsPage';
import IncidentDetailsPage from '../pages/IncidentDetailsPage';
import SafeRouteFinderPage from '../pages/SafeRouteFinderPage';
import RouteResultsPage from '../pages/RouteResultsPage';
import ChatbotPage from '../pages/ChatbotPage';
import NotificationsPage from '../pages/NotificationsPage';
import ProfilePage from '../pages/ProfilePage';
import EmergencyContactsPage from '../pages/EmergencyContactsPage';

import AdminDashboardPage from '../pages/AdminDashboardPage';
import AdminUsersPage from '../pages/AdminUsersPage';
import AdminPolicePage from '../pages/AdminPolicePage';
import AdminIncidentsPage from '../pages/AdminIncidentsPage';
import AdminSosPage from '../pages/AdminSosPage';
import AdminReportsPage from '../pages/AdminReportsPage';

import PoliceLoginPage from '../pages/police/PoliceLoginPage';
import PoliceDashboardPage from '../pages/police/PoliceDashboardPage';
import PoliceSosPage from '../pages/police/PoliceSosPage';
import PoliceIncidentsPage from '../pages/police/PoliceIncidentsPage';
import PoliceCasesPage from '../pages/police/PoliceCasesPage';
import PoliceMapPage from '../pages/police/PoliceMapPage';
import PoliceNotificationsPage from '../pages/police/PoliceNotificationsPage';
import PoliceProfilePage from '../pages/police/PoliceProfilePage';

export default function AppRoutes() {
  return (
    <Routes>
      <Route path="/" element={<SplashPage />} />
      <Route path="/welcome" element={<WelcomePage />} />
      <Route path="/register" element={<RegisterPage />} />
      <Route path="/login" element={<LoginPage />} />
      <Route path="/verify-otp" element={<OtpVerifyPage />} />
      <Route path="/admin/login" element={<AdminLoginPage />} />
      <Route path="/police/login" element={<PoliceLoginPage />} />
      <Route path="/unauthorized" element={<AccessDeniedPage />} />

      {/* USER Routes (with /user/dashboard + existing /dashboard aliases) */}
      <Route
        element={
          <ProtectedRoute allowedRoles={['USER']}>
            <UserLayout />
          </ProtectedRoute>
        }
      >
        <Route path="/user/dashboard" element={<UserDashboardPage />} />
        <Route path="/dashboard" element={<UserDashboardPage />} />
        <Route path="/sos" element={<EmergencySosPage />} />
        <Route path="/incidents/new" element={<ReportIncidentPage />} />
        <Route path="/incidents" element={<MyIncidentsPage />} />
        <Route path="/incidents/:id" element={<IncidentDetailsPage />} />
        <Route path="/routes" element={<SafeRouteFinderPage />} />
        <Route path="/routes/results" element={<RouteResultsPage />} />
        <Route path="/chatbot" element={<ChatbotPage />} />
        <Route path="/notifications" element={<NotificationsPage />} />
        <Route path="/profile" element={<ProfilePage />} />
        <Route path="/contacts" element={<EmergencyContactsPage />} />
      </Route>

      {/* POLICE Routes */}
      <Route
        path="/police"
        element={
          <ProtectedRoute allowedRoles={['POLICE']}>
            <PoliceLayout />
          </ProtectedRoute>
        }
      >
        <Route index element={<Navigate to="/police/dashboard" replace />} />
        <Route path="dashboard" element={<PoliceDashboardPage />} />
        <Route path="sos" element={<PoliceSosPage />} />
        <Route path="incidents" element={<PoliceIncidentsPage />} />
        <Route path="cases" element={<PoliceCasesPage historyMode={false} />} />
        <Route path="history" element={<PoliceCasesPage historyMode={true} />} />
        <Route path="map" element={<PoliceMapPage />} />
        <Route path="notifications" element={<PoliceNotificationsPage />} />
        <Route path="profile" element={<PoliceProfilePage />} />
      </Route>

      {/* ADMIN Routes (with /admin/dashboard + /admin index) */}
      <Route
        path="/admin"
        element={
          <ProtectedRoute allowedRoles={['ADMIN']}>
            <AdminLayout />
          </ProtectedRoute>
        }
      >
        <Route index element={<Navigate to="/admin/dashboard" replace />} />
        <Route path="dashboard" element={<AdminDashboardPage />} />
        <Route path="users" element={<AdminUsersPage />} />
        <Route path="police" element={<AdminPolicePage />} />
        <Route path="incidents" element={<AdminIncidentsPage />} />
        <Route path="sos" element={<AdminSosPage />} />
        <Route path="reports" element={<AdminReportsPage />} />
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
