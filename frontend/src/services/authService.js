import api from './api';

export const authService = {
  getConfig: async () => {
    const response = await api.get('/auth/config');
    return response.data?.data || {};
  },

  googleLogin: async (idToken, portal = 'ADMIN', inviteToken = null) => {
    const payload = { idToken, portal };
    if (inviteToken) payload.inviteToken = inviteToken;
    const response = await api.post('/auth/google', payload);
    return response.data;
  },

  login: async (email, password, portal = 'ADMIN') => {
    const response = await api.post('/auth/login', {
      email: email.trim().toLowerCase(),
      password,
      portal,
    });
    return response.data;
  },

  refresh: async (refreshToken) => {
    const response = await api.post('/auth/refresh', { refreshToken });
    return response.data;
  },

  logout: async (refreshToken) => {
    try {
      await api.post('/auth/logout', refreshToken ? { refreshToken } : {});
    } catch {
      // Ignore network/expired errors during client logout
    }
  },

  getProfile: async () => {
    const response = await api.get('/auth/me');
    return response.data;
  },

  verifyPortalAccess: async (portal) => {
    const response = await api.post('/auth/portal-check', { portal });
    return response.data;
  },

  verifyInvitation: async (token) => {
    const response = await api.get('/auth/invitations/verify', { params: { token } });
    return response.data?.data;
  },
};
