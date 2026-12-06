import React from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useTeacherAuth } from '@/hooks/useTeacherAuth';
import { readActiveSession } from '@/utils/authStorage';

export default function TeacherProtectedRoute({ children }) {
  const { isAuthenticated, user, loading } = useTeacherAuth();
  const location = useLocation();

  if (loading) {
    return (
      <div className="flex h-screen w-screen items-center justify-center bg-brand-background">
        <div className="flex flex-col items-center gap-3">
          <div className="h-10 w-10 animate-spin rounded-full border-4 border-brand-primary border-t-transparent" />
          <p className="text-sm font-medium text-brand-text-secondary">Verifying teacher session...</p>
        </div>
      </div>
    );
  }

  if (isAuthenticated && user) {
    if (user.role !== 'TEACHER' && user.role !== 'ADMIN') {
      return (
        <Navigate
          to="/access-denied"
          state={{
            message: "You don't have permission to access this portal.",
            attemptedPortal: 'Teacher Portal',
          }}
          replace
        />
      );
    }
    return children;
  }

  const active = readActiveSession();
  if (active.token && active.user && active.user.role !== 'TEACHER' && active.user.role !== 'ADMIN') {
    return (
      <Navigate
        to="/access-denied"
        state={{
          message: "You don't have permission to access this portal.",
          attemptedPortal: 'Teacher Portal',
        }}
        replace
      />
    );
  }

  return <Navigate to="/teacher/login" state={{ from: location }} replace />;
}
