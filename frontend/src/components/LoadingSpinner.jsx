import React from 'react';

export default function LoadingSpinner({ label = 'Loading...' }) {
  return (
    <div className="card" style={{ textAlign: 'center', padding: 32 }}>
      <p className="muted" style={{ margin: 0 }}>{label}</p>
    </div>
  );
}
