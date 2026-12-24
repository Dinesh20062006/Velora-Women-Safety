import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import AuthLayout from '../layouts/AuthLayout';
import { authService } from '../services/authService';
import { useAuth } from '../hooks/useAuth';

export default function LoginPage() {
  const navigate = useNavigate();
  const { saveSession } = useAuth();
  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [resetMode, setResetMode] = useState(false);
  const [resetStage, setResetStage] = useState(1);
  const [otp, setOtp] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [info, setInfo] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const navigateByRole = (role) => {
    if (role === 'ADMIN') navigate('/admin/dashboard', { replace: true });
    else if (role === 'POLICE') navigate('/police/dashboard', { replace: true });
    else navigate('/user/dashboard', { replace: true });
  };

  const handlePasswordLogin = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await authService.login({ identifier, password });
      if (res?.success && res?.token) {
        saveSession(res.token, res.user);
        navigateByRole(res.user?.role);
      } else {
        setError(res?.message || 'Login failed');
      }
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleRequestResetOtp = async (e) => {
    e.preventDefault();
    setError('');
    setInfo('');
    setLoading(true);
    try {
      const res = await authService.forgotPassword(identifier);
      setInfo(res.devOtp ? `${res.message} (Dev OTP: ${res.devOtp})` : res.message);
      setResetStage(2);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleResetPassword = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await authService.resetPassword({ phone: identifier, otp, newPassword });
      if (res?.success && res?.token) {
        saveSession(res.token, res.user);
        navigateByRole(res.user?.role);
      }
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthLayout>
      <section className="auth-card">
        <h2>{resetMode ? 'Reset Password via OTP' : 'Sign In to Velora'}</h2>
        <p className="auth-subtitle">
          {resetMode
            ? 'Verify your mobile once with OTP to set a new password.'
            : 'Enter your registered mobile number or email and password.'}
        </p>

        {info && <div className="notice notice-lavender" style={{ marginBottom: 14 }}>{info}</div>}
        {error && <div className="notice notice-danger" style={{ marginBottom: 14 }}>{error}</div>}

        {!resetMode ? (
          <form onSubmit={handlePasswordLogin}>
            <div className="form-field">
              <label>Mobile Number or Email</label>
              <input value={identifier} onChange={(e) => setIdentifier(e.target.value)} placeholder="e.g. 9876543210 or name@example.com" required />
            </div>
            <div className="form-field">
              <label>Password</label>
              <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} placeholder="Enter your password" required />
            </div>
            <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={loading}>
              {loading ? 'Signing in...' : 'Login'}
            </button>
          </form>
        ) : resetStage === 1 ? (
          <form onSubmit={handleRequestResetOtp}>
            <div className="form-field">
              <label>Registered Mobile Number</label>
              <input value={identifier} onChange={(e) => setIdentifier(e.target.value)} placeholder="e.g. 9876543210" required />
            </div>
            <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={loading}>
              {loading ? 'Sending OTP...' : 'Send OTP'}
            </button>
          </form>
        ) : (
          <form onSubmit={handleResetPassword}>
            <div className="form-field">
              <label>6-Digit OTP</label>
              <input value={otp} onChange={(e) => setOtp(e.target.value)} maxLength={6} placeholder="Enter OTP" required />
            </div>
            <div className="form-field">
              <label>New Password</label>
              <input type="password" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} minLength={6} placeholder="Min 6 characters" required />
            </div>
            <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={loading}>
              {loading ? 'Updating...' : 'Set Password & Login'}
            </button>
          </form>
        )}

        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: 14, fontSize: 13 }}>
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            onClick={() => { setResetMode(!resetMode); setResetStage(1); setError(''); setInfo(''); }}
          >
            {resetMode ? 'Back to Password Login' : 'Forgot / Set Password'}
          </button>
          <span className="muted">New user? <Link to="/register">Sign Up</Link></span>
        </div>
      </section>
    </AuthLayout>
  );
}
