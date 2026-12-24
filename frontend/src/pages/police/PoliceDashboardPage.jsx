import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { policeService } from '../../services/policeService';
import { useAuth } from '../../hooks/useAuth';
import { useGeolocation } from '../../hooks/useGeolocation';
import StatusBadge from '../../components/StatusBadge';
import LoadingSpinner from '../../components/LoadingSpinner';
import GoogleRouteMap from '../../components/GoogleRouteMap';

export default function PoliceDashboardPage() {
  const { user } = useAuth();
  const { coords } = useGeolocation();
  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const [feedback, setFeedback] = useState('');

  const loadDashboard = useCallback(() => {
    policeService
      .dashboard(coords?.lat, coords?.lng)
      .then(setData)
      .catch((err) => setError(err.message));
  }, [coords?.lat, coords?.lng]);

  useEffect(() => {
    loadDashboard();
  }, [loadDashboard]);

  if (error) return <div className="notice notice-danger">{error}</div>;
  if (!data) return <LoadingSpinner label="Loading Police Operations Overview..." />;

  const nearbyList = data.nearbySosAlerts || [];
  const markers = [
    ...(data.recentCases || [])
      .filter((i) => typeof i.latitude === 'number' && typeof i.longitude === 'number')
      .map((i) => ({ kind: 'INCIDENT', lat: i.latitude, lng: i.longitude, label: `${i.trackingId}: ${i.title}` })),
    ...nearbyList
      .filter((s) => typeof s.latitude === 'number' && typeof s.longitude === 'number')
      .map((s) => ({
        kind: 'SOS',
        lat: s.latitude,
        lng: s.longitude,
        label: `LIVE SOS (${s.status})${s.distanceKm != null ? ` • ${s.distanceKm} km away` : ''}`,
      })),
  ];

  const handleClaim = async (id) => {
    try {
      await policeService.claimSos(id, 'Claimed from Police Dashboard');
      setFeedback('Nearby SOS claimed and acknowledged.');
      loadDashboard();
    } catch (err) {
      setError(err.message);
    }
  };

  return (
    <>
      <section className="police-hero">
        <div>
          <h2>Officer Dashboard — {user?.fullName || 'Police Officer'}</h2>
          <p>
            Badge: <strong>{user?.officialPoliceId}</strong> • Live nearby SOS alerts, incoming citizen reports, and assigned cases.
          </p>
        </div>
        <div className="row-actions">
          <Link to="/police/sos" className="btn btn-danger btn-sm">Live SOS ({data.nearbySosCount ?? nearbyList.length})</Link>
          <Link to="/police/incidents" className="btn btn-secondary btn-sm">Incident Reports</Link>
        </div>
      </section>

      {feedback && <div className="notice notice-success">{feedback}</div>}

      <div className="kpi-grid">
        <div className="kpi-card"><span>Assigned / New Incidents</span><strong>{data.totalAssignedIncidents}</strong></div>
        <div className="kpi-card"><span>Awaiting Review</span><strong>{data.awaitingReview}</strong></div>
        <div className="kpi-card"><span>Active Investigations</span><strong>{data.activeInvestigations}</strong></div>
        <div className="kpi-card"><span>Resolved Incidents</span><strong>{data.resolvedIncidents}</strong></div>
        <div className="kpi-card"><span>Live Nearby SOS</span><strong style={{ color: '#dc2626' }}>{data.nearbySosCount ?? nearbyList.length}</strong></div>
        <div className="kpi-card"><span>My Assigned SOS</span><strong>{data.authorizedSosAlerts}</strong></div>
      </div>

      {nearbyList.length > 0 && (
        <section className="card" style={{ borderLeft: '4px solid #dc2626' }}>
          <div className="card-header">
            <h3>Live Nearby &amp; Active SOS Locations ({nearbyList.length})</h3>
            <Link to="/police/sos" className="btn btn-danger btn-sm">Open SOS Console</Link>
          </div>
          <ul className="item-list">
            {nearbyList.map((s) => (
              <li key={s.id} className="item-row">
                <div>
                  <strong>SOS #{s.id.slice(0, 8)} • GPS: {s.latitude?.toFixed(4)}, {s.longitude?.toFixed(4)}</strong>
                  <small>
                    {s.distanceKm != null ? `${s.distanceKm} km from you • ` : ''}
                    {s.assignedOfficialPoliceId ? `Assigned: ${s.assignedOfficialPoliceId}` : 'Unassigned — Live Incoming Alert'}
                    {' • '}{new Date(s.createdAt).toLocaleString()}
                  </small>
                </div>
                <div className="row-actions">
                  <StatusBadge value={s.status} />
                  {!s.assignedOfficerId && (
                    <button type="button" className="btn btn-danger btn-sm" onClick={() => handleClaim(s.id)}>
                      Claim &amp; Acknowledge
                    </button>
                  )}
                </div>
              </li>
            ))}
          </ul>
        </section>
      )}

      <div className="grid-2">
        <section className="card">
          <div className="card-header">
            <h3>Recent Cases &amp; New Reports</h3>
            <Link to="/police/incidents" className="btn btn-outline btn-sm">View All</Link>
          </div>
          {!data.recentCases?.length ? (
            <p className="muted">No cases or incoming reports currently queued.</p>
          ) : (
            <div className="data-table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Tracking ID</th>
                    <th>Title</th>
                    <th>Priority</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {data.recentCases.map((inc) => (
                    <tr key={inc.id}>
                      <td><Link to={`/police/incidents?selected=${inc.id}`}><strong>{inc.trackingId}</strong></Link></td>
                      <td>{inc.title}</td>
                      <td><StatusBadge value={inc.severity} /></td>
                      <td><StatusBadge value={inc.status} /></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>

        <section className="card">
          <div className="card-header">
            <h3>Incident, Zone &amp; Nearby SOS Map</h3>
            <Link to="/police/map" className="btn btn-outline btn-sm">Full Map</Link>
          </div>
          <GoogleRouteMap userLocation={coords} markers={markers} height={280} />
        </section>
      </div>
    </>
  );
}
