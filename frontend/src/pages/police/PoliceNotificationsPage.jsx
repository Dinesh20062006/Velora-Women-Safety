import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Bell } from 'lucide-react';
import { policeService } from '../../services/policeService';
import StatusBadge from '../../components/StatusBadge';

export default function PoliceNotificationsPage() {
  const [items, setItems] = useState([]);

  const load = useCallback(() => {
    policeService.listNotifications().then((res) => setItems(res || [])).catch(() => {});
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  return (
    <section className="card">
      <div className="card-header">
        <h2><Bell size={20} /> Police Notifications ({items.length})</h2>
      </div>
      {items.length === 0 ? (
        <p className="muted">No notifications yet.</p>
      ) : (
        <ul className="item-list">
          {items.map((n) => (
            <li key={n.id} className="item-row" style={!n.readFlag ? { borderLeft: '4px solid #1d4ed8' } : {}}>
              <div>
                <strong>{n.title || n.type}</strong>
                <div>{n.message}</div>
                <small>
                  {n.relatedIncidentId && <>Incident: <Link to={`/police/incidents?selected=${n.relatedIncidentId}`}>{n.relatedIncidentId}</Link> • </>}
                  {n.relatedSosId && <>SOS: {n.relatedSosId} • </>}
                  {new Date(n.createdAt).toLocaleString()}
                </small>
              </div>
              <div className="row-actions">
                <StatusBadge value={n.readFlag ? 'RESOLVED' : 'NEW'} />
                {!n.readFlag && (
                  <button
                    type="button"
                    className="btn btn-outline btn-sm"
                    onClick={async () => {
                      await policeService.markNotificationRead(n.id);
                      load();
                    }}
                  >
                    Mark Read
                  </button>
                )}
              </div>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
