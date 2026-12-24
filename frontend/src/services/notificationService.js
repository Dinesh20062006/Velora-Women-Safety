import apiClient from './apiClient';

export const notificationService = {
  list: (phone) => apiClient.get('/notifications', { params: phone ? { phone } : {} }),
  unreadCount: (phone) => apiClient.get('/notifications/unread-count', { params: { phone } }),
  markRead: (id) => apiClient.patch(`/notifications/${id}/read`),
  markAllRead: (phone) => apiClient.patch('/notifications/read-all', null, { params: { phone } }),
};
