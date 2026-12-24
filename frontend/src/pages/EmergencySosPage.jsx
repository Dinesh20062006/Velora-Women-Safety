import React, { useCallback, useEffect, useState } from 'react';
import { ShieldAlert, Navigation, CheckCircle2, XCircle } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';
import { useGeolocation } from '../hooks/useGeolocation';
import { sosService } from '../services/sosService';
import SosCountdownModal from '../components/SosCountdownModal';
import StatusBadge from '../components/StatusBadge';
import GoogleRouteMap from '../components/GoogleRouteMap';

export default function EmergencySosPage() {
  const { user } = useAuth();
  const { coords, setCoords, capture, capturing } = useGeolocation();
  const [notes, setNotes] = useState('Emergency assistance requested');
  const [history, setHistory] = useState([]);
  const [countdownOpen, setCountdownOpen] = useState(false);
  const [resultMsg, setResultMsg] = useState(null);
  const [busy, setBusy] = useState(false);

  const loadHistory = useCallback(async () => {
    if (!user?.phone) return;
    try {
      const list = await sosService.listByUser(user.phone);
      setHistory(list || []);
    } catch {
      // handled gracefully
    }
  }, [user?.phone]);

  useEffect(() => {
    loadHistory();
  }, [loadHistory]);

  const handleConfirmSos = async () => {
    setCountdownOpen(false);
    setBusy(true);
    setResultMsg(null);
    const live = await capture();
    try {
      const res = await sosService.trigger({
        phone: user?.phone,
        latitude: live.lat,
        longitude: live.lng,
        notes,
      });
      setResultMsg({
        type: 'warn',
        text: `SOS Alert ${res.id} is ${res.status}. Dispatch mode: ${res.dispatchMode}. Contacts notified: ${res.notifiedContactsCount}. ${res.disclaimer}`,
      });
      loadHistory();
    } catch (err) {
      setResultMsg({ type: 'danger', text: err.message });
    } finally {
      setBusy(false);
    }
  };

  const handleCancelSos = async (id) => {
    try {
      await sosService.cancel(id);
      setResultMsg({ type: 'success', text: `SOS ${id} cancelled.` });
      loadHistory();
    } catch (err) {
      setResultMsg({ type: 'danger', text: err.message });
    }
  };

  const handleResolveSos = async (id) => {
    try {
      await sosService.resolve(id);
      setResultMsg({ type: 'success', text: `SOS ${id} marked resolved.` });
      loadHistory();
    } catch (err) {
      setResultMsg({ type: 'danger', text: err.message });
    }
  };

  return (
    <>
      <section className="sos-hero">
        <div>
          <h2>Emergency SOS Center</h2>
          <p>Press Trigger SOS to start a 5-second confirmation countdown and capture GPS coordinates.</p>
        </div>
        <button type="button" className="btn btn-sos-xl" disabled={busy} onClick={() => setCountdownOpen(true)}>
          <ShieldAlert size={20} /> {busy ? 'Dispatching...' : 'TRIGGER SOS'}
        </button>
      </section>

      {coords.error && <div className="notice notice-warn">{coords.error}</div>}
      {resultMsg && <div className={`notice notice-${resultMsg.type}`}>{resultMsg.text}</div>}

      <div className="grid-2">
        <section className="card">
          <div className="card-header">
            <h3>Location &amp; Emergency Details</h3>
            <button type="button" className="btn btn-secondary btn-sm" onClick={capture} disabled={capturing}>
              <Navigation size={14} /> {capturing ? 'Locating...' : 'Capture GPS'}
            </button>
          </div>

          <div className="grid-2" style={{ gap: 10 }}>
            <div className="form-field">
              <label>Latitude</label>
              <input
                type="number"
                step="0.00001"
                value={coords.lat}
                onChange={(e) => setCoords({ ...coords, lat: Number(e.target.value), source: 'manual' })}
              />
            </div>
            <div className="form-field">
              <label>Longitude</label>
              <input
                type="number"
                step="0.00001"
                value={coords.lng}
                onChange={(e) => setCoords({ ...coords, lng: Number(e.target.value), source: 'manual' })}
              />
            </div>
          </div>

          <div className="form-field">
            <label>Emergency Notes</label>
            <textarea value={notes} onChange={(e) => setNotes(e.target.value)} />
          </div>

          <GoogleRouteMap userLocation={coords} height={240} />
        </section>

        <section className="card">
          <div className="card-header">
            <h3>My SOS History ({history.length})</h3>
          </div>
          {history.length === 0 ? (
            <p className="muted">No SOS requests triggered from this account.</p>
          ) : (
            <ul className="item-list">
              {history.map((item) => (
                <li key={item.id} className="item-row">
                  <div>
                    <strong>{item.latitude?.toFixed(4)}, {item.longitude?.toFixed(4)}</strong>
                    <small>{item.notes} • {item.dispatchMode}</small>
                    <small>{new Date(item.createdAt).toLocaleString()}</small>
                  </div>
                  <div className="row-actions">
                    <StatusBadge value={item.status} />
                    {['NEW', 'ACKNOWLEDGED', 'OFFICER_ASSIGNED', 'RESPONDING'].includes(item.status) && (
                      <>
                        <button type="button" className="btn btn-outline btn-sm" onClick={() => handleCancelSos(item.id)}>
                          <XCircle size={13} /> Cancel
                        </button>
                        <button type="button" className="btn btn-primary btn-sm" onClick={() => handleResolveSos(item.id)}>
                          <CheckCircle2 size={13} /> Resolve
                        </button>
                      </>
                    )}
                  </div>
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>

      <SosCountdownModal open={countdownOpen} onCancel={() => setCountdownOpen(false)} onConfirm={handleConfirmSos} />
    </>
  );
}
