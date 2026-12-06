import api, { extractApiErrorMessage } from '@/services/api';

function extractErrorMessage(err, fallback) {
  return extractApiErrorMessage(err, fallback);
}

export const studentAuthService = {
  googleLogin: async (idToken, inviteToken = null) => {
    try {
      const payload = { idToken, portal: 'STUDENT' };
      if (inviteToken) payload.inviteToken = inviteToken;
      const response = await api.post('/auth/google', payload);
      return response.data.data;
    } catch (err) {
      const error = new Error(extractErrorMessage(err, 'Google Sign-In failed.'));
      error.status = err?.response?.status;
      throw error;
    }
  },

  login: async (email, password) => {
    try {
      const response = await api.post('/auth/login', {
        email: email.trim().toLowerCase(),
        password,
        portal: 'STUDENT',
      });
      return response.data.data;
    } catch (err) {
      const error = new Error(extractErrorMessage(err, 'Invalid email or password.'));
      error.status = err?.response?.status;
      throw error;
    }
  },

  register: async (fullName, email, password) => {
    try {
      const response = await api.post('/auth/register', {
        fullName: fullName.trim(),
        email: email.trim().toLowerCase(),
        password,
      });
      return response.data;
    } catch (err) {
      throw new Error(extractErrorMessage(err, 'Registration failed.'));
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
