import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Lock } from 'lucide-react';
import AuthLayout from '../layouts/AuthLayout';
import { authService } from '../services/authService';
import { useAuth } from '../hooks/useAuth';

export default function AdminLoginPage() {
  const navigate = useNavigate();
  const { saveSession } = useAuth();
  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [otpSetup, setOtpSetup] = useState(false);
  const [stage, setStage] = useState(1);
  const [otp, setOtp] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [info, setInfo] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handlePasswordLogin = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await authService.login({ identifier, password });
      if (res?.user?.role !== 'ADMIN') {
        setError('This account does not have ADMIN privileges.');
        return;
      }
      saveSession(res.token, res.user);
      navigate('/admin/dashboard', { replace: true });
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleSendAdminOtp = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await authService.forgotPassword(identifier);
      setInfo(res.devOtp ? `${res.message} (Dev OTP: ${res.devOtp})` : res.message);
      setStage(2);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleSetAdminPassword = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await authService.resetPassword({ phone: identifier, otp, newPassword });
      if (res?.user?.role !== 'ADMIN') {
        setError('This mobile number is not configured in ADMIN_PHONES.');
        return;
      }
      saveSession(res.token, res.user);
      navigate('/admin/dashboard', { replace: true });
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthLayout>
      <section className="auth-card">
        <div className="row-actions" style={{ marginBottom: 10 }}>
          <Lock size={22} color="#4c1d95" />
          <h2 style={{ margin: 0 }}>Admin Portal Login</h2>
        </div>
        <p className="auth-subtitle">
          {otpSetup
            ? 'Verify your ADMIN_PHONES mobile once with OTP to set your admin password.'
            : 'Sign in with your Admin mobile/email and password.'}
        </p>

        {info && <div className="notice notice-lavender" style={{ marginBottom: 14 }}>{info}</div>}
        {error && <div className="notice notice-danger" style={{ marginBottom: 14 }}>{error}</div>}

        {!otpSetup ? (
          <form onSubmit={handlePasswordLogin}>
            <div className="form-field">
              <label>Admin Mobile Number or Email</label>
              <input value={identifier} onChange={(e) => setIdentifier(e.target.value)} placeholder="Enter admin mobile or email" required />
            </div>
            <div className="form-field">
              <label>Password</label>
              <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} placeholder="Enter password" required />
            </div>
            <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={loading}>
              {loading ? 'Signing in...' : 'Admin Login'}
            </button>
          </form>
        ) : stage === 1 ? (
          <form onSubmit={handleSendAdminOtp}>
            <div className="form-field">
              <label>Admin Mobile Number (ADMIN_PHONES)</label>
              <input value={identifier} onChange={(e) => setIdentifier(e.target.value)} placeholder="Enter admin mobile number" required />
            </div>
            <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={loading}>
              {loading ? 'Sending OTP...' : 'Send One-Time Setup OTP'}
            </button>
          </form>
        ) : (
          <form onSubmit={handleSetAdminPassword}>
            <div className="form-field">
              <label>6-Digit OTP</label>
              <input value={otp} onChange={(e) => setOtp(e.target.value)} maxLength={6} required />
            </div>
            <div className="form-field">
              <label>Set Admin Password</label>
              <input type="password" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} minLength={6} required />
            </div>
            <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={loading}>
              {loading ? 'Saving...' : 'Verify OTP & Sign In'}
            </button>
          </form>
        )}

        <div style={{ marginTop: 14, textAlign: 'center' }}>
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            onClick={() => { setOtpSetup(!otpSetup); setStage(1); setError(''); setInfo(''); }}
          >
            {otpSetup ? 'Back to Password Login' : 'First time / Set Admin Password via OTP'}
          </button>
        </div>
      </section>
    </AuthLayout>
  );
}
