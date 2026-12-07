import React from 'react';
import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import { Providers } from './providers';
import { resolveApiBaseUrl } from '@/services/api';
import AppLayout from '@/components/layout/AppLayout';
import StudentLayout from '@/components/layout/StudentLayout';

// Features
import Dashboard from '@/pages/admin/Dashboard';
import UserManagement from '@/pages/admin/UserManagement';
import AdminAssessmentManagement from '@/pages/admin/AdminAssessmentManagement';
import CategoryManagement from '@/pages/admin/CategoryManagement';
import CategoryForm from '@/pages/admin/CategoryForm';
import MediaLibrary from '@/pages/admin/MediaLibrary';
import CourseManagement from '@/pages/admin/CourseManagement';
import AdminCourseManagement from '@/pages/admin/AdminCourseManagement';
import AdminIntelligencePage from '@/pages/admin/AdminIntelligencePage';
import CourseForm from '@/pages/admin/CourseForm';
import CourseBuilder from '@/pages/admin/CourseBuilder';

// Student Features & Pages
import StudentPortal from '@/pages/student/StudentPortal';
import StudentCoursesPage from '@/pages/student/StudentCoursesPage';
import StudentCourseCatalogPage from '@/pages/student/StudentCourseCatalogPage';
import StudentCourseDetailsPage from '@/pages/student/StudentCourseDetailsPage';
import StudentLearningPlayerPage from '@/pages/student/StudentLearningPlayerPage';
import StudentIntelligencePage from '@/pages/student/StudentIntelligencePage';
import StudentAssignmentsPage from '@/pages/student/StudentAssignmentsPage';
import StudentAssessmentsPage from '@/pages/student/StudentAssessmentsPage';
import StudentProgressPage from '@/pages/student/StudentProgressPage';
import StudentNotificationsPage from '@/pages/student/StudentNotificationsPage';
import StudentProfilePage from '@/pages/student/StudentProfilePage';
import StudentSettingsPage from '@/pages/student/StudentSettingsPage';
import StudentDiscussionPage from '@/pages/student/StudentDiscussionPage';
import StudentLeaderboardPage from '@/pages/student/StudentLeaderboardPage';

// Pages




import LoginPage from './pages/LoginPage';
import LoginSelectorPage from './pages/LoginSelectorPage';
import LandingPage from './pages/LandingPage';
import AcceptInvitationPage from './pages/AcceptInvitationPage';
import AccessDeniedPage from './pages/AccessDeniedPage';
import UploadContentPage from './pages/UploadContentPage';
import ProtectedRoute from '@/components/layout/ProtectedRoute';

// Student Auth & Pages
import StudentProtectedRoute from '@/components/layout/StudentProtectedRoute';
import StudentLoginPage from '@/pages/student/Login';
import StudentRegisterPage from '@/pages/student/Register';
import StudentForgotPasswordPage from '@/pages/student/ForgotPassword';
import StudentResetPasswordPage from '@/pages/student/ResetPassword';

// Teacher Auth, Layout, & Pages
import TeacherProtectedRoute from '@/components/layout/TeacherProtectedRoute';
import TeacherLayout from '@/components/layout/TeacherLayout';
import TeacherLoginPage from '@/pages/teacher/Login';
import TeacherDashboard from '@/pages/teacher/Dashboard';
import TeacherStudentTracker from '@/pages/teacher/StudentTracker';
import TeacherAssessments from '@/pages/teacher/TeacherAssessments';
import CreateAssignment from '@/pages/teacher/CreateAssignment';
import ImportQuizFromExcel from '@/pages/teacher/ImportQuizFromExcel';
import TeacherAnalytics from '@/pages/teacher/TeacherAnalytics';

// New Student Assessment Pages
import StudentSubmissionRunner from '@/pages/student/StudentSubmissionRunner';
import StudentQuizRunner from '@/pages/student/StudentQuizRunner';
import StudentCertificatesPage from '@/pages/student/StudentCertificatesPage';
import CertificateViewer from '@/pages/student/CertificateViewer';
import CertificateVerification from '@/pages/CertificateVerification';

