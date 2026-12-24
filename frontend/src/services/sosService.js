import apiClient from './apiClient';

export const sosService = {
  listAll: () => apiClient.get('/sos'),
  listByUser: (phone) => apiClient.get(`/sos/user/${encodeURIComponent(phone)}`),
  trigger: (payload) => apiClient.post('/sos', payload),
  cancel: (id) => apiClient.patch(`/sos/${id}/cancel`),
  resolve: (id) => apiClient.patch(`/sos/${id}/resolve`),
};
