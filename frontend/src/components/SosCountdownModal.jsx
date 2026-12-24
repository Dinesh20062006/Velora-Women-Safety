import React, { useEffect, useState } from 'react';
import { ShieldAlert, X } from 'lucide-react';

export default function SosCountdownModal({ open, onCancel, onConfirm, seconds = 5 }) {
  const [remaining, setRemaining] = useState(seconds);

  useEffect(() => {
    if (!open) {
      setRemaining(seconds);
      return;
    }
    if (remaining <= 0) {
      onConfirm();
      return;
    }
    const timer = setTimeout(() => setRemaining((r) => r - 1), 1000);
    return () => clearTimeout(timer);
  }, [open, remaining, seconds, onConfirm]);

  if (!open) return null;

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" aria-label="Emergency SOS Confirmation">
      <div className="modal-card">
        <ShieldAlert size={36} color="#dc2626" />
        <h2 style={{ margin: '10px 0 6px', color: '#7f1d1d' }}>Confirm Emergency SOS</h2>
        <p className="muted">
          Dispatching SOS alert with your GPS coordinates to your configured trusted contacts in:
        </p>
        <div className="countdown-ring">{remaining}</div>
        <p className="muted" style={{ marginBottom: 18 }}>
          In immediate life-threatening danger, always call local emergency services (112 / 911) directly.
        </p>
        <div className="row-actions" style={{ justifyContent: 'center' }}>
          <button type="button" className="btn btn-outline" onClick={onCancel}>
            <X size={16} /> Cancel SOS
          </button>
          <button type="button" className="btn btn-danger" onClick={onConfirm}>
            Send SOS Immediately
          </button>
        </div>
      </div>
    </div>
  );
}
