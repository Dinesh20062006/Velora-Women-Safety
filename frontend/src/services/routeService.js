import apiClient from './apiClient';

export const routeService = {
  preview: (source, destination) => apiClient.get('/routes/preview', { params: { source, destination } }),
  searchPlaces: (q) => apiClient.get('/routes/places', { params: { q } }),
  analyze: (payload) => apiClient.post('/routes/analyze', payload),
  history: (phone = '') => apiClient.get('/routes/history', { params: phone ? { phone } : {} }),
};
