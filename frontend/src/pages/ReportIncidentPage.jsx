import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Navigation, Search, Upload } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';
import { useGeolocation } from '../hooks/useGeolocation';
import { incidentService } from '../services/incidentService';
import { routeService } from '../services/routeService';
import GoogleRouteMap from '../components/GoogleRouteMap';

export default function ReportIncidentPage() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const { coords, setCoords, capture, capturing } = useGeolocation();

  const [category, setCategory] = useState('STREETLIGHT');
  const [severity, setSeverity] = useState('MEDIUM');
  const [title, setTitle] = useState('');
  const [location, setLocation] = useState('');
  const [places, setPlaces] = useState([]);
  const [description, setDescription] = useState('');
  const [files, setFiles] = useState([]);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleFindLocation = async () => {
    if (!location.trim()) return;
    try {
      const res = await routeService.searchPlaces(location.trim());
      setPlaces(res || []);
      if (res?.length === 1) {
        setCoords({ ...coords, lat: res[0].lat, lng: res[0].lng, source: 'place' });
      }
    } catch {
      setPlaces([]);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const formData = new FormData();
      formData.append('title', title);
      formData.append('category', category);
      formData.append('severity', severity);
      formData.append('location', location);
      formData.append('description', description);
      formData.append('latitude', String(coords.lat));
      formData.append('longitude', String(coords.lng));
      formData.append('reporterPhone', user?.phone || '');
      for (const f of files) {
        formData.append('files', f);
      }

      const created = await incidentService.create(formData);
      navigate(`/incidents/${created.id}`);
    } catch (err) {
      setError(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="grid-2">
      <section className="card">
        <h2>Report a Safety Incident</h2>
        <p className="muted">Submit a complaint with location details and optional image evidence.</p>

        {error && <div className="notice notice-danger" style={{ marginBottom: 14 }}>{error}</div>}

        <form onSubmit={handleSubmit}>
          <div className="grid-2" style={{ gap: 10 }}>
            <div className="form-field">
              <label>Category</label>
              <select value={category} onChange={(e) => setCategory(e.target.value)}>
                <option value="STREETLIGHT">Broken Streetlight</option>
                <option value="HARASSMENT">Harassment</option>
                <option value="SUSPICIOUS_ACTIVITY">Suspicious Activity</option>
                <option value="UNSAFE_AREA">Unsafe Public Area</option>
                <option value="INFRASTRUCTURE">Infrastructure Hazard</option>
              </select>
            </div>
            <div className="form-field">
              <label>Severity</label>
              <select value={severity} onChange={(e) => setSeverity(e.target.value)}>
                <option value="LOW">Low</option>
                <option value="MEDIUM">Medium</option>
                <option value="HIGH">High</option>
                <option value="CRITICAL">Critical</option>
              </select>
            </div>
          </div>

          <div className="form-field">
            <label>Incident Title</label>
            <input value={title} onChange={(e) => setTitle(e.target.value)} placeholder="Streetlight out near bus stop" required />
          </div>

          <div className="form-field">
            <label>Location / Landmark</label>
            <div className="row-actions" style={{ flexWrap: 'nowrap' }}>
              <input value={location} onChange={(e) => setLocation(e.target.value)} placeholder="Namakkal Main Bus Stand" required />
              <button type="button" className="btn btn-outline btn-sm" onClick={handleFindLocation}>
                <Search size={14} /> Locate
              </button>
            </div>
          </div>

          {places.length > 0 && (
            <ul className="item-list" style={{ marginBottom: 12 }}>
              {places.map((p, idx) => (
                <li key={idx} className="item-row" style={{ padding: '8px 10px' }}>
                  <div>
                    <strong>{p.name}</strong>
                    <small>{p.address}</small>
                  </div>
                  <button
                    type="button"
                    className="btn btn-secondary btn-sm"
                    onClick={() => {
                      setLocation(`${p.name}, ${p.address}`);
                      setCoords({ ...coords, lat: p.lat, lng: p.lng, source: 'place' });
                      setPlaces([]);
                    }}
                  >
                    Pin
                  </button>
                </li>
              ))}
            </ul>
          )}

          <div className="grid-2" style={{ gap: 10 }}>
            <div className="form-field">
              <label>Latitude</label>
              <input type="number" step="0.00001" value={coords.lat} onChange={(e) => setCoords({ ...coords, lat: Number(e.target.value) })} />
            </div>
            <div className="form-field">
              <label>Longitude</label>
              <input type="number" step="0.00001" value={coords.lng} onChange={(e) => setCoords({ ...coords, lng: Number(e.target.value) })} />
            </div>
          </div>

          <div className="form-field">
            <label>Description</label>
            <textarea value={description} onChange={(e) => setDescription(e.target.value)} placeholder="Provide clear details about the issue..." required />
          </div>

          <div className="form-field">
            <label><Upload size={14} /> Optional Incident Images (PNG/JPG/WEBP, max 5MB each)</label>
            <input type="file" accept="image/*" multiple onChange={(e) => setFiles(Array.from(e.target.files || []))} />
          </div>

          <div className="row-actions">
            <button type="button" className="btn btn-secondary" onClick={capture} disabled={capturing}>
              <Navigation size={15} /> {capturing ? 'Capturing...' : 'Use Current GPS'}
            </button>
            <button type="submit" className="btn btn-primary" disabled={submitting}>
              {submitting ? 'Submitting...' : 'Submit Incident Report'}
            </button>
          </div>
        </form>
      </section>

      <section className="card">
        <h3>Pin Incident Location</h3>
        <p className="muted">Click anywhere on the street map or search a landmark to update latitude and longitude.</p>
        <GoogleRouteMap
          userLocation={coords}
          onPickCoords={(picked) => setCoords({ ...coords, ...picked, source: 'map' })}
          height={420}
        />
      </section>
    </div>
  );
}
