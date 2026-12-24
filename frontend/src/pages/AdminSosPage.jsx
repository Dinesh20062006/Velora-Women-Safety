import React, { useCallback, useEffect, useState } from 'react';
import { adminService } from '../services/adminService';
import StatusBadge from '../components/StatusBadge';

export default function AdminSosPage() {
  const [sosList, setSosList] = useState([]);
  const [error, setError] = useState('');

  const load = useCallback(() => {
    adminService.sos().then((res) => setSosList(res || [])).catch((err) => setError(err.message));
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  return (
    <section className="card">
      <h2>SOS Monitoring ({sosList.length})</h2>
      {error && <div className="notice notice-danger" style={{ marginBottom: 14 }}>{error}</div>}

      <div className="data-table-wrap">
        <table>
          <thead>
            <tr>
              <th>User Phone</th>
              <th>Coordinates</th>
              <th>Notes</th>
              <th>Contacts Alerted</th>
              <th>Dispatch Mode</th>
              <th>Status</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            {sosList.map((s) => (
              <tr key={s.id}>
                <td><strong>{s.phone}</strong></td>
                <td>{s.latitude?.toFixed(5)}, {s.longitude?.toFixed(5)}</td>
                <td>{s.notes}</td>
                <td>{s.notifiedContactsCount}</td>
                <td>{s.dispatchMode}</td>
                <td><StatusBadge value={s.status} /></td>
                <td>
                  <select
                    value={s.status}
                    style={{ width: 130 }}
                    onChange={async (e) => {
                      await adminService.updateSosStatus(s.id, e.target.value);
                      load();
                    }}
                  >
                    <option value="NEW">NEW</option>
                    <option value="ACKNOWLEDGED">ACKNOWLEDGED</option>
                    <option value="OFFICER_ASSIGNED">OFFICER_ASSIGNED</option>
                    <option value="RESPONDING">RESPONDING</option>
                    <option value="RESOLVED">RESOLVED</option>
                    <option value="CLOSED">CLOSED</option>
                    <option value="CANCELLED">CANCELLED</option>
                  </select>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  );
}
