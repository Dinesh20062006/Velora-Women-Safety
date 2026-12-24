import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { policeService } from '../../services/policeService';
import StatusBadge from '../../components/StatusBadge';

export default function PoliceCasesPage({ historyMode = false }) {
  const [search, setSearch] = useState('');
  const [category, setCategory] = useState('');
  const [status, setStatus] = useState('');
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');
  const [page, setPage] = useState(0);
  const [result, setResult] = useState({ items: [], total: 0, totalPages: 1, actionHistory: [] });
  const [sosHistory, setSosHistory] = useState([]);

  const load = useCallback(() => {
    policeService
      .caseHistory({ search, category, status, fromDate, toDate, page, size: 8 })
      .then((res) => setResult(res || { items: [], total: 0, totalPages: 1, actionHistory: [] }))
      .catch(() => {});
  }, [search, category, status, fromDate, toDate, page]);

  useEffect(() => {
    load();
  }, [load]);

  useEffect(() => {
    if (historyMode) {
      policeService.listSos().then((res) => setSosHistory(res || [])).catch(() => {});
    }
  }, [historyMode]);

  return (
    <>
      <section className="card">
        <div className="card-header">
          <div>
            <h2>{historyMode ? 'Police Case History & Audit Trail' : 'Assigned Cases'}</h2>
            <p className="muted" style={{ margin: 0 }}>
              Search by tracking/incident ID and filter by date, category, or status.
            </p>
          </div>
          <span className="badge badge-new">Total: {result.total}</span>
        </div>

        <div className="grid-3" style={{ marginBottom: 14 }}>
          <input placeholder="Search tracking ID or title..." value={search} onChange={(e) => { setSearch(e.target.value); setPage(0); }} />
          <select value={category} onChange={(e) => { setCategory(e.target.value); setPage(0); }}>
            <option value="">All Categories</option>
            <option value="STREETLIGHT">STREETLIGHT</option>
            <option value="HARASSMENT">HARASSMENT</option>
            <option value="SUSPICIOUS_ACTIVITY">SUSPICIOUS_ACTIVITY</option>
            <option value="UNSAFE_AREA">UNSAFE_AREA</option>
            <option value="INFRASTRUCTURE">INFRASTRUCTURE</option>
          </select>
          <select value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }}>
            <option value="">All Statuses</option>
            <option value="ASSIGNED">ASSIGNED</option>
            <option value="INVESTIGATION_IN_PROGRESS">INVESTIGATION_IN_PROGRESS</option>
            <option value="ACTION_TAKEN">ACTION_TAKEN</option>
            <option value="RESOLVED">RESOLVED</option>
            <option value="CLOSED">CLOSED</option>
          </select>
        </div>

        <div className="row-actions" style={{ marginBottom: 14 }}>
          <input type="date" style={{ width: 170 }} value={fromDate} onChange={(e) => { setFromDate(e.target.value); setPage(0); }} />
          <span className="muted">to</span>
          <input type="date" style={{ width: 170 }} value={toDate} onChange={(e) => { setToDate(e.target.value); setPage(0); }} />
        </div>

        <div className="data-table-wrap">
          <table>
            <thead>
              <tr>
                <th>Tracking ID</th>
                <th>Title</th>
                <th>Category</th>
                <th>Location</th>
                <th>Priority</th>
                <th>Status</th>
                <th>Updated</th>
              </tr>
            </thead>
            <tbody>
              {(result.items || []).map((inc) => (
                <tr key={inc.id}>
                  <td><Link to={`/police/incidents?selected=${inc.id}`}><strong>{inc.trackingId}</strong></Link></td>
                  <td>{inc.title}</td>
                  <td>{inc.category}</td>
                  <td>{inc.location}</td>
                  <td><StatusBadge value={inc.severity} /></td>
                  <td><StatusBadge value={inc.status} /></td>
                  <td>{new Date(inc.updatedAt).toLocaleString()}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        <div className="row-actions" style={{ justifyContent: 'space-between', marginTop: 14 }}>
          <span className="muted">Page {page + 1} of {Math.max(1, result.totalPages || 1)}</span>
          <div className="row-actions">
            <button type="button" className="btn btn-outline btn-sm" disabled={page <= 0} onClick={() => setPage((p) => p - 1)}>Previous</button>
            <button type="button" className="btn btn-outline btn-sm" disabled={page + 1 >= (result.totalPages || 1)} onClick={() => setPage((p) => p + 1)}>Next</button>
          </div>
        </div>
      </section>

      {historyMode && (
        <div className="grid-2">
          <section className="card">
            <h3>Officer Action Audit History</h3>
            {!result.actionHistory?.length ? <p className="muted">No actions recorded yet.</p> : (
              <ul className="item-list">
                {result.actionHistory.slice(0, 12).map((rec) => (
                  <li key={rec.id} className="item-row">
                    <div>
                      <strong>{rec.actionDescription}</strong>
                      <small>{rec.previousStatus} → {rec.newStatus} • {new Date(rec.createdAt).toLocaleString()}</small>
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </section>

          <section className="card">
            <h3>Authorized SOS Responses</h3>
            {!sosHistory.length ? <p className="muted">No SOS responses recorded.</p> : (
              <ul className="item-list">
                {sosHistory.map((s) => (
                  <li key={s.id} className="item-row">
                    <div>
                      <strong>{s.phone}</strong>
                      <small>{s.latitude?.toFixed(4)}, {s.longitude?.toFixed(4)} • {new Date(s.createdAt).toLocaleString()}</small>
                    </div>
                    <StatusBadge value={s.status} />
                  </li>
                ))}
              </ul>
            )}
          </section>
        </div>
      )}
    </>
  );
}
