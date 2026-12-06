import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import {
  AlertCircle,
  CheckCircle2,
  Clock,
  Loader2,
  Mail,
  ShieldCheck,
  Sparkles,
} from 'lucide-react';
import Logo from '@/components/common/Logo';
import GoogleSignInButton from '@/components/auth/GoogleSignInButton';
import { authService } from '@/services/authService';
import { savePortalSession } from '@/utils/authStorage';
import { useToast } from '@/hooks/useToast';

export default function AcceptInvitationPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const { showToast } = useToast();
  const token = searchParams.get('token') || '';

  const [loading, setLoading] = useState(true);
  const [invitation, setInvitation] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!token) {
      setError('Missing invitation token. Please use the exact invitation link sent to your email.');
      setLoading(false);
      return;
    }

    let active = true;
    authService
      .verifyInvitation(token)
      .then((data) => {
        if (!active) return;
        setInvitation(data);
        if (data.status === 'REVOKED') {
          setError('This invitation has been revoked by an administrator.');
        } else if (data.status === 'ACCEPTED') {
          setError('This invitation has already been accepted. Please sign in directly from your portal.');
        } else if (data.status === 'EXPIRED') {
          setError('This invitation has expired. Please ask your administrator for a fresh invitation.');
        }
      })
      .catch((err) => {
        if (!active) return;
        setError(err?.response?.data?.message || 'Invitation token is invalid or could not be verified.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [token]);

  const handleGoogleAccept = async (idToken) => {
    const portal = invitation?.assignedPortal || invitation?.role || 'TEACHER';
    const res = await authService.googleLogin(idToken, portal, token);
    const { accessToken, refreshToken, user } = res.data;

    const storagePortal =
      user.role === 'ADMIN' ? 'ADMIN' : user.role === 'TEACHER' ? 'TEACHER' : 'STUDENT';
    savePortalSession(storagePortal, { accessToken, refreshToken, user });

    showToast(`Invitation accepted! Welcome, ${user.fullName}.`, 'success');
    const targetRoute =
      user.role === 'ADMIN'
        ? '/admin/dashboard'
        : user.role === 'TEACHER'
          ? '/teacher/dashboard'
          : '/student/dashboard';
    // Force full hook hydration on destination portal
    window.location.href = targetRoute;
  };

  return (
    <div
      className="flex min-h-screen flex-col text-[#171717]"
      style={{
        background:
          'radial-gradient(ellipse 80% 45% at 50% 0%, rgba(134, 25, 143, 0.08) 0%, #F8F9FC 65%)',
      }}
    >
      <header className="sticky top-0 z-40 border-b border-[#E5E7EB] bg-white/95 backdrop-blur-md">
        <div className="mx-auto flex max-w-6xl items-center justify-between px-6 py-3.5">
          <Logo />
          <Link
            to="/portal-selector"
            className="rounded-xl border border-[#E5E7EB] bg-white px-4 py-2 text-sm font-semibold text-[#252525] transition-all hover:border-[#86198F]/40 hover:text-[#86198F]"
          >
            Portal Selector
          </Link>
        </div>
      </header>

      <main className="flex flex-1 items-center justify-center px-4 py-12">
        <div className="w-full max-w-md rounded-3xl border border-[#E5E7EB] bg-white p-8 shadow-[0_20px_50px_rgba(15,23,42,0.08)]">
          <div className="mb-6 flex items-center justify-between">
            <span className="inline-flex items-center gap-1.5 rounded-full bg-[#86198F]/10 px-3 py-1 text-xs font-bold text-[#86198F]">
              <Sparkles className="h-3.5 w-3.5" />
              Portal Invitation
            </span>
            <span className="text-xs font-medium text-[#555555]">Google OAuth 2.0</span>
          </div>

          {loading ? (
            <div className="flex flex-col items-center py-10 text-center">
              <Loader2 className="h-8 w-8 animate-spin text-[#86198F]" />
              <p className="mt-3 text-sm font-medium text-[#555555]">Verifying your invitation...</p>
            </div>
          ) : error ? (
            <div className="space-y-5 text-center">
              <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-red-50 text-red-600">
                <AlertCircle className="h-7 w-7" />
              </div>
              <div>
                <h1 className="text-xl font-bold text-[#171717]">Invitation Unavailable</h1>
                <p className="mt-2 text-sm text-[#555555]">{error}</p>
              </div>
              <button
                type="button"
                onClick={() => navigate('/portal-selector')}
                className="w-full rounded-xl bg-[#86198F] px-5 py-3 text-sm font-semibold text-white transition-all hover:bg-[#701a75]"
              >
                Go to Portal Selector
              </button>
            </div>
          ) : (
            <div className="space-y-6">
              <div>
                <h1 className="text-2xl font-extrabold tracking-tight text-[#171717]">
                  You&apos;re invited to Xebia Academy
                </h1>
                <p className="mt-2 text-sm text-[#555555]">
                  Sign in with your invited Google account to activate your{' '}
                  <strong className="text-[#171717]">{invitation?.role}</strong> access.
                </p>
              </div>

              <div className="space-y-2.5 rounded-2xl border border-[#E5E7EB] bg-[#F8F9FC] p-4 text-sm">
                <div className="flex items-center justify-between gap-2">
                  <span className="flex items-center gap-1.5 text-[#555555]">
                    <Mail className="h-4 w-4 text-[#86198F]" /> Invited Email
                  </span>
                  <span className="font-semibold text-[#171717]">{invitation?.email}</span>
                </div>
                <div className="flex items-center justify-between gap-2">
                  <span className="flex items-center gap-1.5 text-[#555555]">
                    <ShieldCheck className="h-4 w-4 text-[#FF6B00]" /> Assigned Role
                  </span>
                  <span className="rounded-lg bg-[#FF6B00]/10 px-2.5 py-0.5 text-xs font-bold text-[#FF6B00]">
                    {invitation?.role} · {invitation?.assignedPortal}
                  </span>
                </div>
                {invitation?.expiresAt && (
                  <div className="flex items-center justify-between gap-2 text-xs text-[#555555]">
                    <span className="flex items-center gap-1.5">
                      <Clock className="h-3.5 w-3.5" /> Expires
                    </span>
                    <span>{new Date(invitation.expiresAt).toLocaleString()}</span>
                  </div>
                )}
              </div>

              <div className="rounded-xl border border-emerald-200 bg-emerald-50/70 p-3 text-xs font-medium text-emerald-900">
                <div className="flex items-start gap-2">
                  <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600" />
                  <span>
                    Please select <strong>{invitation?.email}</strong> in the Google account chooser below.
                  </span>
                </div>
              </div>

              <GoogleSignInButton
                onCredential={handleGoogleAccept}
                buttonText="continue_with"
                portalLabel={`${invitation?.role || 'Invited'} Portal`}
              />
            </div>
          )}
        </div>
      </main>
    </div>
  );
}
