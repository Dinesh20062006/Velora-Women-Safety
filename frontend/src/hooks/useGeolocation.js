import { useCallback, useState } from 'react';

export function useGeolocation(defaultCoords = { lat: 11.2189, lng: 78.1674 }) {
  const [coords, setCoords] = useState({ ...defaultCoords, source: 'default', error: '' });
  const [capturing, setCapturing] = useState(false);

  const capture = useCallback(() => {
    return new Promise((resolve) => {
      if (!navigator.geolocation) {
        const fallback = { ...coords, source: 'unavailable', error: 'Browser geolocation not supported.' };
        setCoords(fallback);
        resolve(fallback);
        return;
      }
      setCapturing(true);
      navigator.geolocation.getCurrentPosition(
        (pos) => {
          const next = {
            lat: Number(pos.coords.latitude.toFixed(5)),
            lng: Number(pos.coords.longitude.toFixed(5)),
            source: 'gps',
            error: '',
          };
          setCoords(next);
          setCapturing(false);
          resolve(next);
        },
        (err) => {
          const failed = {
            ...coords,
            source: 'denied',
            error: `Location permission denied or unavailable (${err.message}).`,
          };
          setCoords(failed);
          setCapturing(false);
          resolve(failed);
        },
        { enableHighAccuracy: true, timeout: 8000 }
      );
    });
  }, [coords]);

  return { coords, setCoords, capture, capturing };
}
