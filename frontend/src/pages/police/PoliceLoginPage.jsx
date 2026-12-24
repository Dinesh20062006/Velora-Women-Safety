import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Shield, KeyRound } from 'lucide-react';
import AuthLayout from '../../layouts/AuthLayout';
import { authService } from '../../services/authService';
import { useAuth } from '../../hooks/useAuth';

export default function PoliceLoginPage() {
  const navigate = useNavigate();
  const { saveSession } = useAuth();

  const [officialPoliceId, setOfficialPoliceId] = useState('');
  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [info, setInfo] = useState('');
  const [loading, setLoading] = useState(false);

  const [forgotMode, setForgotMode] = useState(false);
  const [resetCode, setResetCode] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [resetRequested, setResetRequested] = useState(false);

  const handleLogin = async (e) => {
    e.preventDefault();
    setError('');
    setInfo('');
    setLoading(true);
    try {
      const res = await authService.policeLogin({ officialPoliceId, identifier, password });
      if (res?.success && res?.token) {
        saveSession(res.token, res.user);
        navigate('/police/dashboard', { replace: true });
      }
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleRequestReset = async (e) => {
    e.preventDefault();
    setError('');
    setInfo('');
    try {
      const res = await authService.policeForgotPassword({ officialPoliceId, identifier });
      setResetRequested(true);
      setInfo(
        res.devResetCode
          ? `${res.message} (Development Reset Code: ${res.devResetCode})`
          : res.message
      );
    } catch (err) {
      setError(err.message);
    }
  };

  const handleResetPassword = async (e) => {
    e.preventDefault();
    setError('');
    setInfo('');
    try {
      const res = await authService.policeResetPassword({
        officialPoliceId,
        identifier,
        resetCode,
        newPassword,
      });
      setInfo(res.message);
      setForgotMode(false);
      setResetRequested(false);
    } catch (err) {
      setError(err.message);
    }
  };

  return (
    <AuthLayout theme="police">
      <section className="auth-card" style={{ borderTop: '4px solid #1e3a8a' }}>
        <div className="row-actions" style={{ marginBottom: 8 }}>
          <Shield size={24} color="#1e3a8a" />
          <h2 style={{ margin: 0, color: '#0f172a' }}>Police Officer Login</h2>
        </div>
        <p className="auth-subtitle">
          Restricted to Admin-approved police accounts. Public police registration is disabled.
        </p>

        {error && <div className="notice notice-danger" style={{ marginBottom: 14 }}>{error}</div>}
        {info && <div className="notice notice-lavender" style={{ marginBottom: 14 }}>{info}</div>}

        {!forgotMode ? (
          <form onSubmit={handleLogin}>
            <div className="form-field">
              <label>Official Police ID</label>
              <input
                value={officialPoliceId}
                onChange={(e) => setOfficialPoliceId(e.target.value)}
                placeholder="e.g., TN-POL-101"
                required
              />
            </div>
            <div className="form-field">
              <label>Registered Email or Mobile Number</label>
              <input
                value={identifier}
                onChange={(e) => setIdentifier(e.target.value)}
                placeholder="officer@police.gov or +919777766666"
                required
              />
            </div>
            <div className="form-field">
              <label>Password</label>
              <input
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="Enter your password"
                required
              />
            </div>
            <button
              type="submit"
              className="btn btn-primary"
              style={{ width: '100%', background: '#1e3a8a' }}
              disabled={loading}
            >
              {loading ? 'Authenticating...' : 'Sign In to Police Dashboard'}
            </button>
            <div style={{ marginTop: 14, textAlign: 'center' }}>
              <button
                type="button"
                className="btn btn-outline btn-sm"
                onClick={() => {
                  setForgotMode(true);
                  setError('');
                }}
              >
                <KeyRound size={14} /> Forgot Password?
              </button>
            </div>
          </form>
        ) : (
          <form onSubmit={resetRequested ? handleResetPassword : handleRequestReset}>
            <div className="form-field">
              <label>Official Police ID</label>
              <input value={officialPoliceId} onChange={(e) => setOfficialPoliceId(e.target.value)} required />
            </div>
            <div className="form-field">
              <label>Registered Email or Mobile</label>
              <input value={identifier} onChange={(e) => setIdentifier(e.target.value)} required />
            </div>
            {resetRequested && (
              <>
                <div className="form-field">
                  <label>Reset Code</label>
                  <input value={resetCode} onChange={(e) => setResetCode(e.target.value)} required />
                </div>
                <div className="form-field">
                  <label>New Password</label>
                  <input type="password" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} required />
                </div>
              </>
            )}
            <div className="row-actions">
              <button type="submit" className="btn btn-primary" style={{ background: '#1e3a8a', flex: 1 }}>
                {resetRequested ? 'Reset Password' : 'Request Reset Code'}
              </button>
              <button type="button" className="btn btn-outline" onClick={() => setForgotMode(false)}>
                Back
              </button>
            </div>
          </form>
        )}
      </section>
    </AuthLayout>
  );
}
