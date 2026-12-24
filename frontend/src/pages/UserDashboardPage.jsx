import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ShieldAlert, Route as RouteIcon, FilePlus2, MessageSquare, Bell, Users } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';
import { useGeolocation } from '../hooks/useGeolocation';
import { incidentService } from '../services/incidentService';
import { sosService } from '../services/sosService';
import { notificationService } from '../services/notificationService';
import { userService } from '../services/userService';
import SosCountdownModal from '../components/SosCountdownModal';
import StatusBadge from '../components/StatusBadge';

export default function UserDashboardPage() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const { capture } = useGeolocation();
  const [incidents, setIncidents] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [contacts, setContacts] = useState([]);
  const [sosOpen, setSosOpen] = useState(false);
  const [feedback, setFeedback] = useState(null);

  useEffect(() => {
    if (!user?.phone) return;
    Promise.allSettled([
      incidentService.list({ phone: user.phone }),
      notificationService.list(user.phone),
      userService.getContacts(user.phone),
    ]).then(([incRes, notifRes, contRes]) => {
      if (incRes.status === 'fulfilled') setIncidents(incRes.value || []);
      if (notifRes.status === 'fulfilled') setNotifications(notifRes.value || []);
      if (contRes.status === 'fulfilled') setContacts(contRes.value || []);
    });
  }, [user?.phone]);

  const handleConfirmSos = async () => {
    setSosOpen(false);
    const gps = await capture();
    try {
      const res = await sosService.trigger({
        phone: user?.phone,
        latitude: gps.lat,
        longitude: gps.lng,
        notes: 'Quick SOS triggered from dashboard',
      });
      setFeedback({
        type: 'warn',
        text: `SOS recorded (ID: ${res.id}). Mode: ${res.dispatchMode}. Contacts notified: ${res.notifiedContactsCount}. Always call local emergency services (112/911) in immediate danger.`,
      });
    } catch (err) {
      setFeedback({ type: 'danger', text: err.message });
    }
  };

  return (
    <>
      <section className="sos-hero">
        <div>
          <h2>Welcome back, {user?.fullName || 'Velora User'}</h2>
          <p>
            Need immediate help? Trigger an SOS alert with your GPS coordinates to notify your {contacts.length} emergency contact(s).
          </p>
        </div>
        <div className="row-actions">
          <button type="button" className="btn btn-sos-xl" onClick={() => setSosOpen(true)}>
            <ShieldAlert size={20} /> EMERGENCY SOS
          </button>
          <Link to="/sos" className="btn btn-secondary">SOS History</Link>
        </div>
      </section>

      {feedback && (
        <div className={`notice notice-${feedback.type}`}>{feedback.text}</div>
      )}

      <div className="kpi-grid">
        <div className="kpi-card">
          <span>My Incidents</span>
          <strong>{incidents.length}</strong>
        </div>
        <div className="kpi-card">
          <span>Emergency Contacts</span>
          <strong>{contacts.length}</strong>
        </div>
        <div className="kpi-card">
          <span>Unread Notifications</span>
          <strong>{notifications.filter((n) => !n.readFlag).length}</strong>
        </div>
        <div className="kpi-card">
          <span>Account Role</span>
          <strong style={{ fontSize: 20 }}>{user?.role || 'USER'}</strong>
        </div>
      </div>

      <div className="grid-3">
        <div className="card">
          <RouteIcon size={22} color="#5b21b6" />
          <h3>Safe Route Finder</h3>
          <p className="muted">Compare alternative routes with Google Maps and ML risk scoring.</p>
          <button type="button" className="btn btn-primary btn-sm" onClick={() => navigate('/routes')}>Find Safe Route</button>
        </div>
        <div className="card">
          <FilePlus2 size={22} color="#5b21b6" />
          <h3>Report Incident</h3>
          <p className="muted">Report dark streets, harassment, or unsafe spots with tracking IDs.</p>
          <button type="button" className="btn btn-primary btn-sm" onClick={() => navigate('/incidents/new')}>Report Issue</button>
        </div>
        <div className="card">
          <MessageSquare size={22} color="#5b21b6" />
          <h3>AI Safety Assistant</h3>
          <p className="muted">Ask preparedness and safety guidance questions anytime.</p>
          <button type="button" className="btn btn-primary btn-sm" onClick={() => navigate('/chatbot')}>Open Chatbot</button>
        </div>
      </div>

      <div className="grid-2">
        <section className="card">
          <div className="card-header">
            <h3>My Recent Incidents</h3>
            <Link to="/incidents" className="btn btn-outline btn-sm">View All</Link>
          </div>
          {incidents.length === 0 ? (
            <p className="muted">No incidents submitted yet.</p>
          ) : (
            <ul className="item-list">
              {incidents.slice(0, 4).map((inc) => (
                <li key={inc.id} className="item-row">
                  <div>
                    <Link to={`/incidents/${inc.id}`}><strong>{inc.title}</strong></Link>
                    <small>{inc.trackingId} • {inc.location}</small>
                  </div>
                  <StatusBadge value={inc.status} />
                </li>
              ))}
            </ul>
          )}
        </section>

        <section className="card">
          <div className="card-header">
            <h3><Bell size={16} /> Recent Notifications</h3>
            <Link to="/notifications" className="btn btn-outline btn-sm">All Alerts</Link>
          </div>
          {notifications.length === 0 ? (
            <p className="muted">No notifications yet.</p>
          ) : (
            <ul className="item-list">
              {notifications.slice(0, 4).map((n) => (
                <li key={n.id} className="item-row">
                  <div>
                    <strong>{n.title || n.type}</strong>
                    <small>{n.message}</small>
                  </div>
                  <StatusBadge value={n.deliveryStatus} />
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>

      <section className="card">
        <div className="card-header">
          <h3><Users size={16} /> Emergency Contacts Summary</h3>
          <Link to="/contacts" className="btn btn-outline btn-sm">Manage Contacts</Link>
        </div>
        {contacts.length === 0 ? (
          <p className="muted">Add trusted contacts so SOS alerts can notify them automatically.</p>
        ) : (
          <div className="row-actions">
            {contacts.map((c) => (
              <span key={c.id} className="badge badge-purple">{c.name} ({c.relationship}) — {c.phone}</span>
            ))}
          </div>
        )}
      </section>

      <SosCountdownModal open={sosOpen} onCancel={() => setSosOpen(false)} onConfirm={handleConfirmSos} />
    </>
  );
}
