import React, { useCallback, useEffect, useState } from 'react';
import { adminService } from '../services/adminService';
import StatusBadge from '../components/StatusBadge';

export default function AdminPolicePage() {
  const [officers, setOfficers] = useState([]);
  const [incidents, setIncidents] = useState([]);
  const [sosList, setSosList] = useState([]);
  const [feedback, setFeedback] = useState(null);

  // Create officer form
  const [officialPoliceId, setOfficialPoliceId] = useState('');
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [contactNumber, setContactNumber] = useState('+91');
  const [password, setPassword] = useState('');
  const [designation, setDesignation] = useState('Inspector');
  const [policeStation, setPoliceStation] = useState('Namakkal Women Safety Cell');
  const [district, setDistrict] = useState('Namakkal');
  const [approved, setApproved] = useState(true);

  // Case assignment form
  const [selectedOfficerId, setSelectedOfficerId] = useState('');
  const [selectedIncidentId, setSelectedIncidentId] = useState('');
  const [selectedSosId, setSelectedSosId] = useState('');

  const load = useCallback(() => {
    Promise.allSettled([adminService.listPolice(), adminService.incidents(), adminService.sos()]).then(
      ([polRes, incRes, sosRes]) => {
        if (polRes.status === 'fulfilled') setOfficers(polRes.value || []);
        if (incRes.status === 'fulfilled') setIncidents(incRes.value || []);
        if (sosRes.status === 'fulfilled') setSosList(sosRes.value || []);
      }
    );
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const handleCreatePolice = async (e) => {
    e.preventDefault();
    setFeedback(null);
    try {
      await adminService.createPolice({
        officialPoliceId,
        fullName,
        email,
        contactNumber,
        password,
        designation,
        policeStation,
        district,
        approved,
      });
      setOfficialPoliceId('');
      setFullName('');
      setEmail('');
      setContactNumber('+91');
      setPassword('');
      setFeedback({ type: 'success', text: 'Police officer account created.' });
      load();
    } catch (err) {
      setFeedback({ type: 'danger', text: err.message });
    }
  };

  const handleAssignIncident = async (e) => {
    e.preventDefault();
    if (!selectedOfficerId || !selectedIncidentId) return;
    try {
      await adminService.assignCase(selectedOfficerId, { incidentId: selectedIncidentId });
      setFeedback({ type: 'success', text: 'Incident assigned to officer and notifications dispatched.' });
      load();
    } catch (err) {
      setFeedback({ type: 'danger', text: err.message });
    }
  };

  const handleAssignSos = async (e) => {
    e.preventDefault();
    if (!selectedOfficerId || !selectedSosId) return;
    try {
      await adminService.assignCase(selectedOfficerId, { sosId: selectedSosId });
      setFeedback({ type: 'success', text: 'SOS alert authorized & dispatched to officer.' });
      load();
    } catch (err) {
      setFeedback({ type: 'danger', text: err.message });
    }
  };

  const approvedOfficers = officers.filter((o) => o.accountStatus === 'APPROVED');

  return (
    <>
      {feedback && <div className={`notice notice-${feedback.type}`}>{feedback.text}</div>}

      <div className="grid-2">
        <section className="card">
          <h3>Create Police Officer Account</h3>
          <form onSubmit={handleCreatePolice}>
            <div className="grid-2" style={{ gap: 10 }}>
              <div className="form-field">
                <label>Official Police ID</label>
                <input value={officialPoliceId} onChange={(e) => setOfficialPoliceId(e.target.value)} placeholder="TN-POL-101" required />
              </div>
              <div className="form-field">
                <label>Officer Name</label>
                <input value={fullName} onChange={(e) => setFullName(e.target.value)} placeholder="Inspector Kavya" required />
              </div>
            </div>
            <div className="grid-2" style={{ gap: 10 }}>
              <div className="form-field">
                <label>Official Email</label>
                <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="kavya@police.gov" required />
              </div>
              <div className="form-field">
                <label>Contact Number</label>
                <input value={contactNumber} onChange={(e) => setContactNumber(e.target.value)} required />
              </div>
            </div>
            <div className="grid-3" style={{ gap: 10 }}>
              <div className="form-field">
                <label>Designation</label>
                <input value={designation} onChange={(e) => setDesignation(e.target.value)} />
              </div>
              <div className="form-field">
                <label>Police Station</label>
                <input value={policeStation} onChange={(e) => setPoliceStation(e.target.value)} />
              </div>
              <div className="form-field">
                <label>District</label>
                <input value={district} onChange={(e) => setDistrict(e.target.value)} />
              </div>
            </div>
            <div className="form-field">
              <label>Initial Password</label>
              <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} required />
            </div>
            <label style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 12, fontSize: 13 }}>
              <input type="checkbox" style={{ width: 'auto' }} checked={approved} onChange={(e) => setApproved(e.target.checked)} />
              Approve immediately for login
            </label>
            <button type="submit" className="btn btn-primary">Create Police Account</button>
          </form>
        </section>

        <section className="card">
          <h3>Assign Case or Authorize SOS to Officer</h3>
          <div className="form-field">
            <label>Select Approved Officer</label>
            <select value={selectedOfficerId} onChange={(e) => setSelectedOfficerId(e.target.value)}>
              <option value="">-- Choose Approved Officer --</option>
              {approvedOfficers.map((o) => (
                <option key={o.id} value={o.id}>
                  {o.officialPoliceId} — {o.fullName} (Active: {o.activeCases})
                </option>
              ))}
            </select>
          </div>

          <form onSubmit={handleAssignIncident} style={{ marginBottom: 16 }}>
            <div className="form-field">
              <label>Assign / Reassign Incident</label>
              <select value={selectedIncidentId} onChange={(e) => setSelectedIncidentId(e.target.value)}>
                <option value="">-- Select Incident --</option>
                {incidents.map((inc) => (
                  <option key={inc.id} value={inc.id}>
                    {inc.trackingId} — {inc.title} ({inc.status})
                  </option>
                ))}
              </select>
            </div>
            <button type="submit" className="btn btn-primary btn-sm">Assign Incident</button>
          </form>

          <form onSubmit={handleAssignSos}>
            <div className="form-field">
              <label>Authorize &amp; Dispatch SOS Alert</label>
              <select value={selectedSosId} onChange={(e) => setSelectedSosId(e.target.value)}>
                <option value="">-- Select SOS Alert --</option>
                {sosList.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.phone} ({s.latitude?.toFixed(3)}, {s.longitude?.toFixed(3)}) — {s.status}
                  </option>
                ))}
              </select>
            </div>
            <button type="submit" className="btn btn-danger btn-sm">Dispatch SOS to Officer</button>
          </form>
        </section>
      </div>

      <section className="card">
        <h3>Police Officers &amp; Workload ({officers.length})</h3>
        <div className="data-table-wrap">
          <table>
            <thead>
              <tr>
                <th>Police ID</th>
                <th>Name &amp; Designation</th>
                <th>Station / District</th>
                <th>Workload (Active / Resolved)</th>
                <th>Status</th>
                <th>Approval Action</th>
              </tr>
            </thead>
            <tbody>
              {officers.map((o) => (
                <tr key={o.id}>
                  <td><strong>{o.officialPoliceId}</strong></td>
                  <td>{o.fullName}<small className="muted" style={{ display: 'block' }}>{o.designation}</small></td>
                  <td>{o.policeStation}, {o.district}</td>
                  <td>{o.activeCases} active / {o.resolvedCases} resolved ({o.assignedSosCount} SOS)</td>
                  <td><StatusBadge value={o.accountStatus} /></td>
                  <td>
                    <select
                      value={o.accountStatus}
                      style={{ width: 155 }}
                      onChange={async (e) => {
                        await adminService.approvePolice(o.id, e.target.value);
                        load();
                      }}
                    >
                      <option value="PENDING_APPROVAL">PENDING_APPROVAL</option>
                      <option value="APPROVED">APPROVED</option>
                      <option value="SUSPENDED">SUSPENDED</option>
                    </select>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
    </>
  );
}
