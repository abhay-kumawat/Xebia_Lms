import React, { useState } from 'react';
import { GoogleLogin } from '@react-oauth/google';
import { AlertCircle, Loader2 } from 'lucide-react';
import { useAuthConfig } from '@/providers';
import { extractApiErrorMessage } from '@/services/api';

function GoogleGlyph() {
  return (
    <svg className="h-4 w-4 shrink-0" viewBox="0 0 24 24" aria-hidden="true">
      <path
        fill="#4285F4"
        d="M23.745 12.27c0-.7-.06-1.4-.19-2.07H12v4.51h6.6c-.29 1.52-1.14 2.82-2.4 3.68v3.05h3.88c2.27-2.09 3.665-5.17 3.665-9.17Z"
      />
      <path
        fill="#34A853"
        d="M12 24c3.24 0 5.95-1.08 7.93-2.91l-3.88-3.05c-1.08.72-2.45 1.16-4.05 1.16-3.12 0-5.77-2.11-6.72-4.96H1.29v3.14C3.26 21.3 7.31 24 12 24Z"
      />
      <path
        fill="#FBBC05"
        d="M5.28 14.24c-.24-.72-.38-1.49-.38-2.24s.14-1.52.38-2.24V6.62H1.29C.47 8.24 0 10.06 0 12s.47 3.76 1.29 5.38l3.99-3.14Z"
      />
      <path
        fill="#EA4335"
        d="M12 4.75c1.77 0 3.35.61 4.6 1.8l3.42-3.42C17.95 1.19 15.24 0 12 0 7.31 0 3.26 2.7 1.29 6.62l3.99 3.14c.95-2.85 3.6-4.96 6.72-4.96Z"
      />
    </svg>
  );
}

/**
 * Official Google OAuth 2.0 Sign-In wrapper matching Xebia Academy LMS design.
 * Supports account selection, loading state, error banner, and setup feedback.
 */
export default function GoogleSignInButton({
  onCredential,
  buttonText = 'continue_with',
  disabled = false,
  portalLabel = 'Portal',
}) {
  const { googleEnabled, configLoaded } = useAuthConfig();
  const [submitting, setSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');

  const handleSuccess = async (credentialResponse) => {
    const idToken = credentialResponse?.credential;
    if (!idToken) {
      setErrorMessage('Google did not return an identity token. Please try again.');
      return;
    }

    setErrorMessage('');
    setSubmitting(true);
    try {
      await onCredential(idToken);
    } catch (err) {
      const msg = extractApiErrorMessage(
        err,
        'Google authentication failed. Please check your account permissions.'
      );
      setErrorMessage(msg);
    } finally {
      setSubmitting(false);
    }
  };

  const handleError = () => {
    setErrorMessage('Google Sign-In was cancelled or failed. Please select a valid Google account.');
  };

  const handleUnconfiguredClick = () => {
    setErrorMessage(
      `Google Sign-In for ${portalLabel} requires a Google OAuth Client ID. Set VITE_GOOGLE_CLIENT_ID in frontend/.env and GOOGLE_CLIENT_ID in backend/.env, then restart both servers.`
    );
  };

  const fallbackLabel =
    buttonText === 'signup_with' ? 'Sign up with Google' : 'Continue with Google';

  return (
    <div className="space-y-2.5">
      {!configLoaded ? (
        <div className="flex h-11 w-full items-center justify-center gap-2.5 rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] text-sm font-semibold text-[#555555]">
          <Loader2 className="h-4 w-4 animate-spin text-[#86198F]" />
          <span>{fallbackLabel}</span>
        </div>
      ) : googleEnabled ? (
        <div className="relative flex min-h-[44px] w-full items-center justify-center overflow-hidden rounded-xl border border-[#E5E7EB] bg-white px-2 py-1 shadow-xs transition-all hover:border-[#86198F]/40">
          {(submitting || disabled) && (
            <div className="absolute inset-0 z-10 flex items-center justify-center gap-2 bg-white/90 text-sm font-semibold text-[#171717]">
              <Loader2 className="h-4 w-4 animate-spin text-[#86198F]" />
              <span>Verifying Google account...</span>
            </div>
          )}
          <div className="flex w-full justify-center">
            <GoogleLogin
              onSuccess={handleSuccess}
              onError={handleError}
              text={buttonText}
              theme="outline"
              size="large"
              shape="rectangular"
              width="360"
              useOneTap={false}
            />
          </div>
        </div>
      ) : (
        <button
          type="button"
          disabled={disabled}
          onClick={handleUnconfiguredClick}
          className="flex h-11 w-full cursor-pointer items-center justify-center gap-3 rounded-xl border border-[#E5E7EB] bg-white px-4 text-sm font-semibold text-[#171717] shadow-xs transition-all hover:border-[#86198F]/40 hover:bg-[#F8F9FC] disabled:cursor-not-allowed disabled:opacity-60"
        >
          <GoogleGlyph />
          <span>{fallbackLabel}</span>
        </button>
      )}

      {errorMessage && (
        <div className="flex items-start gap-2 rounded-xl border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs font-medium text-red-700">
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-red-600" />
          <span>{errorMessage}</span>
        </div>
      )}
    </div>
  );
}
