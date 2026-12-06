import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { teacherAuthService } from '@/services/teacherAuthService';
import { useToast } from '@/hooks/useToast';
import {
  clearPortalSession,
  readPortalSession,
  savePortalSession,
} from '@/utils/authStorage';

export const TeacherAuthContext = createContext(null);

export function TeacherAuthProvider({ children }) {
  const [teacherUser, setTeacherUser] = useState(null);
  const [teacherToken, setTeacherToken] = useState(null);
  const [loading, setLoading] = useState(true);
  const { showToast } = useToast();

  useEffect(() => {
    const session = readPortalSession('TEACHER');
    if (session.token && session.user) {
      setTeacherToken(session.token);
      setTeacherUser(session.user);
    }
    setLoading(false);
  }, []);

  const persistSession = useCallback((data) => {
    const { accessToken, refreshToken, user } = data;
    const savedUser = savePortalSession('TEACHER', { accessToken, refreshToken, user });
    setTeacherToken(accessToken);
    setTeacherUser(savedUser);
    return savedUser;
  }, []);

  const login = useCallback(async (email, password) => {
    setLoading(true);
    try {
      const data = await teacherAuthService.login(email, password);
      const savedUser = persistSession(data);
      showToast('Successfully logged in to Teacher Portal!', 'success');
      return savedUser;
    } catch (error) {
      showToast(error.message || 'Invalid email or password.', 'error');
      throw error;
    } finally {
      setLoading(false);
    }
  }, [persistSession, showToast]);

  const googleLogin = useCallback(async (idToken, inviteToken = null) => {
    setLoading(true);
    try {
      const data = await teacherAuthService.googleLogin(idToken, inviteToken);
      const savedUser = persistSession(data);
      showToast(`Welcome to Teacher Portal, ${savedUser.fullName}!`, 'success');
      return savedUser;
    } catch (error) {
      showToast(error.message || 'Teacher Google sign-in failed.', 'error');
      throw error;
    } finally {
      setLoading(false);
    }
  }, [persistSession, showToast]);

  const logout = useCallback(async () => {
    const session = readPortalSession('TEACHER');
    await teacherAuthService.logout(session.refreshToken);
    clearPortalSession('TEACHER');
    setTeacherToken(null);
    setTeacherUser(null);
    showToast('Logged out from Teacher Portal successfully', 'info');
  }, [showToast]);

  const value = useMemo(() => ({
    user: teacherUser,
    token: teacherToken,
    loading,
    login,
    googleLogin,
    logout,
    isAuthenticated: !!teacherToken,
  }), [teacherUser, teacherToken, loading, login, googleLogin, logout]);

  return (
    <TeacherAuthContext.Provider value={value}>
      {children}
    </TeacherAuthContext.Provider>
  );
}

export function useTeacherAuth() {
  const context = useContext(TeacherAuthContext);
  if (!context) {
    throw new Error('useTeacherAuth must be used within a TeacherAuthProvider');
  }
  return context;
}
