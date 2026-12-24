import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../hooks/useAuth';
import { incidentService } from '../services/incidentService';
import StatusBadge from '../components/StatusBadge';

export default function MyIncidentsPage() {
  const { user } = useAuth();
  const [incidents, setIncidents] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(true);
    incidentService
      .list({
        ...(user?.phone ? { phone: user.phone } : {}),
        ...(statusFilter ? { status: statusFilter } : {}),
      })
      .then((res) => setIncidents(res || []))
      .finally(() => setLoading(false));
  }, [user?.phone, statusFilter]);

  return (
    <section className="card">
      <div className="card-header">
        <div>
          <h2>My Incidents &amp; Complaints</h2>
          <p className="muted" style={{ margin: 0 }}>Track submitted safety reports and review updates.</p>
        </div>
        <div className="row-actions">
          <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} style={{ width: 170 }}>
            <option value="">All Statuses</option>
            <option value="SUBMITTED">SUBMITTED</option>
            <option value="UNDER_REVIEW">UNDER_REVIEW</option>
            <option value="IN_PROGRESS">IN_PROGRESS</option>
            <option value="RESOLVED">RESOLVED</option>
            <option value="REJECTED">REJECTED</option>
          </select>
          <Link to="/incidents/new" className="btn btn-primary btn-sm">New Incident</Link>
        </div>
      </div>

      {loading ? (
        <p className="muted">Loading incidents...</p>
      ) : incidents.length === 0 ? (
        <p className="muted">No incidents found.</p>
      ) : (
        <div className="data-table-wrap">
          <table>
            <thead>
              <tr>
                <th>Tracking ID</th>
                <th>Title</th>
                <th>Category</th>
                <th>Location</th>
                <th>Status</th>
                <th>Submitted</th>
              </tr>
            </thead>
            <tbody>
              {incidents.map((inc) => (
                <tr key={inc.id}>
                  <td><Link to={`/incidents/${inc.id}`}><strong>{inc.trackingId}</strong></Link></td>
                  <td>{inc.title}</td>
                  <td>{inc.category}</td>
                  <td>{inc.location}</td>
                  <td><StatusBadge value={inc.status} /></td>
                  <td>{new Date(inc.createdAt).toLocaleString()}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
