import api from './api';

export const assessmentPlatformService = {
  // ─── Teacher Quiz Management ────────────────────────────────────────────────
  teacherListQuizzes: async () => {
    const res = await api.get('/teacher/quizzes');
    return res.data?.data || [];
  },

  teacherGetQuiz: async (quizId) => {
    const res = await api.get(`/teacher/quizzes/${quizId}`);
    return res.data?.data;
  },

  teacherCreateQuiz: async (payload) => {
    const res = await api.post('/teacher/quizzes', payload);
    return res.data?.data;
  },

  teacherUpdateQuiz: async (quizId, payload) => {
    const res = await api.put(`/teacher/quizzes/${quizId}`, payload);
    return res.data?.data;
  },

  teacherPublishQuiz: async (quizId) => {
    const res = await api.post(`/teacher/quizzes/${quizId}/publish`);
    return res.data?.data;
  },

  teacherDuplicateQuiz: async (quizId) => {
    const res = await api.post(`/teacher/quizzes/${quizId}/duplicate`);
    return res.data?.data;
  },

  teacherDeleteQuiz: async (quizId) => {
    await api.delete(`/teacher/quizzes/${quizId}`);
  },

  teacherAssignQuiz: async (quizId, payload) => {
    const res = await api.post(`/teacher/quizzes/${quizId}/assign`, payload);
    return res.data?.data;
  },

  teacherListAssignments: async () => {
    const res = await api.get('/teacher/assignments');
    return res.data?.data || [];
  },

  teacherListStudents: async () => {
    const res = await api.get('/teacher/students/directory');
    return res.data?.data || [];
  },

  teacherListGroups: async () => {
    const res = await api.get('/teacher/groups');
    return res.data?.data || [];
  },

  teacherCreateGroup: async (payload) => {
    const res = await api.post('/teacher/groups', payload);
    return res.data?.data;
  },

  teacherUploadQuestionAttachment: async (file) => {
    const formData = new FormData();
    formData.append('file', file);
    const res = await api.post('/media/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return res.data?.data;
  },

  // ─── Teacher Evaluation Center ──────────────────────────────────────────────
  teacherGetEvaluationStats: async () => {
    const res = await api.get('/teacher/evaluations/stats');
    return res.data?.data;
  },

  teacherListSubmissions: async (quizId = '', status = '') => {
    const params = {};
    if (quizId) params.quizId = quizId;
    if (status) params.status = status;
    const res = await api.get('/teacher/evaluations/submissions', { params });
    return res.data?.data || [];
  },

  teacherGetSubmissionDetail: async (attemptId) => {
    const res = await api.get(`/teacher/evaluations/submissions/${attemptId}`);
    return res.data?.data;
  },

  teacherEvaluateSubmission: async (attemptId, payload) => {
    const res = await api.post(`/teacher/evaluations/submissions/${attemptId}`, payload);
    return res.data?.data;
  },

  teacherPublishResult: async (attemptId) => {
    const res = await api.post(`/teacher/evaluations/submissions/${attemptId}/publish`);
    return res.data?.data;
  },

  teacherIssueCertificate: async (attemptId) => {
    const res = await api.post(`/teacher/evaluations/submissions/${attemptId}/issue-certificate`);
    return res.data?.data;
  },

  // ─── Student Quiz & Certificate APIs ────────────────────────────────────────
  studentListAssignedQuizzes: async () => {
    const res = await api.get('/student/quizzes');
    return res.data?.data || [];
  },

  studentStartOrResumeAttempt: async (quizId) => {
    const res = await api.post(`/student/quizzes/${quizId}/start`);
    return res.data?.data;
  },

  studentSaveAnswer: async (attemptId, payload) => {
    const res = await api.put(`/student/attempts/${attemptId}/answers`, payload);
    return res.data?.data;
  },

  studentUploadAnswerFile: async (attemptId, file) => {
    const formData = new FormData();
    formData.append('file', file);
    const res = await api.post(`/student/attempts/${attemptId}/upload`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return res.data?.data;
  },

  studentSubmitAttempt: async (attemptId, payload) => {
    const res = await api.post(`/student/attempts/${attemptId}/submit`, payload || {});
    return res.data?.data;
  },

  studentGetAttempt: async (attemptId) => {
    const res = await api.get(`/student/attempts/${attemptId}`);
    return res.data?.data;
  },

  studentListCertificates: async () => {
    const res = await api.get('/student/certificates');
    return res.data?.data || { certificates: [], stats: {} };
  },

  studentDownloadCertificatePdf: async (certificateId) => {
    const res = await api.get(`/student/certificates/${encodeURIComponent(certificateId)}/pdf`, {
      responseType: 'blob',
    });
    const blob = new Blob([res.data], { type: 'application/pdf' });
    const url = window.URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', `Xebia-Certificate-${certificateId}.pdf`);
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.URL.revokeObjectURL(url);
  },

  // ─── Public Certificate Verification ────────────────────────────────────────
  verifyCertificatePublic: async (certificateId) => {
    const res = await api.get(`/certificates/verify/${encodeURIComponent(certificateId.trim())}`);
    return res.data?.data;
  },

  // ─── Notifications ──────────────────────────────────────────────────────────
  listNotifications: async () => {
    const res = await api.get('/notifications');
    return res.data?.data || { notifications: [], unreadCount: 0 };
  },

  markNotificationRead: async (id) => {
    const res = await api.patch(`/notifications/${id}/read`);
    return res.data?.data;
  },

  markAllNotificationsRead: async () => {
    await api.post('/notifications/read-all');
  },

  deleteNotification: async (id) => {
    await api.delete(`/notifications/${id}`);
  },

  // ─── Admin Assessment & Certificate Governance ──────────────────────────────
  adminGetAssessmentStats: async () => {
    const res = await api.get('/admin/assessments/stats');
    return res.data?.data;
  },

  adminListQuizzes: async () => {
    const res = await api.get('/admin/assessments/quizzes');
    return res.data?.data || [];
  },

  adminListAssignments: async () => {
    const res = await api.get('/admin/assessments/assignments');
    return res.data?.data || [];
  },

  adminListSubmissions: async () => {
    const res = await api.get('/admin/assessments/submissions');
    return res.data?.data || [];
  },

  adminListCertificates: async () => {
    const res = await api.get('/admin/certificates');
    return res.data?.data || [];
  },

  adminRevokeCertificate: async (certificateId, reason) => {
    const res = await api.post(`/admin/certificates/${encodeURIComponent(certificateId)}/revoke`, { reason });
    return res.data?.data;
  },

  adminReissueCertificate: async (certificateId) => {
    const res = await api.post(`/admin/certificates/${encodeURIComponent(certificateId)}/reissue`);
    return res.data?.data;
  },

  adminListTemplates: async () => {
    const res = await api.get('/admin/certificate-templates');
    return res.data?.data || [];
  },

  adminSaveTemplate: async (id, payload) => {
    const res = id
      ? await api.put(`/admin/certificate-templates/${id}`, payload)
      : await api.post('/admin/certificate-templates', payload);
    return res.data?.data;
  },

  adminGetPolicies: async () => {
    const res = await api.get('/admin/policies');
    return res.data?.data;
  },

  adminUpdatePolicies: async (payload) => {
    const res = await api.put('/admin/policies', payload);
    return res.data?.data;
  },

  adminListAuditLogs: async (page = 0, size = 25) => {
    const res = await api.get('/admin/audit-logs', { params: { page, size } });
    return res.data?.data;
  },
};
