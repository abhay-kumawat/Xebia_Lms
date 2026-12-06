import api from './api';

export const adminUserService = {
  getStats: async () => {
    const response = await api.get('/admin/users/stats');
    return response.data?.data;
  },

  listUsers: async ({ search = '', role = '', status = '', portal = '', page = 0, size = 10 } = {}) => {
    const params = { page, size };
    if (search.trim()) params.search = search.trim();
    if (role) params.role = role;
    if (status) params.status = status;
    if (portal) params.portal = portal;

    const response = await api.get('/admin/users', { params });
    return response.data?.data;
  },

  getUser: async (id) => {
    const response = await api.get(`/admin/users/${id}`);
    return response.data?.data;
  },

  updateUser: async (id, payload) => {
    const response = await api.put(`/admin/users/${id}`, payload);
    return response.data?.data;
  },

  updateUserStatus: async (id, accountStatus) => {
    const response = await api.patch(`/admin/users/${id}/status`, { accountStatus });
    return response.data?.data;
  },

  updatePortalAccess: async (id, revoked) => {
    const response = await api.patch(`/admin/users/${id}/portal-access`, { revoked });
    return response.data?.data;
  },

  listInvitations: async ({ search = '', status = '', page = 0, size = 10 } = {}) => {
    const params = { page, size };
    if (search.trim()) params.search = search.trim();
    if (status) params.status = status;

    const response = await api.get('/admin/invitations', { params });
    return response.data?.data;
  },

  createInvitation: async ({ fullName, email, role = 'TEACHER', assignedPortal }) => {
    const response = await api.post('/admin/invitations', {
      fullName: fullName.trim(),
      email: email.trim().toLowerCase(),
      role,
      assignedPortal: assignedPortal || role,
    });
    return response.data?.data;
  },

  resendInvitation: async (id) => {
    const response = await api.post(`/admin/invitations/${id}/resend`);
    return response.data?.data;
  },

  revokeInvitation: async (id) => {
    const response = await api.delete(`/admin/invitations/${id}`);
    return response.data?.data;
  },
};