// Teacher Quiz Builder & Evaluation Center
import CreateQuiz from '@/pages/teacher/CreateQuiz';
import TeacherQuizBuilderPage from '@/pages/teacher/TeacherQuizBuilderPage';
import TeacherEvaluationCenter from '@/pages/teacher/TeacherEvaluationCenter';
import TeacherCoursesPage from '@/pages/teacher/TeacherCoursesPage';
import TeacherCourseWizard from '@/pages/teacher/TeacherCourseWizard';
import TeacherCourseAnalyticsPage from '@/pages/teacher/TeacherCourseAnalyticsPage';
import TeacherCourseEnrollmentsPage from '@/pages/teacher/TeacherCourseEnrollmentsPage';
import TeacherIntelligencePage from '@/pages/teacher/TeacherIntelligencePage';

function RouteTitle({ title, children }) {
  React.useEffect(() => {
    document.title = `${title} — Xebia Academy`;
  }, [title]);
  return children;
}

export default function App() {
  React.useEffect(() => {
    const cleanUrl = resolveApiBaseUrl();
    fetch(`${cleanUrl}/status`)
      .then(res => res.json())
      .then(data => {
        if (data.database === 'connected') {
          console.log("Database connection successful");
        } else {
          console.error("Database connection failed:", data.database);
        }
        if (data.redis === 'connected') {
          console.log("Redis connection successful");
        } else {
          console.error("Redis connection failed:", data.redis);
        }
      })
      .catch(err => {
        console.error("Failed to verify database and Redis status:", err);
      });
  }, []);

  return (
    <Router>
      <Providers>
        <Routes>
          <Route path="/" element={
            <RouteTitle title="Welcome to LMS">
              <LandingPage />
            </RouteTitle>
          } />

          <Route path="/portal-selector" element={
            <RouteTitle title="Choose Portal">
              <LoginSelectorPage />
            </RouteTitle>
          } />

          <Route path="/admin/login" element={
            <RouteTitle title="Admin Login">
              <LoginPage />
            </RouteTitle>
          } />

          {/* Student Login & Auth Flow (unprotected) */}
          <Route path="/student/login" element={
            <RouteTitle title="Student Login">
              <StudentLoginPage />
            </RouteTitle>
          } />
          <Route path="/student/register" element={
            <RouteTitle title="Student Registration">
              <StudentRegisterPage />
            </RouteTitle>
          } />

          {/* Teacher Login Flow (unprotected) */}
          <Route path="/teacher/login" element={
            <RouteTitle title="Teacher Login">
              <TeacherLoginPage />
            </RouteTitle>
          } />
          <Route path="/student/forgot-password" element={
            <RouteTitle title="Forgot Password">
              <StudentForgotPasswordPage />
            </RouteTitle>
          } />
          <Route path="/student/reset-password" element={
            <RouteTitle title="Reset Password">
              <StudentResetPasswordPage />
            </RouteTitle>
          } />

          <Route path="/verify-certificate" element={
            <RouteTitle title="Verify Certificate Registration">
              <CertificateVerification />
            </RouteTitle>
          } />

          <Route path="/verify-certificate/:certificateId" element={
            <RouteTitle title="Verify Certificate">
              <CertificateVerification />
            </RouteTitle>
          } />

          <Route path="/accept-invitation" element={
            <RouteTitle title="Accept Portal Invitation">
              <AcceptInvitationPage />
            </RouteTitle>
          } />

          <Route path="/access-denied" element={
            <RouteTitle title="Access Denied">
              <AccessDeniedPage />
            </RouteTitle>
          } />

          {/* Student Protected Routes */}
          <Route path="/student/*" element={
            <StudentProtectedRoute>
              <StudentLayout>
                <Routes>
                  <Route path="dashboard" element={
                    <RouteTitle title="Student Dashboard">
                      <StudentPortal />
                    </RouteTitle>
                  } />

                  <Route path="intelligence" element={
                    <RouteTitle title="Learning Intelligence & Skill Passport">
                      <StudentIntelligencePage />
                    </RouteTitle>
                  } />

                  <Route path="courses" element={
                    <RouteTitle title="My Courses">
                      <StudentCoursesPage />
                    </RouteTitle>
                  } />

                  <Route path="catalog" element={
                    <RouteTitle title="Course Catalog">
                      <StudentCourseCatalogPage />
                    </RouteTitle>
                  } />

                  <Route path="courses/:courseId" element={
                    <RouteTitle title="Course Details">
                      <StudentCourseDetailsPage />
                    </RouteTitle>
                  } />

                  <Route path="courses/:courseId/learn" element={
                    <RouteTitle title="Course Learning Player">
                      <StudentLearningPlayerPage />
                    </RouteTitle>
                  } />

                  <Route path="learning-content" element={
                    <RouteTitle title="Learning Content">
                      <StudentLearningPlayerPage />
                    </RouteTitle>
                  } />

                  <Route path="assignments" element={<Navigate to="/student/assessments" replace />} />

                  <Route path="assessments" element={
                    <RouteTitle title="Assessments">
                      <StudentAssessmentsPage />
                    </RouteTitle>
                  } />

                  <Route path="assessments/run" element={
                    <RouteTitle title="Complete Assessment Workspace">
                      <StudentSubmissionRunner />
                    </RouteTitle>
                  } />

                  <Route path="assessments/certificate" element={
                    <RouteTitle title="View Certificate Credential">
                      <CertificateViewer />
                    </RouteTitle>
                  } />

                  <Route path="quiz/run" element={
                    <RouteTitle title="Quiz in Progress">
                      <StudentQuizRunner />
                    </RouteTitle>
                  } />

                  <Route path="quiz/:quizId" element={
                    <RouteTitle title="Quiz Assessment">
                      <StudentQuizRunner />
                    </RouteTitle>
                  } />

                  <Route path="certificates" element={
                    <RouteTitle title="My Certificates">
                      <StudentCertificatesPage />
                    </RouteTitle>
                  } />

                  <Route path="progress" element={
                    <RouteTitle title="Progress Tracker">
                      <StudentProgressPage />
                    </RouteTitle>
                  } />

                  <Route path="notifications" element={
                    <RouteTitle title="Notifications">
                      <StudentNotificationsPage />
                    </RouteTitle>
                  } />

                  <Route path="profile" element={
                    <RouteTitle title="Profile">
                      <StudentProfilePage />
                    </RouteTitle>
                  } />

                  <Route path="settings" element={
                    <RouteTitle title="Settings">
                      <StudentSettingsPage />
                    </RouteTitle>
                  } />

                  <Route path="discussion" element={
                    <RouteTitle title="Discussion Forum">
                      <StudentDiscussionPage />
                    </RouteTitle>
                  } />

                  <Route path="leaderboard" element={
                    <RouteTitle title="Leaderboard">
                      <StudentLeaderboardPage />
                    </RouteTitle>
                  } />

                   <Route path="*" element={<Navigate to="dashboard" replace />} />
                </Routes>
              </StudentLayout>
            </StudentProtectedRoute>
          } />

          {/* Teacher Protected Routes */}
          <Route path="/teacher/*" element={
            <TeacherProtectedRoute>
              <TeacherLayout>
                <Routes>
                  <Route path="/" element={<Navigate to="dashboard" replace />} />
                  
                  <Route path="dashboard" element={
                    <RouteTitle title="Teacher Dashboard">
                      <TeacherDashboard />
                    </RouteTitle>
                  } />

                  <Route path="intelligence" element={
                    <RouteTitle title="Teacher Learning Intelligence">
                      <TeacherIntelligencePage />
                    </RouteTitle>
                  } />
                  
                  <Route path="students" element={
                    <RouteTitle title="Student Tracker">
                      <TeacherStudentTracker />
                    </RouteTitle>
                  } />
                  
                  <Route path="assessments" element={
                    <RouteTitle title="Assessments Management">
                      <TeacherAssessments />
                    </RouteTitle>
                  } />

                  <Route path="assessments/grade/:submissionId" element={
                    <RouteTitle title="Evaluate Submission">
                      <TeacherAssessments />
                    </RouteTitle>
                  } />

                  <Route path="assessments/create" element={
                    <RouteTitle title="Create Assignment">
                      <CreateAssignment />
                    </RouteTitle>
                  } />

                  <Route path="analytics" element={
                    <RouteTitle title="Teacher Analytics">
                      <TeacherAnalytics />
                    </RouteTitle>
                  } />

                  <Route path="assessments/import-excel" element={
                    <RouteTitle title="Import Quiz from Excel">
                      <ImportQuizFromExcel />
                    </RouteTitle>
                  } />

                  <Route path="import-quiz" element={
                    <RouteTitle title="Import Quiz from Excel">
                      <ImportQuizFromExcel />
                    </RouteTitle>
                  } />

                  <Route path="assessments/quiz/create" element={
                    <RouteTitle title="Create Quiz">
                      <TeacherQuizBuilderPage />
                    </RouteTitle>
                  } />

                  <Route path="create-quiz" element={
                    <RouteTitle title="Create Quiz">
                      <TeacherQuizBuilderPage />
                    </RouteTitle>
                  } />

                  <Route path="quiz/:quizId/edit" element={
                    <RouteTitle title="Edit Quiz">
                      <TeacherQuizBuilderPage />
                    </RouteTitle>
                  } />

                  <Route path="evaluations" element={
                    <RouteTitle title="Evaluation Center">
                      <TeacherEvaluationCenter />
                    </RouteTitle>
                  } />
                  
                  <Route path="courses" element={
                    <RouteTitle title="Course Management">
                      <TeacherCoursesPage />
                    </RouteTitle>
                  } />

                  <Route path="courses/analytics" element={
                    <RouteTitle title="Course Analytics">
                      <TeacherCourseAnalyticsPage />
                    </RouteTitle>
                  } />

                  <Route path="courses/new" element={
                    <RouteTitle title="Create New Course">
                      <TeacherCourseWizard />
                    </RouteTitle>
                  } />

                  <Route path="courses/:courseId/edit" element={
                    <RouteTitle title="Edit Course">
                      <TeacherCourseWizard />
                    </RouteTitle>
                  } />

                  <Route path="courses/:courseId/builder" element={
                    <RouteTitle title="Course Builder">
                      <TeacherCourseWizard />
                    </RouteTitle>
                  } />

                  <Route path="courses/:courseId/enrollments" element={
                    <RouteTitle title="Course Enrollments">
                      <TeacherCourseEnrollmentsPage />
                    </RouteTitle>
                  } />

                  <Route path="*" element={<Navigate to="dashboard" replace />} />
                </Routes>
              </TeacherLayout>
            </TeacherProtectedRoute>
          } />

          {/* Admin Protected Routes */}
          <Route path="/*" element={
            <ProtectedRoute>
              <AppLayout>
                <Routes>
                  <Route path="/" element={<Navigate to="/admin/dashboard" replace />} />

                  <Route path="/admin/dashboard" element={
                    <RouteTitle title="Dashboard">
                      <Dashboard />
                    </RouteTitle>
                  } />

                  <Route path="/admin/intelligence" element={
                    <RouteTitle title="Platform Learning Intelligence">
                      <AdminIntelligencePage />
                    </RouteTitle>
                  } />

                  <Route path="/admin/users" element={
                    <RouteTitle title="User Management">
                      <UserManagement />
                    </RouteTitle>
                  } />

                  <Route path="/admin/assessments" element={
                    <RouteTitle title="Assessment & Certificate Governance">
                      <AdminAssessmentManagement />
                    </RouteTitle>
                  } />

                  <Route path="/admin/categories" element={
                    <RouteTitle title="Categories">
                      <CategoryManagement />
                    </RouteTitle>
                  } />

                  <Route path="/admin/categories/new" element={
                    <RouteTitle title="Create Category">
                      <CategoryForm />
                    </RouteTitle>
                  } />

                  <Route path="/admin/categories/:categoryId/edit" element={
                    <RouteTitle title="Edit Category">
                      <CategoryForm />
                    </RouteTitle>
                  } />

                  <Route path="/admin/categories/:categoryId" element={
                    <RouteTitle title="Category Courses">
                      <CourseManagement />
                    </RouteTitle>
                  } />

                  <Route path="/admin/courses" element={
                    <RouteTitle title="Course Administration">
                      <AdminCourseManagement />
                    </RouteTitle>
                  } />

                  <Route path="/admin/courses/new" element={
                    <RouteTitle title="Create Course">
                      <CourseForm />
                    </RouteTitle>
                  } />

                  <Route path="/admin/courses/:courseId/edit" element={
                    <RouteTitle title="Edit Course">
                      <CourseForm />
                    </RouteTitle>
                  } />

                  <Route path="/admin/courses/:courseId/builder" element={
                    <RouteTitle title="Course Builder">
                      <CourseBuilder />
                    </RouteTitle>
                  } />

                  <Route path="/admin/media" element={
                    <RouteTitle title="Media Library">
                      <MediaLibrary />
                    </RouteTitle>
                  } />

                  <Route path="/admin/upload-content" element={
                    <RouteTitle title="Upload Content">
                      <UploadContentPage />
                    </RouteTitle>
                  } />

                  <Route path="*" element={<Navigate to="/admin/dashboard" replace />} />
                </Routes>
              </AppLayout>
            </ProtectedRoute>
          } />
        </Routes>
      </Providers>
    </Router>
  );
}
