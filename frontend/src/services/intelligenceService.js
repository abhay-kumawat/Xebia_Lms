import api from './api';

const unwrap = (res) => res?.data?.data;

export const intelligenceService = {
  // Student Portal
  getStudentOverview: async () => {
    const res = await api.get('/student/intelligence/overview');
    return unwrap(res);
  },

  getStudentSkillPassport: async () => {
    const res = await api.get('/student/intelligence/skill-passport');
    return unwrap(res);
  },

  getStudentLearningPath: async () => {
    const res = await api.get('/student/intelligence/learning-path');
    return unwrap(res) || [];
  },

  downloadMySkillPassportPdf: async () => {
    const res = await api.get('/student/intelligence/skill-passport/pdf', { responseType: 'blob' });
    return res.data;
  },

  // Teacher Portal
  getTeacherDashboard: async () => {
    const res = await api.get('/teacher/intelligence/dashboard');
    return unwrap(res);
  },

  getTeacherStudentReport: async (studentId) => {
    const res = await api.get(`/teacher/intelligence/students/${studentId}`);
    return unwrap(res);
  },

  getTeacherStudentSkillPassport: async (studentId) => {
    const res = await api.get(`/teacher/intelligence/students/${studentId}/skill-passport`);
    return unwrap(res);
  },

  downloadTeacherStudentPassportPdf: async (studentId) => {
    const res = await api.get(`/teacher/intelligence/students/${studentId}/skill-passport/pdf`, {
      responseType: 'blob',
    });
    return res.data;
  },

  // Admin Portal
  getAdminOverview: async () => {
    const res = await api.get('/admin/intelligence/overview');
    return unwrap(res);
  },

  getAdminStudentReport: async (studentId) => {
    const res = await api.get(`/admin/intelligence/students/${studentId}`);
    return unwrap(res);
  },

  downloadAdminStudentPassportPdf: async (studentId) => {
    const res = await api.get(`/admin/intelligence/students/${studentId}/skill-passport/pdf`, {
      responseType: 'blob',
    });
    return res.data;
  },
};
