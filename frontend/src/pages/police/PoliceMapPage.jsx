import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { MapPin } from 'lucide-react';
import { policeService } from '../../services/policeService';
import { useGeolocation } from '../../hooks/useGeolocation';
import GoogleRouteMap from '../../components/GoogleRouteMap';
import StatusBadge from '../../components/StatusBadge';

export default function PoliceMapPage() {
  const { coords } = useGeolocation();
  const [incidents, setIncidents] = useState([]);
  const [sosAlerts, setSosAlerts] = useState([]);
  const [showSos, setShowSos] = useState(true);
  const [statusFilter, setStatusFilter] = useState('');
  const [categoryFilter, setCategoryFilter] = useState('');
  const [dateFilter, setDateFilter] = useState('');
  const [selectedMarker, setSelectedMarker] = useState(null);

  useEffect(() => {
    Promise.allSettled([
      policeService.listIncidents(),
      policeService.nearbySos(coords?.lat, coords?.lng),
    ]).then(([incRes, sosRes]) => {
      if (incRes.status === 'fulfilled') setIncidents(incRes.value || []);
      if (sosRes.status === 'fulfilled') setSosAlerts(sosRes.value || []);
    });
  }, [coords?.lat, coords?.lng]);

  const filteredIncidents = incidents
    .filter((i) => !statusFilter || i.status === statusFilter)
    .filter((i) => !categoryFilter || i.category === categoryFilter)
    .filter((i) => !dateFilter || (i.createdAt || '').startsWith(dateFilter));

  const markers = [
    ...filteredIncidents
      .filter((i) => typeof i.latitude === 'number' && typeof i.longitude === 'number')
      .map((i) => ({
        id: i.id,
        kind: 'INCIDENT',
        lat: i.latitude,
        lng: i.longitude,
        label: `${i.trackingId} (${i.category})`,
        detail: i,
      })),
    ...(showSos
      ? sosAlerts
          .filter((s) => typeof s.latitude === 'number' && typeof s.longitude === 'number')
          .map((s) => ({
            id: s.id,
            kind: 'SOS',
            lat: s.latitude,
            lng: s.longitude,
            label: `LIVE SOS (${s.status})${s.distanceKm != null ? ` • ${s.distanceKm} km` : ''}`,
            detail: s,
          }))
      : []),
  ];

  return (
    <div className="grid-2">
      <section className="card">
        <div className="card-header">
          <h2><MapPin size={20} /> Authorized Incident &amp; SOS Map</h2>
        </div>
        <p className="muted">
          Displays only incidents assigned to you and SOS alerts authorized for your unit.
        </p>

        <div className="grid-2" style={{ gap: 10, marginBottom: 14 }}>
          <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
            <option value="">All Case Statuses</option>
            <option value="ASSIGNED">Assigned Incidents</option>
            <option value="INVESTIGATION_IN_PROGRESS">Active Investigations</option>
            <option value="ACTION_TAKEN">Action Taken</option>
            <option value="RESOLVED">Resolved Cases</option>
          </select>
          <select value={categoryFilter} onChange={(e) => setCategoryFilter(e.target.value)}>
            <option value="">All Categories</option>
            <option value="STREETLIGHT">STREETLIGHT</option>
            <option value="HARASSMENT">HARASSMENT</option>
            <option value="SUSPICIOUS_ACTIVITY">SUSPICIOUS_ACTIVITY</option>
            <option value="UNSAFE_AREA">UNSAFE_AREA</option>
          </select>
          <input type="date" value={dateFilter} onChange={(e) => setDateFilter(e.target.value)} />
          <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontSize: 13 }}>
            <input type="checkbox" style={{ width: 'auto' }} checked={showSos} onChange={(e) => setShowSos(e.target.checked)} />
            Show Authorized SOS Alerts ({sosAlerts.length})
          </label>
        </div>

        <GoogleRouteMap markers={markers} onMarkerClick={setSelectedMarker} height={380} />
      </section>

      <section className="card">
        <h3>Authorized Map Markers ({markers.length})</h3>
        {markers.length === 0 ? (
          <p className="muted">No authorized map markers match the selected filters.</p>
        ) : (
          <ul className="item-list">
            {markers.map((m) => (
              <li key={`${m.kind}-${m.id}`} className="item-row">
                <div>
                  <strong>{m.label}</strong>
                  <small>GPS: {m.lat.toFixed(4)}, {m.lng.toFixed(4)}</small>
                </div>
                <div className="row-actions">
                  <StatusBadge value={m.detail?.status} />
                  <button type="button" className="btn btn-outline btn-sm" onClick={() => setSelectedMarker(m)}>
                    Inspect
                  </button>
                </div>
              </li>
            ))}
          </ul>
        )}

        {selectedMarker && (
          <div className="notice notice-lavender" style={{ marginTop: 14, flexDirection: 'column' }}>
            <strong>{selectedMarker.label}</strong>
            <span>Status: {selectedMarker.detail?.status}</span>
            {selectedMarker.kind === 'INCIDENT' ? (
              <Link to={`/police/incidents?selected=${selectedMarker.id}`} className="btn btn-primary btn-sm">
                Open Authorized Incident Details
              </Link>
            ) : (
              <Link to="/police/sos" className="btn btn-danger btn-sm">
                Open SOS Management
              </Link>
            )}
          </div>
        )}
      </section>
    </div>
  );
}
