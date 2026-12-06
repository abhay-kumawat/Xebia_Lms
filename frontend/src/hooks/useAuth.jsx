import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { authService } from '@/services/authService';
import { useToast } from '@/hooks/useToast';
import {
  clearPortalSession,
  normalizeUser,
  readPortalSession,
  savePortalSession,
} from '@/utils/authStorage';

const AuthContext = createContext(null);

function extractAuthError(error, fallback = 'Authentication failed.') {
  if (error?.response?.data?.message) return error.response.data.message;
  if (error?.response?.status === 403) return 'Administrator access required.';
  if (error?.response?.status === 401) return 'Invalid email or password.';
  if (error?.message) return error.message;
  return fallback;
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [token, setToken] = useState(null);
  const [loading, setLoading] = useState(true);
  const { showToast } = useToast();

  useEffect(() => {
    const session = readPortalSession('ADMIN');
    if (session.token && session.user) {
      setToken(session.token);
      setUser(session.user);
    }
    setLoading(false);
  }, []);

  const persistSession = useCallback((payload) => {
    const { accessToken, refreshToken, user: rawUser } = payload;
    const savedUser = savePortalSession('ADMIN', { accessToken, refreshToken, user: rawUser });
    setToken(accessToken);
    setUser(savedUser);
    return savedUser;
  }, []);

  const login = useCallback(async (email, password) => {
    setLoading(true);
    try {
      const response = await authService.login(email, password, 'ADMIN');
      const savedUser = persistSession(response.data);
      showToast('Successfully logged in to Admin Portal', 'success');
      return savedUser;
    } catch (error) {
      const msg = extractAuthError(error, 'Login failed. Please check your credentials.');
      showToast(msg, 'error');
      throw error;
    } finally {
      setLoading(false);
    }
  }, [persistSession, showToast]);

  const googleLogin = useCallback(async (idToken, inviteToken = null) => {
    setLoading(true);
    try {
      const response = await authService.googleLogin(idToken, 'ADMIN', inviteToken);
      const savedUser = persistSession(response.data);
      showToast(`Signed in as ${savedUser.fullName}`, 'success');
      return savedUser;
    } catch (error) {
      const msg = extractAuthError(error, 'Google sign-in failed.');
      showToast(msg, 'error');
      throw error;
    } finally {
      setLoading(false);
    }
  }, [persistSession, showToast]);

  const refreshProfile = useCallback(async () => {
    const res = await authService.getProfile();
    if (res?.data) {
      const normalized = normalizeUser(res.data);
      setUser(normalized);
      localStorage.setItem('xebia-lms-user', JSON.stringify(normalized));
      return normalized;
    }
    return null;
  }, []);

  const logout = useCallback(async () => {
    const session = readPortalSession('ADMIN');
    await authService.logout(session.refreshToken);
    clearPortalSession('ADMIN');
    setToken(null);
    setUser(null);
    showToast('Logged out successfully', 'info');
  }, [showToast]);

  const value = useMemo(() => ({
    user,
    token,
    loading,
    login,
    googleLogin,
    refreshProfile,
    logout,
    isAuthenticated: !!token,
  }), [user, token, loading, login, googleLogin, refreshProfile, logout]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}
