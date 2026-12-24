import React from 'react';
import { Link } from 'react-router-dom';
import { ShieldOff } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';

export default function AccessDeniedPage() {
  const { user } = useAuth();
  const home =
    user?.role === 'ADMIN'
      ? '/admin/dashboard'
      : user?.role === 'POLICE'
      ? '/police/dashboard'
      : '/user/dashboard';

  return (
    <div className="auth-shell">
      <main className="auth-main">
        <section className="auth-card" style={{ textAlign: 'center' }}>
          <ShieldOff size={42} color="#dc2626" />
          <h2 style={{ marginTop: 12 }}>Access Denied</h2>
          <p className="auth-subtitle">
            Your current role (<strong>{user?.role || 'GUEST'}</strong>) does not have permission to view this dashboard or page.
          </p>
          <Link to={home} className="btn btn-primary">
            Return to Your Authorized Dashboard
          </Link>
        </section>
      </main>
    </div>
  );
}
