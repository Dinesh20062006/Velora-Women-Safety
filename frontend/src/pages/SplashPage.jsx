import React, { useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { Shield } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';

export default function SplashPage() {
  const navigate = useNavigate();
  const { isAuthenticated, isAdmin, isPolice } = useAuth();

  useEffect(() => {
    const timer = setTimeout(() => {
      if (isAuthenticated) {
        if (isAdmin) navigate('/admin/dashboard', { replace: true });
        else if (isPolice) navigate('/police/dashboard', { replace: true });
        else navigate('/user/dashboard', { replace: true });
      } else {
        navigate('/welcome', { replace: true });
      }
    }, 1200);
    return () => clearTimeout(timer);
  }, [isAuthenticated, isAdmin, isPolice, navigate]);

  return (
    <div className="splash-screen">
      <div>
        <div className="splash-logo">
          <Shield size={40} />
        </div>
        <h1>VELORA</h1>
        <p>Intelligent Women&apos;s Safety Ecosystem</p>
        <button type="button" className="btn btn-secondary" onClick={() => navigate('/welcome')}>
          Continue
        </button>
      </div>
    </div>
  );
}
