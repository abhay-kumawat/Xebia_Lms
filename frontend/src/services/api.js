import axios from 'axios';
import {
  STORAGE_KEYS,
  clearPortalSession,
  getActiveRefreshTokenForRequest,
  getActiveTokenForRequest,
  resolvePortalContextKey,
} from '@/utils/authStorage';

export function resolveApiBaseUrl() {
  const raw = (import.meta.env.VITE_API_URL || '/api').trim().replace(/\/+$/, '');
  if (raw === '/api' || raw.endsWith('/api')) return raw;
  return `${raw}/api`;
}

const api = axios.create({
  baseURL: resolveApiBaseUrl(),
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
});

function isPublicRoute(pathname = window.location.pathname) {
  if (pathname.startsWith('/verify-certificate')) return true;
  return PUBLIC_PATHS.has(pathname);
}

const PUBLIC_PATHS = new Set([
  '/',
  '/portal-selector',
  '/accept-invitation',
  '/access-denied',
  '/verify-certificate',
  '/admin/login',
  '/student/login',
  '/student/register',
  '/teacher/login',
]);

function isAuthEndpoint(url = '') {
  return (
    url.includes('/auth/google') ||
    url.includes('/auth/login') ||
    url.includes('/auth/register') ||
    url.includes('/auth/refresh') ||
    url.includes('/auth/logout')
  );
}

// Request Interceptor: Attach active access token (HttpOnly cookies are also sent automatically)
api.interceptors.request.use(
  (config) => {
    const token = getActiveTokenForRequest();
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

// Response Interceptor: Refresh expired JWTs automatically on protected routes
api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;
    const portalKey = resolvePortalContextKey();

    if (
      error.response?.status === 401 &&
      originalRequest &&
      !originalRequest._retry &&
      !isAuthEndpoint(originalRequest.url || '')
    ) {
      originalRequest._retry = true;
      const refreshToken = getActiveRefreshTokenForRequest();

      if (refreshToken) {
        try {
          const res = await axios.post(
            `${api.defaults.baseURL}/auth/refresh`,
            { refreshToken },
            { withCredentials: true }
          );
          const { accessToken } = res.data.data;
          localStorage.setItem(STORAGE_KEYS[portalKey].token, accessToken);
          localStorage.setItem('xebia-active-token', accessToken);
          originalRequest.headers.Authorization = `Bearer ${accessToken}`;
          return api(originalRequest);
        } catch (refreshError) {
          clearPortalSession(portalKey);
          if (!isPublicRoute(window.location.pathname)) {
            window.location.href = STORAGE_KEYS[portalKey].loginPath;
          }
          return Promise.reject(refreshError);
        }
      } else if (!isPublicRoute(window.location.pathname)) {
        clearPortalSession(portalKey);
        window.location.href = STORAGE_KEYS[portalKey].loginPath;
      }
    }

    return Promise.reject(error);
  }
);

export default api;
