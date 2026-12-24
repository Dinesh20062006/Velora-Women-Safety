import React, { useEffect, useState } from 'react';
import { policeService } from '../../services/policeService';
import StatusBadge from '../../components/StatusBadge';
import LoadingSpinner from '../../components/LoadingSpinner';

export default function PoliceProfilePage() {
  const [profile, setProfile] = useState(null);
  const [stats, setStats] = useState(null);
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [contactNumber, setContactNumber] = useState('');
  const [feedback, setFeedback] = useState(null);

  useEffect(() => {
    Promise.allSettled([policeService.getProfile(), policeService.dashboard()]).then(([pRes, dRes]) => {
      if (pRes.status === 'fulfilled' && pRes.value) {
        setProfile(pRes.value);
        setFullName(pRes.value.fullName || '');
        setEmail(pRes.value.email || '');
        setContactNumber(pRes.value.contactNumber || '');
      }
      if (dRes.status === 'fulfilled') setStats(dRes.value);
    });
  }, []);

  if (!profile) return <LoadingSpinner label="Loading officer profile..." />;

  const handleSave = async (e) => {
    e.preventDefault();
    setFeedback(null);
    try {
      const updated = await policeService.updateProfile({ fullName, email, contactNumber });
      setProfile(updated);
      setFeedback({ type: 'success', text: 'Permitted contact details updated.' });
    } catch (err) {
      setFeedback({ type: 'danger', text: err.message });
    }
  };

  return (
    <div className="grid-2">
      <section className="card">
        <div className="card-header">
          <h2>Police Officer Profile</h2>
          <StatusBadge value={profile.accountStatus} />
        </div>
        <p className="muted">
          Official Police ID, designation, station, district, and account approval are controlled by Admin.
        </p>

        {feedback && <div className={`notice notice-${feedback.type}`} style={{ marginBottom: 14 }}>{feedback.text}</div>}

        <form onSubmit={handleSave}>
          <div className="form-field">
            <label>Official Police ID</label>
            <input value={profile.officialPoliceId} disabled />
          </div>
          <div className="grid-2" style={{ gap: 10 }}>
            <div className="form-field">
              <label>Designation</label>
              <input value={profile.designation} disabled />
            </div>
            <div className="form-field">
              <label>District</label>
              <input value={profile.district} disabled />
            </div>
          </div>
          <div className="form-field">
            <label>Police Station</label>
            <input value={profile.policeStation} disabled />
          </div>
          <div className="form-field">
            <label>Officer Name</label>
            <input value={fullName} onChange={(e) => setFullName(e.target.value)} required />
          </div>
          <div className="form-field">
            <label>Official Email</label>
            <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
          </div>
          <div className="form-field">
            <label>Official Contact Number</label>
            <input value={contactNumber} onChange={(e) => setContactNumber(e.target.value)} required />
          </div>
          <button type="submit" className="btn btn-primary">Save Contact Details</button>
        </form>
      </section>

      <section className="card">
        <h3>Assigned Case Statistics</h3>
        {stats && (
          <div className="kpi-grid">
            <div className="kpi-card"><span>Total Assigned</span><strong>{stats.totalAssignedIncidents}</strong></div>
            <div className="kpi-card"><span>Active Cases</span><strong>{stats.activeInvestigations}</strong></div>
            <div className="kpi-card"><span>Resolved</span><strong>{stats.resolvedIncidents}</strong></div>
            <div className="kpi-card"><span>Authorized SOS</span><strong>{stats.authorizedSosAlerts}</strong></div>
          </div>
        )}
      </section>
    </div>
  );
}
