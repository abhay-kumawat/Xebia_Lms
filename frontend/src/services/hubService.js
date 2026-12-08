import api from './api';

const unwrap = (res) => res?.data?.data;

export const hubService = {
  // Student Hub Endpoints
  getStudentOverview: async () => unwrap(await api.get('/student/hub/overview')),

  getStudentTimeline: async (eventType = '') => {
    const params = eventType ? { eventType } : {};
    return unwrap(await api.get('/student/hub/timeline', { params }));
  },

  getStudentKnowledgeGraph: async (courseId = '') => {
    const params = courseId ? { courseId } : {};
    return unwrap(await api.get('/student/hub/knowledge-graph', { params }));
  },

  getStudentSkills: async () => unwrap(await api.get('/student/hub/skills')),

  getAssistantState: async () => unwrap(await api.get('/student/hub/assistant/state')),

  sendAssistantMessage: async (payload) => unwrap(await api.post('/student/hub/assistant/chat', payload)),

  listStudentChallenges: async ({ category = '', difficulty = '' } = {}) => {
    const params = {};
    if (category) params.category = category;
    if (difficulty) params.difficulty = difficulty;
    return unwrap(await api.get('/student/hub/challenges', { params })) || [];
  },

  registerChallenge: async (challengeId) =>
    unwrap(await api.post(`/student/hub/challenges/${challengeId}/register`, {})),

  submitChallenge: async (challengeId, payload) =>
    unwrap(await api.post(`/student/hub/challenges/${challengeId}/submit`, payload)),

  uploadChallengeDoc: async (file) => {
    const form = new FormData();
    form.append('file', file);
    return unwrap(
      await api.post('/student/hub/challenges/upload-doc', form, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
    );
  },

  getStudentChallengeLeaderboard: async () =>
    unwrap(await api.get('/student/hub/challenges/leaderboard')) || [],

  getCareerReadiness: async () => unwrap(await api.get('/student/hub/career-readiness')),

  selectTargetCareerRole: async (roleKey) =>
    unwrap(await api.put('/student/hub/career-readiness/target-role', { roleKey })),

  uploadResume: async (file) => {
    const form = new FormData();
    form.append('file', file);
    return unwrap(
      await api.post('/student/hub/career-readiness/resume', form, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
    );
  },

  // Teacher Hub Endpoints
  getTeacherCourseKnowledgeGraph: async (courseId) =>
    unwrap(await api.get(`/teacher/hub/courses/${courseId}/knowledge-graph`)),

  createKnowledgeTopic: async (payload) =>
    unwrap(await api.post('/teacher/hub/knowledge-graph/topics', payload)),

  createKnowledgeEdge: async (payload) =>
    unwrap(await api.post('/teacher/hub/knowledge-graph/edges', payload)),

  generateTeacherContentDrafts: async ({ courseId, file, notesText, saveTopicsToGraph = true }) => {
    const form = new FormData();
    if (file) form.append('file', file);
    if (notesText) form.append('notesText', notesText);
    form.append('saveTopicsToGraph', String(saveTopicsToGraph));
    return unwrap(
      await api.post(`/teacher/hub/courses/${courseId}/ai-generate`, form, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
    );
  },

  listTeacherChallenges: async () => unwrap(await api.get('/teacher/hub/challenges')) || [],

  createChallenge: async (payload) => unwrap(await api.post('/teacher/hub/challenges', payload)),

  listTeacherChallengeSubmissions: async (challengeId = '') => {
    const params = challengeId ? { challengeId } : {};
    return unwrap(await api.get('/teacher/hub/challenges/submissions', { params })) || [];
  },

  evaluateChallengeSubmission: async (submissionId, payload) =>
    unwrap(await api.post(`/teacher/hub/challenges/submissions/${submissionId}/evaluate`, payload)),

  getTeacherChallengeLeaderboard: async () =>
    unwrap(await api.get('/teacher/hub/challenges/leaderboard')) || [],

  // Admin Hub Endpoints
  getAdminGovernance: async () => unwrap(await api.get('/admin/hub/governance')),

  updateAdminAiConfig: async (payload) => unwrap(await api.put('/admin/hub/ai-config', payload)),

  exportAdminHubReportCsv: async () => {
    const res = await api.get('/admin/hub/reports/export', { responseType: 'blob' });
    return res.data;
  },

  seedStudentDemo: async () => unwrap(await api.post('/student/hub/seed-demo', {})),
  seedTeacherDemo: async () => unwrap(await api.post('/teacher/hub/seed-demo', {})),
  seedAdminDemo: async () => unwrap(await api.post('/admin/hub/seed-demo', {})),

  formatSeedDemoError: (err, fallback = 'Unable to load demo data') => {
    const status = err?.response?.status;
    const msg = err?.response?.data?.message || err?.message || '';
    if (status === 404 || msg.includes('No static resource')) {
      return 'Backend demo loader endpoint is still deploying on Render (currently on an older build). Wait 2-3 minutes or trigger Manual Deploy on Render, then retry.';
    }
    return msg || fallback;
  },
};
