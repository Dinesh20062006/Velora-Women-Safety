import React, { useEffect, useState } from 'react';
import { useAuth } from '../hooks/useAuth';
import { userService } from '../services/userService';

export default function ProfilePage() {
  const { user, token, saveSession } = useAuth();
  const [fullName, setFullName] = useState(user?.fullName || '');
  const [email, setEmail] = useState(user?.email || '');
  const [status, setStatus] = useState(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!user?.phone) return;
    userService
      .getProfile(user.phone)
      .then((prof) => {
        setFullName(prof.fullName || '');
        setEmail(prof.email || '');
      })
      .catch(() => {});
  }, [user?.phone]);

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    setStatus(null);
    try {
      const updated = await userService.updateProfile(user.phone, { fullName, email });
      saveSession(token, { ...user, ...updated });
      setStatus({ type: 'success', text: 'Profile updated successfully.' });
    } catch (err) {
      setStatus({ type: 'danger', text: err.message });
    } finally {
      setSaving(false);
    }
  };

  return (
    <section className="card" style={{ maxWidth: 640 }}>
      <h2>User Profile</h2>
      <p className="muted">Update your personal contact details.</p>

      {status && <div className={`notice notice-${status.type}`} style={{ marginBottom: 14 }}>{status.text}</div>}

      <form onSubmit={handleSave}>
        <div className="form-field">
          <label>Mobile Number</label>
          <input value={user?.phone || ''} disabled />
        </div>
        <div className="form-field">
          <label>Role</label>
          <input value={user?.role || 'USER'} disabled />
        </div>
        <div className="form-field">
          <label>Full Name</label>
          <input value={fullName} onChange={(e) => setFullName(e.target.value)} required />
        </div>
        <div className="form-field">
          <label>Email</label>
          <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} />
        </div>
        <button type="submit" className="btn btn-primary" disabled={saving}>
          {saving ? 'Saving...' : 'Save Profile'}
        </button>
      </form>
    </section>
  );
}
