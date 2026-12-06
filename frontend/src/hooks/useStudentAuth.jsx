import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { studentAuthService } from '@/services/studentAuthService';
import { useToast } from '@/hooks/useToast';
import {
  clearPortalSession,
  readPortalSession,
  savePortalSession,
} from '@/utils/authStorage';

export const StudentAuthContext = createContext(null);

export function StudentAuthProvider({ children }) {
  const [studentUser, setStudentUser] = useState(null);
  const [studentToken, setStudentToken] = useState(null);
  const [loading, setLoading] = useState(true);
  const { showToast } = useToast();

  useEffect(() => {
    const session = readPortalSession('STUDENT');
    if (session.token && session.user) {
      setStudentToken(session.token);
      setStudentUser(session.user);
    }
    setLoading(false);
  }, []);

  const persistSession = useCallback((data) => {
    const { accessToken, refreshToken, user } = data;
    const savedUser = savePortalSession('STUDENT', { accessToken, refreshToken, user });
    setStudentToken(accessToken);
    setStudentUser(savedUser);
    return savedUser;
  }, []);

  const login = useCallback(async (email, password) => {
    setLoading(true);
    try {
      const data = await studentAuthService.login(email, password);
      const savedUser = persistSession(data);
      showToast('Successfully logged in to Student Portal!', 'success');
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
      const data = await studentAuthService.googleLogin(idToken, inviteToken);
      const savedUser = persistSession(data);
      showToast(`Welcome, ${savedUser.fullName}!`, 'success');
      return savedUser;
    } catch (error) {
      showToast(error.message || 'Google sign-in failed.', 'error');
      throw error;
    } finally {
      setLoading(false);
    }
  }, [persistSession, showToast]);

  const register = useCallback(async (fullName, email, password) => {
    setLoading(true);
    try {
      const result = await studentAuthService.register(fullName, email, password);
      showToast('Account created successfully. Please sign in.', 'success');
      return result;
    } catch (error) {
      showToast(error.message || 'Registration failed.', 'error');
      throw error;
    } finally {
      setLoading(false);
    }
  }, [showToast]);

  const logout = useCallback(async () => {
    const session = readPortalSession('STUDENT');
    await studentAuthService.logout(session.refreshToken);
    clearPortalSession('STUDENT');
    setStudentToken(null);
    setStudentUser(null);
    showToast('Logged out successfully', 'info');
  }, [showToast]);

  const value = useMemo(() => ({
    user: studentUser,
    token: studentToken,
    loading,
    login,
    googleLogin,
    register,
    logout,
    isAuthenticated: !!studentToken,
  }), [studentUser, studentToken, loading, login, googleLogin, register, logout]);

  return (
    <StudentAuthContext.Provider value={value}>
      {children}
    </StudentAuthContext.Provider>
  );
}

export function useStudentAuth() {
  const context = useContext(StudentAuthContext);
  if (!context) {
    throw new Error('useStudentAuth must be used within a StudentAuthProvider');
  }
  return context;
}
