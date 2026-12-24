import React, { useCallback, useEffect, useState } from 'react';
import { Trash2, UserPlus } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';
import { userService } from '../services/userService';

export default function EmergencyContactsPage() {
  const { user } = useAuth();
  const [contacts, setContacts] = useState([]);
  const [name, setName] = useState('');
  const [phone, setPhone] = useState('+91');
  const [relationship, setRelationship] = useState('Family');
  const [msg, setMsg] = useState(null);

  const load = useCallback(() => {
    if (!user?.phone) return;
    userService.getContacts(user.phone).then((res) => setContacts(res || [])).catch(() => {});
  }, [user?.phone]);

  useEffect(() => {
    load();
  }, [load]);

  const handleAdd = async (e) => {
    e.preventDefault();
    setMsg(null);
    try {
      await userService.addContact(user.phone, { name, phone, relationship });
      setName('');
      setPhone('+91');
      setMsg({ type: 'success', text: 'Emergency contact added.' });
      load();
    } catch (err) {
      setMsg({ type: 'danger', text: err.message });
    }
  };

  const handleDelete = async (id) => {
    try {
      await userService.deleteContact(user.phone, id);
      load();
    } catch (err) {
      setMsg({ type: 'danger', text: err.message });
    }
  };

  return (
    <div className="grid-2">
      <section className="card">
        <h2>Add Emergency Contact</h2>
        <p className="muted">Trusted contacts are alerted when you trigger an SOS request.</p>

        {msg && <div className={`notice notice-${msg.type}`} style={{ marginBottom: 14 }}>{msg.text}</div>}

        <form onSubmit={handleAdd}>
          <div className="form-field">
            <label>Contact Name</label>
            <input value={name} onChange={(e) => setName(e.target.value)} placeholder="Priya" required />
          </div>
          <div className="form-field">
            <label>Mobile Number</label>
            <input value={phone} onChange={(e) => setPhone(e.target.value)} placeholder="+919888877777" required />
          </div>
          <div className="form-field">
            <label>Relationship</label>
            <input value={relationship} onChange={(e) => setRelationship(e.target.value)} placeholder="Sister / Mother / Friend" required />
          </div>
          <button type="submit" className="btn btn-primary">
            <UserPlus size={16} /> Add Contact
          </button>
        </form>
      </section>

      <section className="card">
        <h3>Saved Emergency Contacts ({contacts.length})</h3>
        {contacts.length === 0 ? (
          <p className="muted">No emergency contacts added yet.</p>
        ) : (
          <ul className="item-list">
            {contacts.map((c) => (
              <li key={c.id} className="item-row">
                <div>
                  <strong>{c.name}</strong>
                  <small>{c.relationship} • {c.phone}</small>
                </div>
                <button type="button" className="btn btn-outline btn-sm" onClick={() => handleDelete(c.id)}>
                  <Trash2 size={14} color="#dc2626" /> Remove
                </button>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  );
}
