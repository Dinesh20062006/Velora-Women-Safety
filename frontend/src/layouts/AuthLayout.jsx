import React from 'react';
import { Link } from 'react-router-dom';
import { Shield, ShieldAlert, MapPin, Sparkles } from 'lucide-react';

export default function AuthLayout({ children, split = true, theme = 'default' }) {
  const isPolice = theme === 'police';

  return (
    <div className="auth-shell">
      <header className="auth-topbar">
        <Link to="/welcome" className="brand-mark">
          <Shield size={24} />
          <span>VELORA</span>
        </Link>
        <div className="row-actions">
          <Link to="/login" className="btn btn-outline btn-sm">Login</Link>
          <Link to="/register" className="btn btn-primary btn-sm">Create Account</Link>
          <Link to="/police/login" className="btn btn-secondary btn-sm">Police Login</Link>
          <Link to="/admin/login" className="btn btn-secondary btn-sm">Admin</Link>
        </div>
      </header>

      <main className="auth-main">
        {split ? (
          <div className="auth-split-card">
            <aside className={`auth-split-left ${isPolice ? 'police-split' : ''}`}>
              <div className="auth-illustration" aria-hidden="true">
                <svg viewBox="0 0 280 180" width="100%" style={{ maxWidth: 260, display: 'block', margin: '0 auto' }}>
                  <defs>
                    <radialGradient id="glow" cx="50%" cy="50%" r="50%">
                      <stop offset="0%" stopColor="#ffffff" stopOpacity="0.28" />
                      <stop offset="100%" stopColor="#ffffff" stopOpacity="0" />
                    </radialGradient>
                  </defs>
                  <circle cx="140" cy="90" r="82" fill="url(#glow)" />
                  <circle cx="140" cy="90" r="64" fill="none" stroke="rgba(255,255,255,0.22)" strokeWidth="1.5" strokeDasharray="5 5" />
                  <circle cx="140" cy="90" r="44" fill="none" stroke="rgba(255,255,255,0.32)" strokeWidth="1.5" />
                  <path d="M52 132 Q105 94 140 90 T232 52" fill="none" stroke="#c4b5fd" strokeWidth="3" strokeLinecap="round" />
                  <circle cx="66" cy="122" r="6" fill="#22c55e" stroke="#ffffff" strokeWidth="2" />
                  <circle cx="216" cy="60" r="6" fill="#f59e0b" stroke="#ffffff" strokeWidth="2" />
                  <path
                    d="M140 42 L176 57 V90 C176 114 160 132 140 140 C120 132 104 114 104 90 V57 Z"
                    fill="rgba(255,255,255,0.18)"
                    stroke="#ffffff"
                    strokeWidth="2.5"
                  />
                  <path
                    d="M128 90 L137 99 L154 79"
                    fill="none"
                    stroke="#ffffff"
                    strokeWidth="3.2"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                  />
                </svg>
              </div>

              <span className="badge" style={{ background: 'rgba(255,255,255,0.16)', color: '#ffffff', alignSelf: 'flex-start' }}>
                {isPolice ? 'Velora Law Enforcement' : "Women's Safety Ecosystem"}
              </span>

              <h2>
                {isPolice
                  ? 'Rapid Response & Verified Community Protection.'
                  : 'Every Journey Protected. Every Step Empowered.'}
              </h2>
              <p>
                {isPolice
                  ? 'Monitor live nearby SOS coordinates, verify citizen reports, and coordinate rapid field response through a dedicated command portal.'
                  : 'Velora brings together instant Emergency SOS alerts, Police-verified street safety zones, intelligent route analysis, and 24/7 AI safety guidance.'}
              </p>

              <div className="auth-highlights">
                <div><ShieldAlert size={16} /> <span>Instant GPS Emergency SOS &amp; Trusted Contact Alerts</span></div>
                <div><MapPin size={16} /> <span>Live Red, Yellow &amp; Green Verified Safety Zones</span></div>
                <div><Sparkles size={16} /> <span>Smart Safe Route Scoring &amp; Gemini AI Companion</span></div>
              </div>
            </aside>

            <div className="auth-split-right">{children}</div>
          </div>
        ) : (
          children
        )}
      </main>
    </div>
  );
}
