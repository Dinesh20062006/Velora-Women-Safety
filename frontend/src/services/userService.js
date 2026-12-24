import apiClient from './apiClient';

export const userService = {
  getProfile: (phone) => apiClient.get(`/users/${encodeURIComponent(phone)}`),
  updateProfile: (phone, payload) => apiClient.put(`/users/${encodeURIComponent(phone)}`, payload),
  getContacts: (phone) => apiClient.get(`/users/${encodeURIComponent(phone)}/contacts`),
  addContact: (phone, payload) => apiClient.post(`/users/${encodeURIComponent(phone)}/contacts`, payload),
  updateContact: (phone, id, payload) => apiClient.put(`/users/${encodeURIComponent(phone)}/contacts/${id}`, payload),
  deleteContact: (phone, id) => apiClient.delete(`/users/${encodeURIComponent(phone)}/contacts/${id}`),
};
