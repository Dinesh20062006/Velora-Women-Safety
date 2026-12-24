import React, { createContext, useCallback, useEffect, useState } from 'react';
import { authService } from '../services/authService';

export const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem('velora_token') || '');
  const [user, setUser] = useState(() => {
    try {
      const raw = localStorage.getItem('velora_user');
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  });
  const [pendingAuth, setPendingAuth] = useState(() => {
    try {
      const raw = sessionStorage.getItem('velora_pending_auth');
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  });
  const [loading, setLoading] = useState(false);

  const saveSession = useCallback((newToken, newUser) => {
    localStorage.setItem('velora_token', newToken);
    localStorage.setItem('velora_user', JSON.stringify(newUser));
    sessionStorage.removeItem('velora_pending_auth');
    setToken(newToken);
    setUser(newUser);
    setPendingAuth(null);
  }, []);

  const setPendingOtp = useCallback((info) => {
    sessionStorage.setItem('velora_pending_auth', JSON.stringify(info));
    setPendingAuth(info);
  }, []);

  const logout = useCallback(async () => {
    try {
      if (token) await authService.logout();
    } catch {
      // Proceed with client logout even if token expired
    }
    localStorage.removeItem('velora_token');
    localStorage.removeItem('velora_user');
    sessionStorage.removeItem('velora_pending_auth');
    setToken('');
    setUser(null);
    setPendingAuth(null);
  }, [token]);

  useEffect(() => {
    if (!token) return;
    setLoading(true);
    authService
      .me()
      .then((res) => {
        if (res?.authenticated && res?.user) {
          setUser(res.user);
          localStorage.setItem('velora_user', JSON.stringify(res.user));
        }
      })
      .catch((err) => {
        if (err.status === 401) {
          localStorage.removeItem('velora_token');
          localStorage.removeItem('velora_user');
          setToken('');
          setUser(null);
        }
      })
      .finally(() => setLoading(false));
  }, [token]);

  return (
    <AuthContext.Provider
      value={{
        token,
        user,
        isAuthenticated: Boolean(token && user),
        isAdmin: user?.role === 'ADMIN',
        isPolice: user?.role === 'POLICE',
        pendingAuth,
        setPendingOtp,
        saveSession,
        logout,
        loading,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}
