import React, { useCallback, useEffect, useState } from 'react';
import { adminService } from '../services/adminService';
import StatusBadge from '../components/StatusBadge';

export default function AdminUsersPage() {
  const [users, setUsers] = useState([]);
  const [search, setSearch] = useState('');
  const [error, setError] = useState('');

  const load = useCallback(() => {
    adminService.users().then((res) => setUsers(res || [])).catch((err) => setError(err.message));
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const filtered = users.filter(
    (u) =>
      (u.fullName || '').toLowerCase().includes(search.toLowerCase()) ||
      (u.phone || '').toLowerCase().includes(search.toLowerCase())
  );

  return (
    <section className="card">
      <div className="card-header">
        <h2>User Management ({filtered.length})</h2>
        <input
          style={{ width: 260 }}
          placeholder="Search name or phone..."
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
      </div>

      {error && <div className="notice notice-danger" style={{ marginBottom: 14 }}>{error}</div>}

      <div className="data-table-wrap">
        <table>
          <thead>
            <tr>
              <th>Name</th>
              <th>Phone</th>
              <th>Email</th>
              <th>Role</th>
              <th>Account Status</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {filtered.map((u) => (
              <tr key={u.id}>
                <td><strong>{u.fullName}</strong></td>
                <td>{u.phone}</td>
                <td>{u.email || '—'}</td>
                <td>
                  <select
                    value={u.role}
                    style={{ width: 110 }}
                    onChange={async (e) => {
                      await adminService.updateUserRole(u.phone, e.target.value);
                      load();
                    }}
                  >
                    <option value="USER">USER</option>
                    <option value="POLICE">POLICE</option>
                    <option value="ADMIN">ADMIN</option>
                  </select>
                </td>
                <td><StatusBadge value={u.active ? 'UP' : 'DOWN'} /></td>
                <td>
                  <button
                    type="button"
                    className="btn btn-outline btn-sm"
                    onClick={async () => {
                      await adminService.updateUserStatus(u.phone, !u.active);
                      load();
                    }}
                  >
                    {u.active ? 'Deactivate' : 'Activate'}
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  );
}
