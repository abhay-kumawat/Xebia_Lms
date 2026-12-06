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
  timeout: 65000,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
});

export function extractApiErrorMessage(err, fallback = 'Something went wrong. Please try again.') {
  if (err?.response?.data?.message) {
    return err.response.data.message;
  }
  if (err?.response?.status) {
    return `Server error (${err.response.status}). Please try again.`;
  }
  if (err?.code === 'ERR_NETWORK' || (!err?.response && err?.request)) {
    return `Cannot reach the LMS server at ${api.defaults.baseURL}. If the backend is waking up from sleep, please wait 30 seconds and try again.`;
  }
  return err?.message || fallback;
}

function isColdStartRetryable(config, error) {
  if (!config) return false;
  const method = (config.method || 'get').toLowerCase();
  const url = config.url || '';
  const safeAuthPost =
    method === 'post' &&
    (url.includes('/auth/login') || url.includes('/auth/google') || url.includes('/auth/portal-check'));
  if (method !== 'get' && !safeAuthPost) {
    return false;
  }
  const status = error?.response?.status;
  return error?.code === 'ERR_NETWORK' || !error?.response || status === 502 || status === 503 || status === 504;
}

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
      originalRequest &&
      !originalRequest._coldStartRetry &&
      isColdStartRetryable(originalRequest, error)
    ) {
      originalRequest._coldStartRetry = true;
      await new Promise((resolve) => setTimeout(resolve, 2500));
      return api(originalRequest);
    }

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
