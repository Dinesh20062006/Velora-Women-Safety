import apiClient from './apiClient';

export const adminService = {
  summary: () => apiClient.get('/admin/summary'),
  users: () => apiClient.get('/admin/users'),
  updateUserRole: (phone, role) => apiClient.patch(`/admin/users/${encodeURIComponent(phone)}/role`, { role }),
  updateUserStatus: (phone, active) => apiClient.patch(`/admin/users/${encodeURIComponent(phone)}/status`, { active }),
  incidents: () => apiClient.get('/admin/incidents'),
  updateIncidentStatus: (id, status, adminNotes = '') =>
    apiClient.patch(`/admin/incidents/${encodeURIComponent(id)}/status`, { status, adminNotes }),
  markIncidentZone: (id, zone, zoneNotes = '') =>
    apiClient.put(`/admin/incidents/${encodeURIComponent(id)}/zone`, { zone, zoneNotes }),
  sos: () => apiClient.get('/admin/sos'),
  updateSosStatus: (id, status) => apiClient.patch(`/admin/sos/${encodeURIComponent(id)}/status`, { status }),
  reports: () => apiClient.get('/admin/reports'),

  listPolice: () => apiClient.get('/admin/police'),
  createPolice: (payload) => apiClient.post('/admin/police', payload),
  approvePolice: (id, accountStatus = 'APPROVED') =>
    apiClient.put(`/admin/police/${encodeURIComponent(id)}/approve`, { accountStatus }),
  assignCase: (officerId, payload) =>
    apiClient.put(`/admin/police/${encodeURIComponent(officerId)}/assign-case`, payload),
};
