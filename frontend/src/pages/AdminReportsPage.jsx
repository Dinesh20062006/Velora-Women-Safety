import React, { useEffect, useState } from 'react';
import { adminService } from '../services/adminService';
import LoadingSpinner from '../components/LoadingSpinner';

export default function AdminReportsPage() {
  const [reports, setReports] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    adminService.reports().then(setReports).catch((err) => setError(err.message));
  }, []);

  if (error) return <div className="notice notice-danger">{error}</div>;
  if (!reports) return <LoadingSpinner label="Generating analytics..." />;

  return (
    <div className="grid-2">
      <section className="card">
        <h3>Incidents by Category</h3>
        <ul className="item-list">
          {Object.entries(reports.incidentsByCategory || {}).map(([cat, count]) => (
            <li key={cat} className="item-row">
              <strong>{cat}</strong>
              <span className="badge badge-purple">{count}</span>
            </li>
          ))}
        </ul>
      </section>

      <section className="card">
        <h3>Incidents by Status</h3>
        <ul className="item-list">
          {Object.entries(reports.incidentsByStatus || {}).map(([st, count]) => (
            <li key={st} className="item-row">
              <strong>{st}</strong>
              <span className="badge badge-purple">{count}</span>
            </li>
          ))}
        </ul>
      </section>

      <section className="card">
        <h3>SOS Alerts by Status</h3>
        <ul className="item-list">
          {Object.entries(reports.sosByStatus || {}).map(([st, count]) => (
            <li key={st} className="item-row">
              <strong>{st}</strong>
              <span className="badge badge-purple">{count}</span>
            </li>
          ))}
        </ul>
      </section>

      <section className="card">
        <h3>Route Risk Distribution</h3>
        <ul className="item-list">
          {Object.entries(reports.routesByRiskCategory || {}).map(([cat, count]) => (
            <li key={cat} className="item-row">
              <strong>{cat}</strong>
              <span className="badge badge-purple">{count}</span>
            </li>
          ))}
        </ul>
      </section>
    </div>
  );
}
