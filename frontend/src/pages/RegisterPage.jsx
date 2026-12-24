import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import AuthLayout from '../layouts/AuthLayout';
import { authService } from '../services/authService';
import { useAuth } from '../hooks/useAuth';

export default function RegisterPage() {
  const navigate = useNavigate();
  const { setPendingOtp } = useAuth();
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [phone, setPhone] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (password.length < 6) {
      setError('Password must be at least 6 characters.');
      return;
    }
    if (password !== confirmPassword) {
      setError('Password and Confirm Password do not match.');
      return;
    }
    setSubmitting(true);
    try {
      const res = await authService.register({ fullName, email, phone, password, confirmPassword });
      setPendingOtp({
        phone: res.phone || phone,
        mode: res.mode,
        smsDelivery: Boolean(res.smsDelivery),
        devOtp: res.devOtp || '',
        message: res.message,
        target: '/user/dashboard',
      });
      navigate('/verify-otp');
    } catch (err) {
      setError(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <AuthLayout>
      <section className="auth-card">
        <h2>Create Account</h2>
        <p className="auth-subtitle">Join Velora and stay safe everywhere. OTP verification is only required once during registration.</p>

        {error && <div className="notice notice-danger" style={{ marginBottom: 14 }}>{error}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-field">
            <label>Full Name</label>
            <input value={fullName} onChange={(e) => setFullName(e.target.value)} placeholder="Full Name" required />
          </div>
          <div className="form-field">
            <label>Email Address (Optional)</label>
            <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="Email Address (Optional)" />
          </div>
          <div className="form-field">
            <label>Mobile / Phone Number</label>
            <input value={phone} onChange={(e) => setPhone(e.target.value)} placeholder="Mobile / Phone Number (e.g. 9876543210)" required />
          </div>
          <div className="form-field">
            <label>Password</label>
            <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} placeholder="Password (min 6 characters)" minLength={6} required />
          </div>
          <div className="form-field">
            <label>Confirm Password</label>
            <input type="password" value={confirmPassword} onChange={(e) => setConfirmPassword(e.target.value)} placeholder="Confirm Password" minLength={6} required />
          </div>
          <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={submitting}>
            {submitting ? 'Sending OTP...' : 'Sign Up'}
          </button>
        </form>

        <p className="muted" style={{ marginTop: 16, textAlign: 'center' }}>
          Already have an account? <Link to="/login">Login</Link>
        </p>
      </section>
    </AuthLayout>
  );
}
