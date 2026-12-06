import React, { useEffect, useState } from 'react';
import { useLocation } from 'react-router-dom';
import { motion } from 'framer-motion';
import StudentSidebar from './StudentSidebar';
import StudentHeader from './StudentHeader';
import { useCatalog } from '@/hooks/useCatalog';

export default function StudentLayout({ children }) {
  const { branding, hydrated } = useCatalog();
  const location = useLocation();
  const path = location.pathname;
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  useEffect(() => {
    document.title = 'Xebia Academy | Student Portal';
    if (hydrated && branding) {
      document.documentElement.style.setProperty('--brand-primary', branding.primaryColor || '#86198F');
      document.documentElement.style.setProperty('--brand-secondary', branding.secondaryColor || '#FF6B00');
    }
  }, [branding, hydrated]);

  let title = 'Xebia Academy';
  let subtitle = 'Accelerating your developer skill transition journey.';

  if (path.includes('/student/dashboard')) {
    title = 'Student Dashboard';
    subtitle = 'Monitor your streaks, grades, assignments, and learning progression.';
  } else if (path.includes('/student/courses')) {
    title = 'My Learning Paths';
    subtitle = 'Browse registered paths, resume lecture tracks, and access files.';
  } else if (path.includes('/student/learning-content')) {
    title = 'Learning Content';
    subtitle = 'Access study materials, videos, PDFs, and lectures for your enrolled courses.';
  } else if (path.includes('/student/assessments') || path.includes('/student/quiz/')) {
    title = 'Assessments Arena';
    subtitle = 'Take assigned timed quizzes, track evaluation status, and review published results.';
  } else if (path.includes('/student/certificates')) {
    title = 'My Certificates';
    subtitle = 'Download official Xebia Academy PDF certificates and verify credentials.';
  } else if (path.includes('/student/notifications')) {
    title = 'Notifications';
    subtitle = 'Stay updated on course updates, assignments, and grades.';
  } else if (path.includes('/student/profile')) {
    title = 'My Profile';
    subtitle = 'Manage your personal details, academic focus, and biography.';
  } else if (path.includes('/student/settings')) {
    title = 'Settings';
    subtitle = 'Configure account settings, security options, and preferences.';
  } else if (path.includes('/student/discussion')) {
    title = 'Cohorts Discussion';
    subtitle = 'Collaborate and ask questions with instructors and peer students.';
  } else if (path.includes('/student/leaderboard')) {
    title = 'Leaderboard & Champions';
    subtitle = 'See where you stand among your peers and check ranking metrics.';
  } else if (path.includes('/student/progress')) {
    title = 'Progress Tracker';
    subtitle = 'Review module completions, learning hours, and skill growth.';
  }

  return (
    <div className="min-h-screen bg-[#F8F9FC] text-[#171717] transition-colors duration-200 dark:bg-slate-950 dark:text-slate-100">
      <StudentSidebar mobileOpen={mobileMenuOpen} onClose={() => setMobileMenuOpen(false)} />
      <div className="lg:pl-[252px]">
        <StudentHeader
          title={title}
          subtitle={subtitle}
          onMenuClick={() => setMobileMenuOpen(true)}
        />
        <motion.main
          key={path}
          initial={{ opacity: 0, y: 6 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.2 }}
          className="min-h-[calc(100vh-4rem)]"
        >
          {children}
        </motion.main>
      </div>
    </div>
  );
}
