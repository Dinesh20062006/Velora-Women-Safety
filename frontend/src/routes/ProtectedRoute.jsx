import React from 'react';
import { Navigate } from 'react-router-dom';
import { useAuth } from '../hooks/useAuth';
import AccessDeniedPage from '../pages/AccessDeniedPage';

export default function ProtectedRoute({ children, allowedRoles = ['USER', 'ADMIN', 'POLICE'] }) {
  const { isAuthenticated, user } = useAuth();

  if (!isAuthenticated) {
    if (allowedRoles.length === 1 && allowedRoles[0] === 'POLICE') {
      return <Navigate to="/police/login" replace />;
    }
    if (allowedRoles.length === 1 && allowedRoles[0] === 'ADMIN') {
      return <Navigate to="/admin/login" replace />;
    }
    return <Navigate to="/login" replace />;
  }

  if (!allowedRoles.includes(user?.role)) {
    return <AccessDeniedPage />;
  }

  return children;
}
