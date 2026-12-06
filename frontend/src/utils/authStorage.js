export const STORAGE_KEYS = {
  ADMIN: {
    token: 'xebia-lms-token',
    refreshToken: 'xebia-lms-refresh-token',
    user: 'xebia-lms-user',
    loginPath: '/admin/login',
  },
  STUDENT: {
    token: 'xebia-student-token',
    refreshToken: 'xebia-student-refresh-token',
    user: 'xebia-student-user',
    loginPath: '/student/login',
  },
  TEACHER: {
    token: 'xebia-teacher-token',
    refreshToken: 'xebia-teacher-refresh-token',
    user: 'xebia-teacher-user',
    loginPath: '/teacher/login',
  },
};

export function resolvePortalContextKey(pathname = window.location.pathname) {
  if (pathname.startsWith('/student')) return 'STUDENT';
  if (pathname.startsWith('/teacher')) return 'TEACHER';
  return 'ADMIN';
}

export function normalizeUser(rawUser) {
  if (!rawUser) return null;
  const normalizedRole = rawUser.role ? String(rawUser.role).toUpperCase() : 'STUDENT';
  const normalizedPortal = rawUser.assignedPortal
    ? String(rawUser.assignedPortal).toUpperCase()
    : normalizedRole;

  return {
    ...rawUser,
    role: normalizedRole,
    assignedPortal: normalizedPortal,
    avatar: rawUser.profilePicture || rawUser.avatar || '',
    profilePicture: rawUser.profilePicture || rawUser.avatar || '',
  };
}

export function savePortalSession(portalKey, { accessToken, refreshToken, user }) {
  const keys = STORAGE_KEYS[portalKey] || STORAGE_KEYS.ADMIN;
  const cleanUser = normalizeUser(user);

  if (accessToken) localStorage.setItem(keys.token, accessToken);
  if (refreshToken) localStorage.setItem(keys.refreshToken, refreshToken);
  if (cleanUser) localStorage.setItem(keys.user, JSON.stringify(cleanUser));

  // Track last active global identity so cross-portal RBAC checks know who is currently signed in
  if (accessToken) localStorage.setItem('xebia-active-token', accessToken);
  if (refreshToken) localStorage.setItem('xebia-active-refresh-token', refreshToken);
  if (cleanUser) localStorage.setItem('xebia-active-user', JSON.stringify(cleanUser));

  return cleanUser;
}

export function readPortalSession(portalKey) {
  const keys = STORAGE_KEYS[portalKey] || STORAGE_KEYS.ADMIN;
  const token = localStorage.getItem(keys.token);
  const rawUser = localStorage.getItem(keys.user);
  let user = null;
  if (rawUser) {
    try {
      user = normalizeUser(JSON.parse(rawUser));
    } catch {
      localStorage.removeItem(keys.user);
    }
  }
  return { token, user, refreshToken: localStorage.getItem(keys.refreshToken) };
}

export function readActiveSession() {
  const token = localStorage.getItem('xebia-active-token');
  const rawUser = localStorage.getItem('xebia-active-user');
  if (token && rawUser) {
    try {
      return { token, user: normalizeUser(JSON.parse(rawUser)) };
    } catch {
      // fall through
    }
  }
  for (const key of ['ADMIN', 'TEACHER', 'STUDENT']) {
    const session = readPortalSession(key);
    if (session.token && session.user) {
      return session;
    }
  }
  return { token: null, user: null };
}

export function clearPortalSession(portalKey) {
  const keys = STORAGE_KEYS[portalKey] || STORAGE_KEYS.ADMIN;
  const portalToken = localStorage.getItem(keys.token);
  localStorage.removeItem(keys.token);
  localStorage.removeItem(keys.refreshToken);
  localStorage.removeItem(keys.user);

  if (portalToken && localStorage.getItem('xebia-active-token') === portalToken) {
    localStorage.removeItem('xebia-active-token');
    localStorage.removeItem('xebia-active-refresh-token');
    localStorage.removeItem('xebia-active-user');
  }
}

export function getActiveTokenForRequest(pathname = window.location.pathname) {
  const ctxKey = resolvePortalContextKey(pathname);
  const primary = localStorage.getItem(STORAGE_KEYS[ctxKey].token);
  if (primary) return primary;
  return (
    localStorage.getItem('xebia-active-token') ||
    localStorage.getItem(STORAGE_KEYS.ADMIN.token) ||
    localStorage.getItem(STORAGE_KEYS.TEACHER.token) ||
    localStorage.getItem(STORAGE_KEYS.STUDENT.token)
  );
}

export function getActiveRefreshTokenForRequest(pathname = window.location.pathname) {
  const ctxKey = resolvePortalContextKey(pathname);
  return (
    localStorage.getItem(STORAGE_KEYS[ctxKey].refreshToken) ||
    localStorage.getItem('xebia-active-refresh-token') ||
    null
  );
}
