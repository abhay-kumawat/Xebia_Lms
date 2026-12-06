import React, { useEffect, useState } from 'react';
import { useLocation } from 'react-router-dom';
import { motion } from 'framer-motion';
import TeacherSidebar from './TeacherSidebar';
import TeacherHeader from './TeacherHeader';
import { useCatalog } from '@/hooks/useCatalog';

export default function TeacherLayout({ children }) {
  const { branding, hydrated } = useCatalog();
  const location = useLocation();
  const path = location.pathname;
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  useEffect(() => {
    document.title = 'Xebia Academy | Teacher Portal';
    if (hydrated && branding) {
      document.documentElement.style.setProperty('--brand-primary', branding.primaryColor || '#86198F');
      document.documentElement.style.setProperty('--brand-secondary', branding.secondaryColor || '#FF6B00');
    }
  }, [branding, hydrated]);

  let title = 'Teacher Portal';
  let subtitle = 'Curriculum management and student grading workspace.';

  if (path.includes('/teacher/dashboard')) {
    title = 'Teacher Dashboard';
    subtitle = 'Review recent activities, overall scores, and pending submissions.';
  } else if (path.includes('/teacher/students')) {
    title = 'Student Tracker';
    subtitle = 'Track registered student profiles, learning hours, quiz scores, and progression.';
  } else if (path.includes('/teacher/assessments') || path.includes('/teacher/create-quiz') || path.includes('/teacher/quiz/')) {
    title = 'Quizzes & Assignments';
    subtitle = 'Create multi-format quizzes, assign cohorts, and monitor student submissions.';
  } else if (path.includes('/teacher/evaluations')) {
    title = 'Evaluation Center';
    subtitle = 'Review auto-graded answers, grade subjective responses, and publish results.';
  } else if (path.includes('/teacher/analytics')) {
    title = 'Teacher Analytics';
    subtitle = 'Analyze submission rates, grade distributions, and cohort performance.';
  } else if (path.includes('/teacher/courses')) {
    title = 'Courses Management';
    subtitle = 'View course catalogs, curriculum builder structures, and student enrollments.';
  }

  return (
    <div className="min-h-screen bg-[#F8F9FC] text-[#171717] transition-colors duration-200 dark:bg-slate-950 dark:text-slate-100">
      <TeacherSidebar mobileOpen={mobileMenuOpen} onClose={() => setMobileMenuOpen(false)} />
      <div className="lg:pl-[252px]">
        <TeacherHeader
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
