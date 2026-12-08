import api from './api';

const unwrap = (res) => res?.data?.data;

export const coursePlatformService = {
  // ── Shared Categories & Media Upload ──────────────────────────────────────
  listCategories: async () => {
    const res = await api.get('/categories');
    return unwrap(res) || [];
  },

  createCategory: async (payload) => {
    const res = await api.post('/categories', payload);
    return unwrap(res);
  },

  uploadMedia: async (file, category = 'course', onProgress) => {
    const formData = new FormData();
    formData.append('file', file);
    if (category) formData.append('category', category);
    const res = await api.post('/media/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 120000,
      onUploadProgress: (evt) => {
        if (onProgress && evt.total) {
          onProgress(Math.round((evt.loaded * 100) / evt.total));
        }
      },
    });
    return unwrap(res);
  },

  deleteLocalMedia: async (storageKey) => {
    if (!storageKey) return;
    await api.delete('/media/local', { params: { storageKey } });
  },

  // ── Teacher Course Management & Builder ───────────────────────────────────
  listTeacherCourses: async (status = 'ALL') => {
    const res = await api.get('/teacher/courses', { params: { status } });
    return unwrap(res) || [];
  },

  getTeacherCourseAnalytics: async () => {
    const res = await api.get('/teacher/courses/analytics');
    return unwrap(res);
  },

  listStudentDirectory: async () => {
    const res = await api.get('/teacher/courses/students-directory');
    return unwrap(res) || [];
  },

  getTeacherCourseDetail: async (courseId) => {
    const res = await api.get(`/teacher/courses/${courseId}`);
    return unwrap(res);
  },

  createCourse: async (payload) => {
    const res = await api.post('/teacher/courses', payload);
    return unwrap(res);
  },

  updateCourse: async (courseId, payload) => {
    const res = await api.put(`/teacher/courses/${courseId}`, payload);
    return unwrap(res);
  },

  updateCourseSettings: async (courseId, payload) => {
    const res = await api.put(`/teacher/courses/${courseId}/settings`, payload);
    return unwrap(res);
  },

  publishOrScheduleCourse: async (courseId, payload = {}) => {
    const res = await api.post(`/teacher/courses/${courseId}/publish`, payload);
    return unwrap(res);
  },

  archiveCourse: async (courseId) => {
    const res = await api.post(`/teacher/courses/${courseId}/archive`);
    return unwrap(res);
  },

  deleteTeacherCourse: async (courseId) => {
    await api.delete(`/teacher/courses/${courseId}`);
  },

  // Modules & Lessons
  addModule: async (courseId, payload) => {
    const res = await api.post(`/teacher/courses/${courseId}/modules`, payload);
    return unwrap(res);
  },

  updateModule: async (courseId, moduleId, payload) => {
    const res = await api.put(`/teacher/courses/${courseId}/modules/${moduleId}`, payload);
    return unwrap(res);
  },

  deleteModule: async (courseId, moduleId) => {
    await api.delete(`/teacher/courses/${courseId}/modules/${moduleId}`);
  },

  reorderModules: async (courseId, orderedIds) => {
    const res = await api.put(`/teacher/courses/${courseId}/modules/reorder`, { orderedIds });
    return unwrap(res);
  },

  addLesson: async (courseId, moduleId, payload) => {
    const res = await api.post(`/teacher/courses/${courseId}/modules/${moduleId}/lessons`, payload);
    return unwrap(res);
  },

  updateLesson: async (courseId, lessonId, payload) => {
    const res = await api.put(`/teacher/courses/${courseId}/lessons/${lessonId}`, payload);
    return unwrap(res);
  },

  deleteLesson: async (courseId, lessonId) => {
    await api.delete(`/teacher/courses/${courseId}/lessons/${lessonId}`);
  },

  reorderLessons: async (courseId, moduleId, orderedIds) => {
    const res = await api.put(`/teacher/courses/${courseId}/modules/${moduleId}/lessons/reorder`, { orderedIds });
    return unwrap(res);
  },

  // Course Assessments
  attachAssessment: async (courseId, payload) => {
    const res = await api.post(`/teacher/courses/${courseId}/assessments/attach`, payload);
    return unwrap(res);
  },

  createAndAttachAssessment: async (courseId, payload) => {
    const res = await api.post(`/teacher/courses/${courseId}/assessments/create`, payload);
    return unwrap(res);
  },

  detachAssessment: async (courseId, quizId) => {
    await api.delete(`/teacher/courses/${courseId}/assessments/${quizId}`);
  },

  // Course Enrollments (Teacher)
  listCourseEnrollments: async (courseId) => {
    const res = await api.get(`/teacher/courses/${courseId}/enrollments`);
    return unwrap(res) || [];
  },

  enrollSelectedStudents: async (courseId, studentIds) => {
    const res = await api.post(`/teacher/courses/${courseId}/enrollments/students`, { studentIds });
    return unwrap(res) || [];
  },

  inviteStudentsByEmail: async (courseId, emails, message = '') => {
    const res = await api.post(`/teacher/courses/${courseId}/enrollments/invite`, { emails, message });
    return unwrap(res) || [];
  },

  decideEnrollmentRequest: async (courseId, enrollmentId, approve, reason = '') => {
    const res = await api.post(`/teacher/courses/${courseId}/enrollments/${enrollmentId}/decision`, {
      approve,
      reason,
    });
    return unwrap(res);
  },

  removeEnrollment: async (courseId, enrollmentId) => {
    await api.delete(`/teacher/courses/${courseId}/enrollments/${enrollmentId}`);
  },

  // ── Student Catalog, Enrollment & Learning Player ─────────────────────────
  getStudentCatalog: async (params = {}) => {
    const res = await api.get('/student/courses/catalog', { params });
    return unwrap(res) || [];
  },

  getMyEnrolledCourses: async () => {
    const res = await api.get('/student/courses/my');
    return unwrap(res) || [];
  },

  getStudentCourseDetails: async (courseId) => {
    const res = await api.get(`/student/courses/${courseId}`);
    return unwrap(res);
  },

  enrollInCourse: async (courseId, message = '') => {
    const res = await api.post(`/student/courses/${courseId}/enroll`, { message });
    return unwrap(res);
  },

  getLearningPlayer: async (courseId) => {
    const res = await api.get(`/student/courses/${courseId}/learn`);
    return unwrap(res);
  },

  updateLessonProgress: async (courseId, lessonId, payload) => {
    const res = await api.post(`/student/courses/${courseId}/lessons/${lessonId}/progress`, payload);
    return unwrap(res);
  },

  // ── Admin Course Governance ───────────────────────────────────────────────
  getAdminCourseOverview: async () => {
    const res = await api.get('/admin/courses-governance/overview');
    return unwrap(res);
  },

  approveCourse: async (courseId) => {
    const res = await api.post(`/admin/courses-governance/${courseId}/approve`);
    return unwrap(res);
  },

  rejectCourse: async (courseId, reason) => {
    const res = await api.post(`/admin/courses-governance/${courseId}/reject`, { reason });
    return unwrap(res);
  },

  activateCourse: async (courseId) => {
    const res = await api.post(`/admin/courses-governance/${courseId}/activate`);
    return unwrap(res);
  },

  deactivateCourse: async (courseId) => {
    const res = await api.post(`/admin/courses-governance/${courseId}/deactivate`);
    return unwrap(res);
  },

  archiveAdminCourse: async (courseId) => {
    const res = await api.post(`/admin/courses-governance/${courseId}/archive`);
    return unwrap(res);
  },

  updateCourseApprovalPolicy: async (requireAdminApprovalForCourse) => {
    const res = await api.put('/admin/courses-governance/policy', { requireAdminApprovalForCourse });
    return unwrap(res);
  },

  getAdminCourseEnrollments: async (courseId) => {
    const res = await api.get(`/admin/courses-governance/${courseId}/enrollments`);
    return unwrap(res) || [];
  },

  enrollStudentsAdmin: async (courseId, studentIds) => {
    const res = await api.post(`/admin/courses-governance/${courseId}/enrollments/students`, { studentIds });
    return unwrap(res) || [];
  },

  removeAdminEnrollment: async (courseId, enrollmentId) => {
    await api.delete(`/admin/courses-governance/${courseId}/enrollments/${enrollmentId}`);
  },
};
