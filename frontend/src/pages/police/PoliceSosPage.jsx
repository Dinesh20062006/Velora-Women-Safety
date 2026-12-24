import React, { useCallback, useEffect, useState } from 'react';
import { CheckCircle2, MapPin, ShieldAlert } from 'lucide-react';
import { policeService } from '../../services/policeService';
import { useGeolocation } from '../../hooks/useGeolocation';
import StatusBadge from '../../components/StatusBadge';
import GoogleRouteMap from '../../components/GoogleRouteMap';

const POLICE_SOS_STATUSES = ['ACKNOWLEDGED', 'OFFICER_ASSIGNED', 'RESPONDING', 'RESOLVED', 'CLOSED'];

export default function PoliceSosPage() {
  const { coords } = useGeolocation();
  const [sosList, setSosList] = useState([]);
  const [nearbySos, setNearbySos] = useState([]);
  const [selected, setSelected] = useState(null);
  const [responses, setResponses] = useState([]);
  const [nextStatus, setNextStatus] = useState('RESPONDING');
  const [notes, setNotes] = useState('');
  const [feedback, setFeedback] = useState(null);

  const loadList = useCallback(() => {
    Promise.allSettled([
      policeService.listSos(),
      policeService.nearbySos(coords?.lat, coords?.lng),
    ]).then(([authRes, nearRes]) => {
      if (authRes.status === 'fulfilled') setSosList(authRes.value || []);
      if (nearRes.status === 'fulfilled') setNearbySos(nearRes.value || []);
    });
  }, [coords?.lat, coords?.lng]);

  useEffect(() => {
    loadList();
  }, [loadList]);

  const openDetails = async (id) => {
    try {
      const res = await policeService.getSos(id);
      setSelected(res.sos);
      setResponses(res.responses || []);
      setNextStatus(res.sos?.status === 'NEW' || res.sos?.status === 'OFFICER_ASSIGNED' ? 'ACKNOWLEDGED' : res.sos?.status);
    } catch (err) {
      setFeedback({ type: 'danger', text: err.message });
    }
  };

  const handleClaimNearby = async (id) => {
    try {
      await policeService.claimSos(id, notes || 'Nearby SOS claimed & acknowledged');
      setFeedback({ type: 'success', text: 'Nearby SOS claimed, assigned to you, and user notified.' });
      setNotes('');
      loadList();
      openDetails(id);
    } catch (err) {
      setFeedback({ type: 'danger', text: err.message });
    }
  };

  const handleAcknowledge = async () => {
    if (!selected) return;
    try {
      await policeService.acknowledgeSos(selected.id, notes || 'SOS acknowledged by officer');
      setFeedback({ type: 'success', text: 'SOS alert acknowledged and user notified.' });
      setNotes('');
      loadList();
      openDetails(selected.id);
    } catch (err) {
      setFeedback({ type: 'danger', text: err.message });
    }
  };

  const handleUpdateStatus = async (e) => {
    e.preventDefault();
    if (!selected) return;
    try {
      await policeService.updateSosStatus(selected.id, nextStatus, notes);
      setFeedback({ type: 'success', text: `SOS updated to ${nextStatus} and user notified.` });
      setNotes('');
      loadList();
      openDetails(selected.id);
    } catch (err) {
      setFeedback({ type: 'danger', text: err.message });
    }
  };

  const unassignedNearby = nearbySos.filter((s) => !s.assignedOfficerId);

  return (
    <>
      <div className="notice notice-lavender">
        <ShieldAlert size={16} />
        <span>
          Displays <strong>Live Nearby SOS Alerts</strong> triggered by users as well as SOS alerts directly assigned to your officer account.
        </span>
      </div>

      {feedback && <div className={`notice notice-${feedback.type}`}>{feedback.text}</div>}

      {unassignedNearby.length > 0 && (
        <section className="card" style={{ borderLeft: '4px solid #dc2626' }}>
          <h3>Live Nearby Incoming SOS Locations ({unassignedNearby.length})</h3>
          <ul className="item-list">
            {unassignedNearby.map((s) => (
              <li key={s.id} className="item-row">
                <div>
                  <strong>SOS #{s.id.slice(0, 8)} • GPS: {s.latitude?.toFixed(5)}, {s.longitude?.toFixed(5)}</strong>
                  <small>
                    {s.distanceKm != null ? `${s.distanceKm} km away • ` : ''}
                    {new Date(s.createdAt).toLocaleString()}
                  </small>
                </div>
                <div className="row-actions">
                  <StatusBadge value={s.status} />
                  <button type="button" className="btn btn-danger btn-sm" onClick={() => handleClaimNearby(s.id)}>
                    <CheckCircle2 size={14} /> Claim &amp; Acknowledge
                  </button>
                </div>
              </li>
            ))}
          </ul>
        </section>
      )}

      <div className="grid-2">
        <section className="card">
          <h3>My Assigned / Claimed SOS ({sosList.length})</h3>
          {sosList.length === 0 ? (
            <p className="muted">No SOS alerts claimed or assigned to you yet.</p>
          ) : (
            <ul className="item-list">
              {sosList.map((s) => (
                <li key={s.id} className="item-row">
                  <div>
                    <strong>{s.phone}</strong>
                    <small>ID: {s.id}</small>
                    <small>
                      GPS: {s.latitude?.toFixed(5)}, {s.longitude?.toFixed(5)} • {new Date(s.createdAt).toLocaleString()}
                    </small>
                    <small>Dispatch: {s.dispatchMode}</small>
                  </div>
                  <div className="row-actions">
                    <StatusBadge value={s.status} />
                    <button type="button" className="btn btn-primary btn-sm" onClick={() => openDetails(s.id)}>
                      <MapPin size={14} /> View &amp; Respond
                    </button>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </section>

        <section className="card">
          <h3>SOS Details &amp; Response</h3>
          {!selected ? (
            <p className="muted">Claim a nearby SOS alert or select an assigned SOS to view details and record response notes.</p>
          ) : (
            <>
              <div className="row-actions" style={{ justifyContent: 'space-between', marginBottom: 10 }}>
                <strong>Caller: {selected.phone}</strong>
                <StatusBadge value={selected.status} />
              </div>
              <p className="muted">
                <strong>SOS ID:</strong> {selected.id}<br />
                <strong>Assigned Officer:</strong> {selected.assignedOfficerName} ({selected.assignedOfficialPoliceId})<br />
                <strong>Dispatch Status:</strong> {selected.dispatchMode}<br />
                <strong>Notes:</strong> {selected.notes}
              </p>

              <GoogleRouteMap
                center={{ lat: selected.latitude, lng: selected.longitude }}
                markers={[{ kind: 'SOS', lat: selected.latitude, lng: selected.longitude, label: `SOS: ${selected.phone}` }]}
                height={220}
              />

              <form onSubmit={handleUpdateStatus} style={{ marginTop: 14 }}>
                <div className="form-field">
                  <label>Response Notes / Outcome</label>
                  <textarea
                    value={notes}
                    onChange={(e) => setNotes(e.target.value)}
                    placeholder="Enter dispatch details, arrival confirmation, or outcome..."
                  />
                </div>
                <div className="row-actions">
                  <button type="button" className="btn btn-secondary btn-sm" onClick={handleAcknowledge}>
                    <CheckCircle2 size={14} /> Acknowledge Alert
                  </button>
                  <select value={nextStatus} onChange={(e) => setNextStatus(e.target.value)} style={{ width: 170 }}>
                    {POLICE_SOS_STATUSES.map((st) => (
                      <option key={st} value={st}>{st}</option>
                    ))}
                  </select>
                  <button type="submit" className="btn btn-primary btn-sm">Update Status</button>
                </div>
              </form>

              {responses.length > 0 && (
                <>
                  <h4 style={{ marginTop: 16 }}>Response Audit Log</h4>
                  <ul className="item-list">
                    {responses.map((r) => (
                      <li key={r.id} className="item-row">
                        <div>
                          <strong>{r.responseStatus}</strong>
                          <small>{r.responseNotes || 'No notes'} • {new Date(r.updatedAt).toLocaleString()}</small>
                        </div>
                      </li>
                    ))}
                  </ul>
                </>
              )}
            </>
          )}
        </section>
      </div>
    </>
  );
}
