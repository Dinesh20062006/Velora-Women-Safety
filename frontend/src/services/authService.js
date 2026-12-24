import apiClient from './apiClient';

export const authService = {
  register: (payload) => apiClient.post('/auth/register', payload),
  login: (payload) => apiClient.post('/auth/login', payload),
  forgotPassword: (phone) => apiClient.post('/auth/forgot-password', { phone }),
  resetPassword: (payload) => apiClient.post('/auth/reset-password', payload),
  sendOtp: (phone) => apiClient.post('/auth/send-otp', { phone }),
  verifyOtp: (phone, otp) => apiClient.post('/auth/verify-otp', { phone, otp }),
  policeLogin: (payload) => apiClient.post('/auth/police/login', payload),
  policeForgotPassword: (payload) => apiClient.post('/auth/police/forgot-password', payload),
  policeResetPassword: (payload) => apiClient.post('/auth/police/reset-password', payload),
  logout: () => apiClient.post('/auth/logout'),
  me: () => apiClient.get('/auth/me'),
};
