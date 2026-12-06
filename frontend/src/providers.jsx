'use client';

import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { GoogleOAuthProvider } from '@react-oauth/google';
import { createContext, useContext, useEffect, useState } from 'react';
import { CatalogProvider } from '@/hooks/useCatalog';
import { ToastProvider } from '@/hooks/useToast';
import { AuthProvider } from '@/hooks/useAuth';
import { StudentAuthProvider } from '@/hooks/useStudentAuth';
import { TeacherAuthProvider } from '@/hooks/useTeacherAuth';
import { ThemeProvider } from '@/context/ThemeContext';
import { authService } from '@/services/authService';

const AuthConfigContext = createContext({
  googleClientId: '',
  googleEnabled: false,
  passwordLoginEnabled: true,
  configLoaded: false,
});

export function useAuthConfig() {
  return useContext(AuthConfigContext);
}

export function Providers({ children }) {
  const envClientId = (import.meta.env.VITE_GOOGLE_CLIENT_ID || '').trim();
  const [authConfig, setAuthConfig] = useState({
    googleClientId: envClientId,
    googleEnabled: Boolean(envClientId),
    passwordLoginEnabled: true,
    configLoaded: Boolean(envClientId),
  });

  useEffect(() => {
    let active = true;
    authService
      .getConfig()
      .then((cfg) => {
        if (!active || !cfg) return;
        const resolvedId = envClientId || (cfg.googleClientId || '').trim();
        setAuthConfig({
          googleClientId: resolvedId,
          googleEnabled: Boolean(resolvedId),
          passwordLoginEnabled: cfg.passwordLoginEnabled !== false,
          configLoaded: true,
        });
      })
      .catch(() => {
        if (active) {
          setAuthConfig((prev) => ({ ...prev, configLoaded: true }));
        }
      });
    return () => {
      active = false;
    };
  }, [envClientId]);

  const [queryClient] = useState(
    () =>
      new QueryClient({
        defaultOptions: {
          queries: { staleTime: 60 * 1000, refetchOnWindowFocus: false },
        },
      })
  );

  // GoogleOAuthProvider requires a non-empty clientId prop; GoogleSignInButton gates on googleEnabled
  const providerClientId = authConfig.googleClientId || 'unconfigured-google-client-id';

  return (
    <AuthConfigContext.Provider value={authConfig}>
      <GoogleOAuthProvider key={providerClientId} clientId={providerClientId}>
        <QueryClientProvider client={queryClient}>
          <ThemeProvider>
            <ToastProvider>
              <AuthProvider>
                <StudentAuthProvider>
                  <TeacherAuthProvider>
                    <CatalogProvider>{children}</CatalogProvider>
                  </TeacherAuthProvider>
                </StudentAuthProvider>
              </AuthProvider>
            </ToastProvider>
          </ThemeProvider>
        </QueryClientProvider>
      </GoogleOAuthProvider>
    </AuthConfigContext.Provider>
  );
}
