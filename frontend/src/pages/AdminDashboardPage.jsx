import React, { useCallback, useEffect, useState } from 'react';
import { RefreshCw } from 'lucide-react';
import { adminService } from '../services/adminService';
import StatusBadge from '../components/StatusBadge';
import LoadingSpinner from '../components/LoadingSpinner';

export default function AdminDashboardPage() {
  const [summary, setSummary] = useState(null);
  const [error, setError] = useState('');

  const load = useCallback(() => {
    setError('');
    adminService.summary().then(setSummary).catch((err) => setError(err.message));
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  if (error) return <div className="notice notice-danger">{error}</div>;
  if (!summary) return <LoadingSpinner label="Loading admin statistics..." />;

  return (
    <>
      <div className="card-header">
        <div>
          <h2>Admin Operations Overview</h2>
          <p className="muted" style={{ margin: 0 }}>Real-time statistics aggregated across all microservices.</p>
        </div>
        <button type="button" className="btn btn-secondary btn-sm" onClick={load}>
          <RefreshCw size={14} /> Refresh
        </button>
      </div>

      <div className="kpi-grid">
        <div className="kpi-card"><span>Registered Users</span><strong>{summary.totalUsers}</strong></div>
        <div className="kpi-card"><span>Total Incidents</span><strong>{summary.totalIncidents}</strong></div>
        <div className="kpi-card"><span>Pending Incidents</span><strong>{summary.pendingIncidents}</strong></div>
        <div className="kpi-card"><span>Resolved Incidents</span><strong>{summary.resolvedIncidents}</strong></div>
        <div className="kpi-card"><span>Active SOS Alerts</span><strong style={{ color: '#dc2626' }}>{summary.activeSos}</strong></div>
      </div>

      <section className="card">
        <h3>Microservices &amp; ML Health Status</h3>
        <div className="grid-3">
          {(summary.servicesHealth || []).map((svc) => (
            <div key={svc.service} className="item-row">
              <strong>{svc.service}</strong>
              <StatusBadge value={svc.status} />
            </div>
          ))}
        </div>
      </section>

      <section className="card">
        <h3>Recent Activity</h3>
        {!summary.recentActivity?.length ? (
          <p className="muted">No recent activity recorded.</p>
        ) : (
          <ul className="item-list">
            {summary.recentActivity.map((act, idx) => (
              <li key={idx} className="item-row">
                <div>
                  <strong>{act.type}</strong>
                  <small>{act.description}</small>
                </div>
                <StatusBadge value={act.status} />
              </li>
            ))}
          </ul>
        )}
      </section>
    </>
  );
}
