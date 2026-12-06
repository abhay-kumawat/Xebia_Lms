import api, { extractApiErrorMessage } from '@/services/api';

function extractErrorMessage(err, fallback) {
  return extractApiErrorMessage(err, fallback);
}

export const teacherAuthService = {
  googleLogin: async (idToken, inviteToken = null) => {
    try {
      const payload = { idToken, portal: 'TEACHER' };
      if (inviteToken) payload.inviteToken = inviteToken;
      const response = await api.post('/auth/google', payload);
      return response.data.data;
    } catch (err) {
      const error = new Error(extractErrorMessage(err, 'Teacher Google Sign-In failed.'));
      error.status = err?.response?.status;
      throw error;
    }
  },

  login: async (email, password) => {
    try {
      const response = await api.post('/auth/login', {
        email: email.trim().toLowerCase(),
        password,
        portal: 'TEACHER',
      });
      return response.data.data;
    } catch (err) {
      const error = new Error(extractErrorMessage(err, 'Invalid email or password.'));
      error.status = err?.response?.status;
      throw error;
    }
  },

  logout: async (refreshToken) => {
    try {
      await api.post('/auth/logout', refreshToken ? { refreshToken } : {});
    } catch {
      // Ignore client logout network failure
    }
  },
};
