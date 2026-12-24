import React, { useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { Award, AlertTriangle } from 'lucide-react';
import { routeService } from '../services/routeService';
import { useAuth } from '../hooks/useAuth';
import StatusBadge from '../components/StatusBadge';
import GoogleRouteMap from '../components/GoogleRouteMap';

export default function RouteResultsPage() {
  const location = useLocation();
  const { user } = useAuth();
  const [result, setResult] = useState(() => {
    if (location.state?.result) return location.state.result;
    try {
      const saved = sessionStorage.getItem('velora_last_route_result');
      return saved ? JSON.parse(saved) : null;
    } catch {
      return null;
    }
  });
  const [history, setHistory] = useState([]);

  useEffect(() => {
    routeService.history(user?.phone || '').then((res) => setHistory(res || [])).catch(() => {});
  }, [user?.phone]);

  return (
    <>
      <section className="purple-hero">
        <div>
          <h2>Route Analysis Results</h2>
          <p>
            {result ? `${result.source} → ${result.destination}` : 'Compare scored route alternatives and recent route history.'}
          </p>
        </div>
        <Link to="/routes" className="btn btn-secondary btn-sm">Analyze Another Route</Link>
      </section>

      {result && (
        <>
          <div className="notice notice-warn">
            <AlertTriangle size={16} />
            <span>
              <strong>Model Disclosure:</strong> {result.modelNotice || 'Illustrative demonstration score only; not a trained crime model and not a guarantee of safety.'}
              {' '}(ML Service Connected: <strong>{result.mlConnected ? 'Yes' : 'Fallback'}</strong>)
            </span>
          </div>

          <div className="grid-2">
            <section className="card">
              <h3>Candidate Route Comparison</h3>
              <ul className="item-list">
                {(result.routes || []).map((r, idx) => (
                  <li key={idx} className="item-row" style={r.recommended ? { borderColor: '#5b21b6', borderWidth: 2 } : {}}>
                    <div style={{ flex: 1 }}>
                      <div className="row-actions">
                        <strong>{r.name}</strong>
                        {r.recommended && (
                          <span className="badge badge-purple"><Award size={12} /> Lowest Risk</span>
                        )}
                      </div>
                      <small>
                        Distance: {r.distanceText || 'Unavailable'} • Duration: {r.durationText || 'Unavailable'}
                      </small>
                      <small>{r.explanation}</small>
                      {r.unavailableFeatures?.length > 0 && (
                        <small style={{ color: '#b45309' }}>
                          Unavailable real-time feeds: {r.unavailableFeatures.join(', ')}
                        </small>
                      )}
                    </div>
                    <div style={{ textAlign: 'right' }}>
                      <strong style={{ fontSize: 22, color: '#1e1b4b' }}>{r.riskScore}</strong>
                      <div style={{ marginTop: 4 }}><StatusBadge value={r.riskCategory} /></div>
                    </div>
                  </li>
                ))}
              </ul>
            </section>

            <section className="card">
              <h3>Highlighted Lowest-Risk Route</h3>
              <GoogleRouteMap
                source={result.source}
                destination={result.destination}
                routes={result.routes || []}
                height={340}
              />
            </section>
          </div>
        </>
      )}

      <section className="card">
        <h3>Saved Route Analysis History ({history.length})</h3>
        {history.length === 0 ? (
          <p className="muted">No saved route analyses yet.</p>
        ) : (
          <div className="data-table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Route</th>
                  <th>Corridor</th>
                  <th>Distance / Duration</th>
                  <th>Risk Score</th>
                  <th>Category</th>
                  <th>Date</th>
                </tr>
              </thead>
              <tbody>
                {history.map((h) => (
                  <tr key={h.id}>
                    <td>{h.source} → {h.destination}</td>
                    <td>{h.routeName}</td>
                    <td>{h.distanceText || '—'} / {h.durationText || '—'}</td>
                    <td><strong>{h.riskScore}</strong></td>
                    <td><StatusBadge value={h.riskCategory} /></td>
                    <td>{new Date(h.createdAt).toLocaleString()}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </>
  );
}
