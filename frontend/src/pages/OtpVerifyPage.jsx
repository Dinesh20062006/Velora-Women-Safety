import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import AuthLayout from '../layouts/AuthLayout';
import { authService } from '../services/authService';
import { useAuth } from '../hooks/useAuth';

export default function OtpVerifyPage() {
  const navigate = useNavigate();
  const { pendingAuth, setPendingOtp, saveSession } = useAuth();
  const [phone, setPhone] = useState(pendingAuth?.phone || '');
  const [otp, setOtp] = useState('');
  const [error, setError] = useState('');
  const [verifying, setVerifying] = useState(false);
  const [resending, setResending] = useState(false);

  const handleVerify = async (e) => {
    e.preventDefault();
    setError('');
    setVerifying(true);
    try {
      const res = await authService.verifyOtp(phone, otp);
      if (res?.success && res?.token) {
        saveSession(res.token, res.user);
        if (res.user?.role === 'ADMIN') {
          navigate('/admin/dashboard', { replace: true });
        } else if (res.user?.role === 'POLICE') {
          navigate('/police/dashboard', { replace: true });
        } else {
          navigate('/user/dashboard', { replace: true });
        }
      } else {
        setError(res?.message || 'Verification failed');
      }
    } catch (err) {
      setError(err.message);
    } finally {
      setVerifying(false);
    }
  };

  const handleResend = async () => {
    if (!phone.trim()) {
      setError('Enter your mobile number first');
      return;
    }
    setError('');
    setResending(true);
    try {
      const res = await authService.sendOtp(phone);
      setPhone(res.phone || phone);
      setPendingOtp({
        phone: res.phone || phone,
        mode: res.mode,
        smsDelivery: res.smsDelivery,
        devOtp: res.devOtp || '',
        message: res.message,
        target: pendingAuth?.target || '/user/dashboard',
      });
    } catch (err) {
      setError(err.message);
    } finally {
      setResending(false);
    }
  };

  return (
    <AuthLayout>
      <section className="auth-card">
        <h2>Verify OTP</h2>
        <p className="auth-subtitle">Enter the 6-digit code sent to your mobile number.</p>

        {pendingAuth?.message && (
          <div
            className={`notice ${pendingAuth.smsDelivery ? 'notice-success' : 'notice-warning'}`}
            style={{ marginBottom: 14 }}
          >
            <div>
              <strong>{pendingAuth.mode}:</strong> {pendingAuth.message}
              {pendingAuth.devOtp && (
                <div style={{ marginTop: 6 }}>
                  Development OTP: <code>{pendingAuth.devOtp}</code>
                </div>
              )}
            </div>
          </div>
        )}

        {error && <div className="notice notice-danger" style={{ marginBottom: 14 }}>{error}</div>}

        <form onSubmit={handleVerify}>
          <div className="form-field">
            <label>Mobile Number</label>
            <input value={phone} onChange={(e) => setPhone(e.target.value)} required />
          </div>
          <div className="form-field">
            <label>6-Digit OTP</label>
            <input
              value={otp}
              onChange={(e) => setOtp(e.target.value)}
              placeholder="Enter 6-digit OTP"
              maxLength={6}
              required
            />
          </div>
          <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={verifying}>
            {verifying ? 'Verifying...' : 'Verify & Continue'}
          </button>
        </form>

        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: 14 }}>
          <button type="button" className="btn btn-secondary" onClick={handleResend} disabled={resending}>
            {resending ? 'Sending...' : 'Resend OTP'}
          </button>
          <Link to="/login" className="muted">Change Number</Link>
        </div>
      </section>
    </AuthLayout>
  );
}
