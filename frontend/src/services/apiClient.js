import axios from 'axios';

const isTunnelOrLan =
  typeof window !== 'undefined' &&
  (window.location.hostname.endsWith('.trycloudflare.com') ||
    window.location.hostname.endsWith('.ngrok-free.app') ||
    /^\d+\.\d+\.\d+\.\d+$/.test(window.location.hostname));

export const API_BASE_URL = isTunnelOrLan
  ? '/api'
  : import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 45000,
});

apiClient.interceptors.request.use((config) => {
  const token = localStorage.getItem('velora_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const message =
      error?.response?.data?.message ||
      error?.response?.data?.error ||
      error?.message ||
      'Network or server error';
    const err = new Error(message);
    err.status = error?.response?.status;
    err.data = error?.response?.data;
    return Promise.reject(err);
  }
);

export default apiClient;
