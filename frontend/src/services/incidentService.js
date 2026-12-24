import apiClient, { API_BASE_URL } from './apiClient';

export const incidentService = {
  list: (params = {}) => apiClient.get('/incidents', { params }),
  zones: () => apiClient.get('/incidents/zones'),
  getById: (id) => apiClient.get(`/incidents/${encodeURIComponent(id)}`),
  create: (formData) =>
    apiClient.post('/incidents', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    }),
  createJson: (payload) => apiClient.post('/incidents/json', payload),
  updateStatus: (id, status, adminNotes = '') =>
    apiClient.patch(`/incidents/${encodeURIComponent(id)}/status`, { status, adminNotes }),
  attachmentUrl: (attachmentId) => `${API_BASE_URL}/incidents/attachments/${attachmentId}`,
};
