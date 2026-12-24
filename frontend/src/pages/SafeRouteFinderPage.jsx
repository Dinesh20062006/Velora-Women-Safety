import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Route as RouteIcon, AlertTriangle, Search } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';
import { useGeolocation } from '../hooks/useGeolocation';
import { routeService } from '../services/routeService';
import GoogleRouteMap from '../components/GoogleRouteMap';

export default function SafeRouteFinderPage() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const { coords } = useGeolocation();

  const [source, setSource] = useState('Namakkal Bus Stand');
  const [destination, setDestination] = useState('Paavai Engineering College');
  const [previewQuery, setPreviewQuery] = useState({
    source: 'Namakkal Bus Stand',
    destination: 'Paavai Engineering College',
  });
  const [placeResults, setPlaceResults] = useState({ target: '', items: [] });
  const [googleRoutes, setGoogleRoutes] = useState([]);
  const [lighting, setLighting] = useState(0.75);
  const [cctv, setCctv] = useState(0.65);
  const [crowd, setCrowd] = useState(0.6);
  const [policeProximity, setPoliceProximity] = useState(0.7);
  const [emergencyProximity, setEmergencyProximity] = useState(0.7);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const handlePlaceSearch = async (target) => {
    const q = target === 'source' ? source : destination;
    if (!q.trim()) return;
    try {
      const items = await routeService.searchPlaces(q.trim());
      setPlaceResults({ target, items: items || [] });
    } catch {
      setPlaceResults({ target, items: [] });
    }
  };

  const pickPlace = (item) => {
    const label = item.address ? `${item.name}, ${item.address}` : item.name;
    if (placeResults.target === 'source') {
      setSource(label);
      setPreviewQuery({ source: label, destination });
    } else {
      setDestination(label);
      setPreviewQuery({ source, destination: label });
    }
    setPlaceResults({ target: '', items: [] });
  };

  const handleAnalyze = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const candidateRoutes =
        googleRoutes.length > 0
          ? googleRoutes.map((gr, idx) => ({
              ...gr,
              lighting: idx === 0 ? lighting : Math.max(0.2, Number((lighting - 0.25).toFixed(2))),
              cctv: idx === 0 ? cctv : Math.max(0.15, Number((cctv - 0.2).toFixed(2))),
              crowd,
              policeProximity,
              emergencyProximity,
            }))
          : [];

      const res = await routeService.analyze({
        source,
        destination,
        userPhone: user?.phone || '',
        lighting,
        cctv,
        crowd,
        policeProximity,
        emergencyProximity,
        routes: candidateRoutes,
      });

      sessionStorage.setItem('velora_last_route_result', JSON.stringify(res));
      navigate('/routes/results', { state: { result: res } });
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="grid-2">
      <section className="card">
        <h2><RouteIcon size={20} /> Safe Route Finder</h2>
        <p className="muted">
          Search places, preview real road alternatives, and evaluate illustrative safety risk scores via the Python ML service.
        </p>

        <div className="notice notice-warn" style={{ marginBottom: 14 }}>
          <AlertTriangle size={16} />
          <span>
            Live street-lighting, CCTV, and patrol feeds are not connected; adjust corridor inputs below. Never treat risk scores as a safety guarantee.
          </span>
        </div>

        {error && <div className="notice notice-danger" style={{ marginBottom: 14 }}>{error}</div>}

        <form onSubmit={handleAnalyze}>
          <div className="form-field">
            <label>Source Location</label>
            <div className="row-actions" style={{ flexWrap: 'nowrap' }}>
              <input value={source} onChange={(e) => setSource(e.target.value)} required />
              <button type="button" className="btn btn-outline btn-sm" onClick={() => handlePlaceSearch('source')}>
                <Search size={14} /> Find
              </button>
            </div>
          </div>

          <div className="form-field">
            <label>Destination</label>
            <div className="row-actions" style={{ flexWrap: 'nowrap' }}>
              <input value={destination} onChange={(e) => setDestination(e.target.value)} required />
              <button type="button" className="btn btn-outline btn-sm" onClick={() => handlePlaceSearch('destination')}>
                <Search size={14} /> Find
              </button>
            </div>
          </div>

          {placeResults.items.length > 0 && (
            <ul className="item-list" style={{ marginBottom: 14 }}>
              {placeResults.items.map((p, idx) => (
                <li key={idx} className="item-row" style={{ padding: '8px 10px' }}>
                  <div>
                    <strong>{p.name}</strong>
                    <small>{p.address}</small>
                  </div>
                  <button type="button" className="btn btn-secondary btn-sm" onClick={() => pickPlace(p)}>Select</button>
                </li>
              ))}
            </ul>
          )}

          <div className="form-field">
            <label>Street Lighting Density ({lighting})</label>
            <input type="range" min="0" max="1" step="0.05" value={lighting} onChange={(e) => setLighting(Number(e.target.value))} />
          </div>
          <div className="form-field">
            <label>CCTV Coverage ({cctv})</label>
            <input type="range" min="0" max="1" step="0.05" value={cctv} onChange={(e) => setCctv(Number(e.target.value))} />
          </div>
          <div className="form-field">
            <label>Pedestrian Crowd Density ({crowd})</label>
            <input type="range" min="0" max="1" step="0.05" value={crowd} onChange={(e) => setCrowd(Number(e.target.value))} />
          </div>
          <div className="form-field">
            <label>Police Patrol Proximity ({policeProximity})</label>
            <input type="range" min="0" max="1" step="0.05" value={policeProximity} onChange={(e) => setPoliceProximity(Number(e.target.value))} />
          </div>
          <div className="form-field">
            <label>Emergency Services Proximity ({emergencyProximity})</label>
            <input type="range" min="0" max="1" step="0.05" value={emergencyProximity} onChange={(e) => setEmergencyProximity(Number(e.target.value))} />
          </div>

          <div className="row-actions">
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => setPreviewQuery({ source, destination })}
            >
              Preview Routes
            </button>
            <button type="submit" className="btn btn-primary" style={{ flex: 1 }} disabled={loading}>
              {loading ? 'Analyzing Routes with ML...' : 'Compare Routes & View Results'}
            </button>
          </div>
        </form>
      </section>

      <section className="card">
        <h3>Route Map Preview</h3>
        <GoogleRouteMap
          userLocation={coords}
          source={previewQuery.source}
          destination={previewQuery.destination}
          onRoutesFetched={setGoogleRoutes}
          height={420}
        />
      </section>
    </div>
  );
}
