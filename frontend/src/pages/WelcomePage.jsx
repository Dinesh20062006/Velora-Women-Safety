import React from 'react';
import { Link } from 'react-router-dom';
import { ShieldAlert, Route as RouteIcon, ClipboardList, MessageSquare } from 'lucide-react';
import AuthLayout from '../layouts/AuthLayout';

export default function WelcomePage() {
  return (
    <AuthLayout split={false}>
      <section className="welcome-card">
        <span className="badge badge-purple">Women&apos;s Safety &amp; Community Protection</span>
        <h1 style={{ margin: '12px 0 8px', color: '#1e1b4b', fontSize: 32 }}>
          Safer journeys and faster community support with Velora
        </h1>
        <p className="muted" style={{ fontSize: 15 }}>
          One-time OTP verification on registration with fast password sign-in, GPS-backed SOS alerts,
          Police-verified Red/Yellow/Green safety zones, ML route risk comparison, and an AI safety assistant.
        </p>

        <div className="welcome-grid">
          <div className="feature-tile">
            <ShieldAlert size={22} color="#dc2626" />
            <h3>Emergency SOS</h3>
            <p>Countdown confirmation, browser GPS capture, nearby Police alerts, and trusted contact notifications.</p>
          </div>
          <div className="feature-tile">
            <RouteIcon size={22} color="#5b21b6" />
            <h3>Safe Route Finder</h3>
            <p>Preview real road routes, view Red/Yellow/Green safety zones, and evaluate ML risk scores.</p>
          </div>
          <div className="feature-tile">
            <ClipboardList size={22} color="#5b21b6" />
            <h3>Incident &amp; Zone Tracking</h3>
            <p>Report unsafe locations to Police for acceptance and Admin Red/Yellow/Green zone classification.</p>
          </div>
          <div className="feature-tile">
            <MessageSquare size={22} color="#5b21b6" />
            <h3>AI Safety Assistant</h3>
            <p>Ask preparedness and safety questions powered by Gemini AI with persistent chat history.</p>
          </div>
        </div>

        <div className="row-actions">
          <Link to="/login" className="btn btn-primary">Login</Link>
          <Link to="/register" className="btn btn-outline">Create Account</Link>
          <Link to="/police/login" className="btn btn-secondary">Police Portal</Link>
          <Link to="/admin/login" className="btn btn-secondary">Admin Portal</Link>
        </div>
      </section>
    </AuthLayout>
  );
}
