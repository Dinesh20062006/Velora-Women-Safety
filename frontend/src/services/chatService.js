import apiClient from './apiClient';

export const chatService = {
  send: (payload) => apiClient.post('/chat', payload),
  conversations: (phone) => apiClient.get(`/chat/conversations/${encodeURIComponent(phone)}`),
  history: (phone) => apiClient.get(`/chat/history/${encodeURIComponent(phone)}`),
};
