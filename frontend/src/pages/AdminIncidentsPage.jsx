import React, { useCallback, useEffect, useState } from 'react';
import { adminService } from '../services/adminService';
import StatusBadge from '../components/StatusBadge';
import GoogleRouteMap from '../components/GoogleRouteMap';

const STATUSES = [
  'SUBMITTED',
  'UNDER_REVIEW',
  'ASSIGNED',
  'INVESTIGATION_IN_PROGRESS',
  'ACTION_TAKEN',
  'RESOLVED',
  'CLOSED',
  'REJECTED',
];

const ZONES = ['', 'RED', 'YELLOW', 'GREEN'];

export default function AdminIncidentsPage() {
  const [incidents, setIncidents] = useState([]);
  const [notesById, setNotesById] = useState({});
  const [zoneNotesById, setZoneNotesById] = useState({});
  const [feedback, setFeedback] = useState(null);

  const load = useCallback(() => {
    adminService
      .incidents()
      .then((res) => setIncidents(res || []))
      .catch((err) => setFeedback({ type: 'danger', text: err.message }));
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const markedZones = incidents.filter(
    (i) => ['RED', 'YELLOW', 'GREEN'].includes(i.zone) && typeof i.latitude === 'number' && typeof i.longitude === 'number'
  );

  return (
    <>
      <section className="card">
        <h2>Incident Management &amp; Safety Zone Classification ({incidents.length})</h2>
        <p className="muted">
          Complaints accepted by Police appear marked below. Classify each location as a <strong>RED</strong>, <strong>YELLOW</strong>, or <strong>GREEN</strong> zone so all users see live safety zones on the map.
        </p>
        {feedback && <div className={`notice notice-${feedback.type}`} style={{ marginBottom: 14 }}>{feedback.text}</div>}

        <div className="data-table-wrap">
          <table>
            <thead>
              <tr>
                <th>Tracking ID</th>
                <th>Title &amp; Police Review</th>
                <th>Location</th>
                <th>Status</th>
                <th>Safety Zone (Red / Yellow / Green)</th>
                <th>Update Status</th>
              </tr>
            </thead>
            <tbody>
              {incidents.map((inc) => (
                <tr key={inc.id}>
                  <td><strong>{inc.trackingId}</strong></td>
                  <td>
                    <div>{inc.title}</div>
                    <small className="muted">{inc.category} • {inc.severity} • Reporter: {inc.reporterPhone || '—'}</small>
                    <div style={{ marginTop: 4 }}>
                      <span className={`badge ${inc.policeAccepted ? 'badge-approved' : 'badge-pending_approval'}`}>
                        {inc.policeAccepted ? `Police Accepted (${inc.assignedOfficialPoliceId || 'Verified'})` : 'Awaiting Police Accept'}
                      </span>
                    </div>
                  </td>
                  <td>
                    <div>{inc.location}</div>
                    {inc.latitude && <small className="muted">{inc.latitude.toFixed(4)}, {inc.longitude.toFixed(4)}</small>}
                  </td>
                  <td><StatusBadge value={inc.status} /></td>
                  <td>
                    <div style={{ display: 'flex', flexDirection: 'column', gap: 6, minWidth: 185 }}>
                      <select
                        value={inc.zone || ''}
                        onChange={async (e) => {
                          const z = e.target.value || 'NONE';
                          await adminService.markIncidentZone(inc.id, z, zoneNotesById[inc.id] ?? inc.zoneNotes ?? '');
                          setFeedback({ type: 'success', text: `${inc.trackingId} marked as ${z === 'NONE' ? 'Unmarked' : z + ' ZONE'}.` });
                          load();
                        }}
                      >
                        <option value="">Not Marked</option>
                        <option value="RED">RED ZONE (High Risk)</option>
                        <option value="YELLOW">YELLOW ZONE (Caution)</option>
                        <option value="GREEN">GREEN ZONE (Safe)</option>
                      </select>
                      <input
                        placeholder="Zone remark..."
                        value={zoneNotesById[inc.id] ?? inc.zoneNotes ?? ''}
                        onChange={(e) => setZoneNotesById({ ...zoneNotesById, [inc.id]: e.target.value })}
                      />
                    </div>
                  </td>
                  <td>
                    <div style={{ display: 'flex', flexDirection: 'column', gap: 6, minWidth: 165 }}>
                      <select
                        value={inc.status}
                        onChange={async (e) => {
                          await adminService.updateIncidentStatus(inc.id, e.target.value, notesById[inc.id] || '');
                          load();
                        }}
                      >
                        {STATUSES.map((s) => (
                          <option key={s} value={s}>{s}</option>
                        ))}
                      </select>
                      <input
                        placeholder="Admin note..."
                        value={notesById[inc.id] ?? inc.adminNotes ?? ''}
                        onChange={(e) => setNotesById({ ...notesById, [inc.id]: e.target.value })}
                      />
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      <section className="card">
        <h3>Safety Zones Map Overview ({markedZones.length} Marked Zones)</h3>
        <GoogleRouteMap zones={markedZones} height={340} />
      </section>
    </>
  );
}
