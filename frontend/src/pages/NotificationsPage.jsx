import React, { useCallback, useEffect, useState } from 'react';
import { Bell, CheckCheck } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';
import { notificationService } from '../services/notificationService';
import StatusBadge from '../components/StatusBadge';

export default function NotificationsPage() {
  const { user } = useAuth();
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);

  const load = useCallback(() => {
    if (!user?.phone) return;
    setLoading(true);
    notificationService
      .list(user.phone)
      .then((res) => setItems(res || []))
      .finally(() => setLoading(false));
  }, [user?.phone]);

  useEffect(() => {
    load();
  }, [load]);

  const handleMarkAll = async () => {
    if (!user?.phone) return;
    await notificationService.markAllRead(user.phone);
    load();
  };

  return (
    <section className="card">
      <div className="card-header">
        <h2><Bell size={20} /> Notifications ({items.length})</h2>
        <button type="button" className="btn btn-secondary btn-sm" onClick={handleMarkAll}>
          <CheckCheck size={15} /> Mark All Read
        </button>
      </div>

      {loading ? (
        <p className="muted">Loading notifications...</p>
      ) : items.length === 0 ? (
        <p className="muted">No notifications yet.</p>
      ) : (
        <ul className="item-list">
          {items.map((n) => (
            <li
              key={n.id}
              className="item-row"
              style={!n.readFlag ? { borderLeft: '4px solid #5b21b6' } : {}}
            >
              <div>
                <strong>{n.title || n.type}</strong>
                <div>{n.message}</div>
                <small>{n.channel} • {new Date(n.createdAt).toLocaleString()}</small>
              </div>
              <div className="row-actions">
                <StatusBadge value={n.deliveryStatus} />
                {!n.readFlag && (
                  <button
                    type="button"
                    className="btn btn-outline btn-sm"
                    onClick={async () => {
                      await notificationService.markRead(n.id);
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
