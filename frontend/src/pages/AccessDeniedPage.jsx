import React from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { ShieldAlert, ArrowLeft, LayoutGrid, LogOut } from 'lucide-react';
import Logo from '@/components/common/Logo';
import { clearPortalSession, readActiveSession } from '@/utils/authStorage';

export default function AccessDeniedPage() {
  const location = useLocation();
  const navigate = useNavigate();
  const state = location.state || {};
  const active = readActiveSession();

  const message = state.message || "You don't have permission to access this portal.";
  const attemptedPortal = state.attemptedPortal;
  const userRole = active?.user?.role;

  const homeRoute =
    userRole === 'ADMIN'
      ? '/admin/dashboard'
      : userRole === 'TEACHER'
        ? '/teacher/dashboard'
        : userRole === 'STUDENT'
          ? '/student/dashboard'
          : '/portal-selector';

  const handleSwitchAccount = () => {
    clearPortalSession('ADMIN');
    clearPortalSession('TEACHER');
    clearPortalSession('STUDENT');
    navigate('/portal-selector', { replace: true });
  };

  return (
    <div
      className="flex min-h-screen flex-col text-[#171717]"
      style={{
        background:
          'radial-gradient(ellipse 80% 50% at 50% 0%, rgba(134, 25, 143, 0.07) 0%, #F8F9FC 65%)',
      }}
    >
      <header className="sticky top-0 z-40 border-b border-[#E5E7EB] bg-white/95 backdrop-blur-md">
        <div className="mx-auto flex max-w-6xl items-center justify-between px-6 py-3.5">
          <Logo />
          <Link
            to="/portal-selector"
            className="inline-flex items-center gap-2 rounded-xl border border-[#E5E7EB] bg-white px-4 py-2 text-sm font-semibold text-[#252525] transition-all hover:border-[#86198F]/40 hover:text-[#86198F]"
          >
            <LayoutGrid className="h-4 w-4" />
            <span>Portal Selector</span>
          </Link>
        </div>
      </header>

      <main className="flex flex-1 items-center justify-center px-4 py-12">
        <div className="w-full max-w-lg rounded-3xl border border-[#E5E7EB] bg-white p-8 text-center shadow-[0_20px_50px_rgba(15,23,42,0.08)] sm:p-10">
          <div className="mx-auto mb-5 flex h-16 w-16 items-center justify-center rounded-2xl bg-red-50 text-red-600 ring-1 ring-red-200">
            <ShieldAlert className="h-8 w-8" />
          </div>

          <span className="inline-flex items-center rounded-full bg-red-50 px-3 py-1 text-xs font-bold uppercase tracking-wider text-red-700">
            HTTP 403 · Access Restricted
          </span>

          <h1 className="mt-4 text-2xl font-extrabold tracking-tight text-[#171717] sm:text-3xl">
            Access Denied
          </h1>

          <p className="mt-3 text-base font-medium leading-relaxed text-[#555555]">
            {message}
          </p>

          {(attemptedPortal || active?.user) && (
            <div className="mt-6 rounded-2xl border border-[#E5E7EB] bg-[#F8F9FC] p-4 text-left text-xs text-[#555555]">
              {active?.user && (
                <div className="flex items-center justify-between gap-2">
                  <span className="font-semibold text-[#171717]">Signed in as:</span>
                  <span className="truncate font-medium">
                    {active.user.email} ({active.user.role})
                  </span>
                </div>
              )}
              {attemptedPortal && (
                <div className="mt-1.5 flex items-center justify-between gap-2">
                  <span className="font-semibold text-[#171717]">Requested Portal:</span>
                  <span className="font-bold text-[#86198F]">{attemptedPortal}</span>
                </div>
              )}
            </div>
          )}

          <div className="mt-8 flex flex-col gap-3 sm:flex-row sm:justify-center">
            <Link
              to={homeRoute}
              className="inline-flex items-center justify-center gap-2 rounded-xl bg-[#86198F] px-5 py-3 text-sm font-semibold text-white shadow-sm transition-all hover:bg-[#701a75]"
            >
              <ArrowLeft className="h-4 w-4" />
              <span>{userRole ? 'Return to My Portal' : 'Go to Portal Selector'}</span>
            </Link>

            {active?.user && (
              <button
                type="button"
                onClick={handleSwitchAccount}
                className="inline-flex items-center justify-center gap-2 rounded-xl border border-[#E5E7EB] bg-white px-5 py-3 text-sm font-semibold text-[#252525] transition-all hover:bg-slate-50"
              >
                <LogOut className="h-4 w-4" />
                <span>Sign In With Different Account</span>
              </button>
            )}
          </div>
        </div>
      </main>
    </div>
  );
}
