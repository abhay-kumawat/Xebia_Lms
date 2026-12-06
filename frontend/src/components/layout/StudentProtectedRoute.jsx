import React from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useStudentAuth } from '@/hooks/useStudentAuth';
import { readActiveSession } from '@/utils/authStorage';

export default function StudentProtectedRoute({ children }) {
  const { isAuthenticated, user, loading } = useStudentAuth();
  const location = useLocation();

  if (loading) {
    return (
      <div className="flex h-screen w-screen items-center justify-center bg-brand-background">
        <div className="flex flex-col items-center gap-3">
          <div className="h-10 w-10 animate-spin rounded-full border-4 border-brand-primary border-t-transparent" />
          <p className="text-sm font-medium text-brand-text-secondary">Verifying student session...</p>
        </div>
      </div>
    );
  }

  if (isAuthenticated && user) {
    if (user.role !== 'STUDENT' && user.role !== 'ADMIN') {
      return (
        <Navigate
          to="/access-denied"
          state={{
            message: "You don't have permission to access this portal.",
            attemptedPortal: 'Student Portal',
          }}
          replace
        />
      );
    }
    return children;
  }

  const active = readActiveSession();
  if (active.token && active.user && active.user.role !== 'STUDENT' && active.user.role !== 'ADMIN') {
    return (
      <Navigate
        to="/access-denied"
        state={{
          message: "You don't have permission to access this portal.",
          attemptedPortal: 'Student Portal',
        }}
        replace
      />
    );
  }

  return <Navigate to="/student/login" state={{ from: location }} replace />;
}
