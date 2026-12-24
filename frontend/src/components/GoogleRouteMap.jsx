import React, { useEffect, useRef, useState } from 'react';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import { MapPin } from 'lucide-react';
import { routeService } from '../services/routeService';
import { incidentService } from '../services/incidentService';

const ZONE_STYLE = {
  RED: { color: '#dc2626', fillColor: '#ef4444', label: 'RED ZONE (High Risk / Unsafe)' },
  YELLOW: { color: '#d97706', fillColor: '#f59e0b', label: 'YELLOW ZONE (Caution / Moderate)' },
  GREEN: { color: '#16a34a', fillColor: '#22c55e', label: 'GREEN ZONE (Safe / Verified)' },
};

export default function GoogleRouteMap({
  center = { lat: 11.2189, lng: 78.1674 },
  userLocation = null,
  source = '',
  destination = '',
  routes = [],
  markers = [],
  zones = null,
  showZones = true,
  onRoutesFetched = null,
  onPickCoords = null,
  onMarkerClick = null,
  height = 380,
}) {
  const mapElRef = useRef(null);
  const mapRef = useRef(null);
  const layerRef = useRef(null);
  const [previewRoutes, setPreviewRoutes] = useState([]);
  const [loadedZones, setLoadedZones] = useState([]);
  const [status, setStatus] = useState('Interactive Street Map Ready');

  // Initialize Leaflet map once
  useEffect(() => {
    if (!mapElRef.current || mapRef.current) return;
    const initCenter = userLocation ? [userLocation.lat, userLocation.lng] : [center.lat, center.lng];
    const map = L.map(mapElRef.current, { center: initCenter, zoom: 13 });
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap contributors',
      maxZoom: 19,
    }).addTo(map);
    const layerGroup = L.layerGroup().addTo(map);
    mapRef.current = map;
    layerRef.current = layerGroup;

    return () => {
      map.remove();
      mapRef.current = null;
      layerRef.current = null;
    };
  }, []);

  // Load marked RED / YELLOW / GREEN zones unless caller provides explicit zones array
  useEffect(() => {
    if (!showZones || zones !== null) return;
    incidentService.zones().then((res) => setLoadedZones(res || [])).catch(() => {});
  }, [showZones, zones]);

  // Attach click-to-pick listener cleanly
  useEffect(() => {
    const map = mapRef.current;
    if (!map || !onPickCoords) return;
    const handler = (e) => {
      onPickCoords({
        lat: Number(e.latlng.lat.toFixed(5)),
        lng: Number(e.latlng.lng.toFixed(5)),
      });
    };
    map.on('click', handler);
    return () => map.off('click', handler);
  }, [onPickCoords]);

  // Fetch live Google Routes v2 preview whenever source & destination change and explicit scored routes aren't passed
  useEffect(() => {
    if (routes.length > 0 || !source?.trim() || !destination?.trim()) {
      setPreviewRoutes([]);
      return;
    }
    let cancelled = false;
    setStatus('Fetching real routes from Google Routes API v2...');
    const timer = setTimeout(() => {
      routeService
        .preview(source.trim(), destination.trim())
        .then((res) => {
          if (cancelled) return;
          const fetched = res?.routes || [];
          setPreviewRoutes(fetched);
          if (onRoutesFetched) onRoutesFetched(fetched);
          setStatus(
            fetched.length > 0
              ? `Google Routes v2 Live (${fetched.length} route${fetched.length > 1 ? 's' : ''} loaded)`
              : 'Interactive Street Map (enter valid places to preview routes)'
          );
        })
        .catch(() => {
          if (!cancelled) setStatus('Interactive Street Map Ready');
        });
    }, 350);

    return () => {
      cancelled = true;
      clearTimeout(timer);
    };
  }, [source, destination, routes.length]);

  const effectiveZones = showZones ? (zones !== null ? zones : loadedZones) : [];

  // Render safety zones, polylines, start/end pins, user GPS pin, and incident/SOS markers
  useEffect(() => {
    const map = mapRef.current;
    const group = layerRef.current;
    if (!map || !group) return;
    group.clearLayers();

    const bounds = [];
    const activeRoutes = routes.length > 0 ? routes : previewRoutes;

    if (routes.length > 0) {
      setStatus(`Showing ${routes.length} scored route${routes.length > 1 ? 's' : ''}`);
    }

    // 1. Render Admin-marked Safety Zones (RED / YELLOW / GREEN)
    effectiveZones.forEach((z) => {
      const style = ZONE_STYLE[z.zone];
      if (!style || typeof z.latitude !== 'number' || typeof z.longitude !== 'number') return;
      const pos = [z.latitude, z.longitude];
      L.circle(pos, {
        radius: 450,
        color: style.color,
        weight: 2,
        fillColor: style.fillColor,
        fillOpacity: 0.28,
      })
        .bindPopup(
          `<div style="font-size:13px"><strong>${style.label}</strong><br/>` +
            `${z.location || z.title || ''}<br/>` +
            (z.trackingId ? `Ref: ${z.trackingId}<br/>` : '') +
            (z.zoneNotes ? `Notes: ${z.zoneNotes}` : '') +
            `</div>`
        )
        .addTo(group);
      L.circleMarker(pos, {
        radius: 6, color: '#ffffff', weight: 2, fillColor: style.color, fillOpacity: 1,
      }).addTo(group);
      bounds.push(pos);
    });

    // 2. Render route polylines (recommended highlighted in bold purple)
    const ordered = [...activeRoutes].sort((a, b) => (a.recommended ? 1 : 0) - (b.recommended ? 1 : 0));
    ordered.forEach((r, idx) => {
      const pts = Array.isArray(r.path) ? r.path : [];
      if (pts.length > 1) {
        const isBest = Boolean(r.recommended) || (routes.length === 0 && idx === ordered.length - 1);
        const poly = L.polyline(pts, {
          color: isBest ? '#5b21b6' : '#64748b',
          weight: isBest ? 6 : 4,
          opacity: isBest ? 0.92 : 0.7,
          dashArray: isBest ? null : '8 6',
        }).addTo(group);
        poly.bindPopup(
          `<div style="font-size:13px"><strong>${r.name || 'Route'}</strong><br/>` +
            `${r.distanceText || ''} • ${r.durationText || ''}` +
            (r.riskScore != null ? `<br/>Risk: <strong>${r.riskScore}</strong> (${r.riskCategory})` : '') +
            `</div>`
        );
        pts.forEach((pt) => bounds.push(pt));
      }

      if (typeof r.startLat === 'number' && typeof r.startLng === 'number') {
        L.circleMarker([r.startLat, r.startLng], {
          radius: 8, color: '#14532d', weight: 2, fillColor: '#22c55e', fillOpacity: 1,
        }).bindPopup(`<strong>Origin:</strong> ${source || 'Start'}`).addTo(group);
        bounds.push([r.startLat, r.startLng]);
      }
      if (typeof r.endLat === 'number' && typeof r.endLng === 'number') {
        L.circleMarker([r.endLat, r.endLng], {
          radius: 8, color: '#3b0764', weight: 2, fillColor: '#7c3aed', fillOpacity: 1,
        }).bindPopup(`<strong>Destination:</strong> ${destination || 'End'}`).addTo(group);
        bounds.push([r.endLat, r.endLng]);
      }
    });

    if (userLocation && typeof userLocation.lat === 'number' && typeof userLocation.lng === 'number') {
      const pos = [userLocation.lat, userLocation.lng];
      L.circleMarker(pos, {
        radius: 9, color: '#ffffff', weight: 3, fillColor: '#2563eb', fillOpacity: 1,
      })
        .bindPopup(`<strong>Pinned / Current Location</strong><br/>${userLocation.lat.toFixed(5)}, ${userLocation.lng.toFixed(5)}`)
        .addTo(group);
      bounds.push(pos);
    }

    markers.forEach((m) => {
      if (typeof m.lat === 'number' && typeof m.lng === 'number') {
        const pos = [m.lat, m.lng];
        const isSos = m.kind === 'SOS';
        const marker = L.circleMarker(pos, {
          radius: isSos ? 11 : 8,
          color: '#ffffff',
          weight: 2.5,
          fillColor: isSos ? '#b91c1c' : '#ea580c',
          fillOpacity: 0.95,
        }).addTo(group);
        marker.bindPopup(
          `<div style="font-size:13px"><strong>${m.label || 'Location'}</strong><br/>GPS: ${m.lat.toFixed(4)}, ${m.lng.toFixed(4)}</div>`
        );
        if (onMarkerClick) {
          marker.on('click', () => onMarkerClick(m));
        }
        bounds.push(pos);
      }
    });

    if (bounds.length > 1) {
      map.fitBounds(L.latLngBounds(bounds), { padding: [30, 30], maxZoom: 15 });
    } else if (bounds.length === 1) {
      map.setView(bounds[0], 14);
    } else if (center?.lat && center?.lng) {
      map.setView([center.lat, center.lng], 13);
    }
  }, [routes, previewRoutes, effectiveZones, markers, userLocation?.lat, userLocation?.lng, center?.lat, center?.lng]);

  return (
    <div className="map-container">
      <div className="notice notice-lavender" style={{ borderRadius: 0, justifyContent: 'space-between', flexWrap: 'wrap' }}>
        <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
          <MapPin size={16} /> <span>{status}</span>
        </span>
        <div className="row-actions" style={{ fontSize: 11, gap: 8 }}>
          {showZones && (
            <>
              <span style={{ color: '#dc2626', fontWeight: 700 }}>● Red Zone</span>
              <span style={{ color: '#d97706', fontWeight: 700 }}>● Yellow Zone</span>
              <span style={{ color: '#16a34a', fontWeight: 700 }}>● Green Zone ({effectiveZones.length})</span>
            </>
          )}
          {onPickCoords && <span className="muted">Click map to pin</span>}
        </div>
      </div>
      <div ref={mapElRef} style={{ width: '100%', height, zIndex: 1 }} />
    </div>
  );
}
