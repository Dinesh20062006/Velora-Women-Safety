import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { incidentService } from '../services/incidentService';
import StatusBadge from '../components/StatusBadge';
import LoadingSpinner from '../components/LoadingSpinner';
import GoogleRouteMap from '../components/GoogleRouteMap';

const TIMELINE = ['SUBMITTED', 'UNDER_REVIEW', 'IN_PROGRESS', 'RESOLVED'];

export default function IncidentDetailsPage() {
  const { id } = useParams();
  const [incident, setIncident] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    incidentService
      .getById(id)
      .then(setIncident)
      .catch((err) => setError(err.message));
  }, [id]);

  if (error) return <div className="notice notice-danger">{error}</div>;
  if (!incident) return <LoadingSpinner label="Loading incident details..." />;

  return (
    <div className="grid-2">
      <section className="card">
        <div className="card-header">
          <div>
            <span className="badge badge-purple">{incident.trackingId}</span>
            <h2 style={{ marginTop: 8 }}>{incident.title}</h2>
          </div>
          <StatusBadge value={incident.status} />
        </div>

        <p>{incident.description}</p>
        <p className="muted">
          <strong>Category:</strong> {incident.category} • <strong>Severity:</strong> {incident.severity}
          <br />
          <strong>Location:</strong> {incident.location}
          {incident.latitude && ` (${incident.latitude}, ${incident.longitude})`}
        </p>

        {incident.adminNotes && (
          <div className="notice notice-lavender" style={{ marginTop: 12 }}>
            <div><strong>Reviewer Notes:</strong> {incident.adminNotes}</div>
          </div>
        )}

        <h4 style={{ marginTop: 18 }}>Status Tracking</h4>
        <div className="row-actions">
          {TIMELINE.map((step) => (
            <span
              key={step}
              className={`badge ${incident.status === step ? 'badge-purple' : 'badge-submitted'}`}
              style={{ opacity: incident.status === step ? 1 : 0.6 }}
            >
              {step}
            </span>
          ))}
          {incident.status === 'REJECTED' && <StatusBadge value="REJECTED" />}
        </div>

        {incident.attachments?.length > 0 && (
          <>
            <h4 style={{ marginTop: 18 }}>Uploaded Evidence</h4>
            <div className="row-actions">
              {incident.attachments.map((att) => (
                <button
                  key={att.id}
                  type="button"
                  className="btn btn-outline btn-sm"
                  onClick={async () => {
                    const token = localStorage.getItem('velora_token');
                    const res = await fetch(incidentService.attachmentUrl(att.id), {
                      headers: token ? { Authorization: `Bearer ${token}` } : {},
                    });
                    if (!res.ok) return;
                    const blob = await res.blob();
                    const url = URL.createObjectURL(blob);
                    window.open(url, '_blank');
                  }}
                >
                  {att.fileName}
                </button>
              ))}
            </div>
          </>
        )}

        <div style={{ marginTop: 20 }}>
          <Link to="/incidents" className="btn btn-secondary btn-sm">Back to My Incidents</Link>
        </div>
      </section>

      <section className="card">
        <h3>Incident Location Map</h3>
        <GoogleRouteMap
          center={{
            lat: incident.latitude || 11.2189,
            lng: incident.longitude || 78.1674,
          }}
          markers={
            incident.latitude && incident.longitude
              ? [{ lat: incident.latitude, lng: incident.longitude, label: incident.title }]
              : []
          }
          height={340}
        />
      </section>
    </div>
  );
}
