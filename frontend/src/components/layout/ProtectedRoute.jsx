import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '@/hooks/useAuth';
import { readActiveSession } from '@/utils/authStorage';

export default function ProtectedRoute({ children }) {
  const { isAuthenticated, user, loading } = useAuth();
  const location = useLocation();

  if (loading) {
    return (
      <div className="flex h-screen w-screen items-center justify-center bg-brand-background">
        <div className="flex flex-col items-center gap-3">
          <div className="h-10 w-10 animate-spin rounded-full border-4 border-brand-primary border-t-transparent" />
          <p className="text-sm font-medium text-brand-text-secondary">Verifying administrator access...</p>
        </div>
      </div>
    );
  }

  if (isAuthenticated && user) {
    if (user.role !== 'ADMIN') {
      return (
        <Navigate
          to="/access-denied"
          state={{
            message: 'Administrator access required.',
            attemptedPortal: 'Admin Dashboard',
          }}
          replace
        />
      );
    }
    return children;
  }

  // If user is authenticated in another portal (e.g. Student or Teacher), enforce strict RBAC 403 UI
  const active = readActiveSession();
  if (active.token && active.user && active.user.role !== 'ADMIN') {
    return (
      <Navigate
        to="/access-denied"
        state={{
          message: 'Administrator access required.',
          attemptedPortal: 'Admin Dashboard',
        }}
        replace
      />
    );
  }

  return <Navigate to="/admin/login" state={{ from: location }} replace />;
}
