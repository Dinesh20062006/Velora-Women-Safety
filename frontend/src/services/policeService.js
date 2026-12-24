import apiClient from './apiClient';

export const policeService = {
  dashboard: (lat, lng) => apiClient.get('/police/dashboard', { params: lat != null && lng != null ? { lat, lng } : {} }),
  getProfile: () => apiClient.get('/police/profile'),
  updateProfile: (payload) => apiClient.put('/police/profile', payload),

  listSos: () => apiClient.get('/police/sos'),
  nearbySos: (lat, lng, radiusKm = 50) =>
    apiClient.get('/police/sos/nearby', { params: lat != null && lng != null ? { lat, lng, radiusKm } : { radiusKm } }),
  claimSos: (id, responseNotes = '') =>
    apiClient.put(`/police/sos/${encodeURIComponent(id)}/claim`, { responseNotes }),
  getSos: (id) => apiClient.get(`/police/sos/${encodeURIComponent(id)}`),
  acknowledgeSos: (id, responseNotes = '') =>
    apiClient.put(`/police/sos/${encodeURIComponent(id)}/acknowledge`, { responseNotes }),
  updateSosStatus: (id, status, responseNotes = '') =>
    apiClient.put(`/police/sos/${encodeURIComponent(id)}/status`, { status, responseNotes }),

  listIncidents: (params = {}) => apiClient.get('/police/incidents', { params }),
  getIncident: (id) => apiClient.get(`/police/incidents/${encodeURIComponent(id)}`),
  acceptIncident: (id) => apiClient.put(`/police/incidents/${encodeURIComponent(id)}/accept`),
  updateIncidentStatus: (id, payload) =>
    apiClient.put(`/police/incidents/${encodeURIComponent(id)}/status`, payload),
  addIncidentNotes: (id, payload) =>
    apiClient.post(`/police/incidents/${encodeURIComponent(id)}/notes`, payload),

  caseHistory: (params = {}) => apiClient.get('/police/cases/history', { params }),
  listNotifications: () => apiClient.get('/police/notifications'),
  markNotificationRead: (id) => apiClient.put(`/police/notifications/${encodeURIComponent(id)}/read`),
};
