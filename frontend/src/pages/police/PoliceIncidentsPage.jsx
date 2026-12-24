import React, { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { CheckCircle2, FileText } from 'lucide-react';
import { policeService } from '../../services/policeService';
import { incidentService } from '../../services/incidentService';
import StatusBadge from '../../components/StatusBadge';
import GoogleRouteMap from '../../components/GoogleRouteMap';

const ALLOWED_STATUSES = [
  'UNDER_REVIEW',
  'INVESTIGATION_IN_PROGRESS',
  'ACTION_TAKEN',
  'RESOLVED',
  'CLOSED',
];

export default function PoliceIncidentsPage() {
  const [searchParams] = useSearchParams();
  const [incidents, setIncidents] = useState([]);
  const [selectedDetail, setSelectedDetail] = useState(null);
  const [status, setStatus] = useState('INVESTIGATION_IN_PROGRESS');
  const [actionDesc, setActionDesc] = useState('');
  const [notes, setNotes] = useState('');
  const [feedback, setFeedback] = useState(null);

  const loadList = useCallback(() => {
    policeService
      .listIncidents()
      .then((res) => setIncidents(res || []))
      .catch((err) => setFeedback({ type: 'danger', text: err.message }));
  }, []);

  const openCase = useCallback(async (id) => {
    try {
      const detail = await policeService.getIncident(id);
      setSelectedDetail(detail);
      const st = detail.incident?.status;
      if (ALLOWED_STATUSES.includes(st)) setStatus(st);
    } catch (err) {
      setFeedback({ type: 'danger', text: err.message });
    }
  }, []);

  useEffect(() => {
    loadList();
    const initialId = searchParams.get('selected');
    if (initialId) openCase(initialId);
  }, [loadList, openCase, searchParams]);

  const handleAccept = async () => {
    if (!selectedDetail?.incident) return;
    try {
      await policeService.acceptIncident(selectedDetail.incident.id);
      setFeedback({ type: 'success', text: 'Case accepted and moved to INVESTIGATION_IN_PROGRESS.' });
      loadList();
      openCase(selectedDetail.incident.id);
    } catch (err) {
      setFeedback({ type: 'danger', text: err.message });
    }
  };

  const handleUpdate = async (e) => {
    e.preventDefault();
    if (!selectedDetail?.incident) return;
    try {
      await policeService.updateIncidentStatus(selectedDetail.incident.id, {
        status,
        actionDescription: actionDesc,
        notes,
      });
      setFeedback({ type: 'success', text: `Case updated to ${status} and reporter notified.` });
      setActionDesc('');
      setNotes('');
      loadList();
      openCase(selectedDetail.incident.id);
    } catch (err) {
      setFeedback({ type: 'danger', text: err.message });
    }
  };

  const inc = selectedDetail?.incident;

  return (
    <>
      {feedback && <div className={`notice notice-${feedback.type}`}>{feedback.text}</div>}

      <div className="grid-2">
        <section className="card">
          <h3>Assigned Incident Reports ({incidents.length})</h3>
          {incidents.length === 0 ? (
            <p className="muted">No incidents assigned to your officer account.</p>
          ) : (
            <ul className="item-list">
              {incidents.map((item) => (
                <li key={item.id} className="item-row">
                  <div>
                    <strong>{item.trackingId} — {item.title}</strong>
                    <small>{item.category} • Priority: {item.severity} • {item.location}</small>
                    <small>Reporter: {item.reporterPhone || 'N/A'} • {new Date(item.createdAt).toLocaleString()}</small>
                  </div>
                  <div className="row-actions">
                    <StatusBadge value={item.status} />
                    <button type="button" className="btn btn-primary btn-sm" onClick={() => openCase(item.id)}>
                      <FileText size={14} /> Open Case
                    </button>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </section>

        <section className="card">
          <h3>Investigation Workspace</h3>
          {!inc ? (
            <p className="muted">Select an assigned incident to review evidence, location, and update investigation progress.</p>
          ) : (
            <>
              <div className="row-actions" style={{ justifyContent: 'space-between', marginBottom: 10 }}>
                <div className="row-actions">
                  <span className="badge badge-new">{inc.trackingId}</span>
                  {inc.zone && <span className={`badge badge-${inc.zone === 'RED' ? 'high' : inc.zone === 'YELLOW' ? 'medium' : 'low'}`}>{inc.zone} ZONE</span>}
                  {inc.policeAccepted && <span className="badge badge-approved">Escalated to Admin</span>}
                </div>
                <StatusBadge value={inc.status} />
              </div>
              <h4 style={{ margin: '4px 0' }}>{inc.title}</h4>
              <p>{inc.description}</p>
              <p className="muted">
                <strong>Category:</strong> {inc.category} • <strong>Priority:</strong> {inc.severity}<br />
                <strong>Location:</strong> {inc.location}<br />
                <strong>Submitted By:</strong> {inc.reporterPhone || 'N/A'}<br />
                <strong>Assigned Officer:</strong> {inc.assignedOfficerName} ({inc.assignedOfficialPoliceId})
              </p>

              {inc.attachments?.length > 0 && (
                <div className="row-actions" style={{ marginBottom: 12 }}>
                  {inc.attachments.map((att) => (
                    <button
                      key={att.id}
                      type="button"
                      className="btn btn-outline btn-sm"
                      onClick={async () => {
                        const token = localStorage.getItem('velora_token');
                        const res = await fetch(incidentService.attachmentUrl(att.id), {
                          headers: token ? { Authorization: `Bearer ${token}` } : {},
                        });
                        if (res.ok) {
                          const blob = await res.blob();
                          window.open(URL.createObjectURL(blob), '_blank');
                        }
                      }}
                    >
                      Evidence: {att.fileName}
                    </button>
                  ))}
                </div>
              )}

              {inc.latitude && inc.longitude && (
                <GoogleRouteMap
                  center={{ lat: inc.latitude, lng: inc.longitude }}
                  markers={[{ lat: inc.latitude, lng: inc.longitude, label: inc.title }]}
                  height={200}
                />
              )}

              {(inc.status === 'SUBMITTED' || inc.status === 'ASSIGNED' || !inc.policeAccepted) && (
                <div style={{ marginTop: 12 }}>
                  <button type="button" className="btn btn-secondary btn-sm" onClick={handleAccept}>
                    <CheckCircle2 size={14} /> Accept Complaint &amp; Forward to Admin
                  </button>
                </div>
              )}

              <form onSubmit={handleUpdate} style={{ marginTop: 14 }}>
                <div className="form-field">
                  <label>Investigation Status</label>
                  <select value={status} onChange={(e) => setStatus(e.target.value)}>
                    {ALLOWED_STATUSES.map((s) => (
                      <option key={s} value={s}>{s}</option>
                    ))}
                  </select>
                </div>
                <div className="form-field">
                  <label>Action Taken / Summary</label>
                  <input
                    value={actionDesc}
                    onChange={(e) => setActionDesc(e.target.value)}
                    placeholder="e.g., Field patrol inspection completed"
                    required
                  />
                </div>
                <div className="form-field">
                  <label>Investigation Notes</label>
                  <textarea
                    value={notes}
                    onChange={(e) => setNotes(e.target.value)}
                    placeholder="Detailed case notes..."
                  />
                </div>
                <button type="submit" className="btn btn-primary">Save Investigation Update</button>
              </form>

              <h4 style={{ marginTop: 18 }}>Case Audit History</h4>
              <ul className="item-list">
                {(selectedDetail.investigationHistory || []).map((rec) => (
                  <li key={rec.id} className="item-row">
                    <div>
                      <strong>{rec.actionDescription}</strong>
                      <div>{rec.notes}</div>
                      <small>
                        Officer: {rec.officialPoliceId} • {rec.previousStatus} → {rec.newStatus} • {new Date(rec.createdAt).toLocaleString()}
                      </small>
                    </div>
                  </li>
                ))}
              </ul>
            </>
          )}
        </section>
      </div>
    </>
  );
}
