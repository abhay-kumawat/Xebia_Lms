'use client';

import { useEffect, useState } from 'react';
import { useLocation } from 'react-router-dom';
import { motion } from 'framer-motion';
import Sidebar from './Sidebar';
import Header from './Header';
import { useCatalog } from '@/hooks/useCatalog';

export default function AppLayout({ children }) {
  const { branding, hydrated } = useCatalog();
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const { pathname } = useLocation();

  useEffect(() => {
    if (hydrated && branding) {
      document.documentElement.style.setProperty('--brand-primary', branding.primaryColor || '#86198F');
      document.documentElement.style.setProperty('--brand-secondary', branding.secondaryColor || '#FF6B00');
    }
  }, [branding, hydrated]);

  let title = 'Admin Dashboard';
  let subtitle = 'Manage categories, courses, media assets, and enterprise analytics.';

  if (pathname.includes('/admin/users')) {
    title = 'User Management';
    subtitle = 'Manage Google OAuth accounts, invitations, role permissions, and portal access.';
  } else if (pathname.includes('/admin/assessments')) {
    title = 'Assessment & Certificate Governance';
    subtitle = 'Monitor quizzes, evaluations, revoke or reissue certificates, and manage policies.';
  } else if (pathname.includes('/admin/categories')) {
    title = 'Categories';
    subtitle = 'Organize and configure learning domain categories.';
  } else if (pathname.includes('/admin/courses') && pathname.includes('/builder')) {
    title = 'Course Builder';
    subtitle = 'Design modules, submodules, quizzes, and multimedia lessons.';
  } else if (pathname.includes('/admin/courses')) {
    title = 'Course Catalog';
    subtitle = 'Browse, create, and publish enterprise learning courses.';
  } else if (pathname.includes('/admin/media')) {
    title = 'Media Library';
    subtitle = 'Centralized digital learning asset repository.';
  } else if (pathname.includes('/admin/upload-content')) {
    title = 'Upload Content';
    subtitle = 'Publish videos, documents, and study materials.';
  }

  return (
    <div className="min-h-screen bg-[#F8F9FC] text-[#171717] transition-colors duration-200 dark:bg-slate-950 dark:text-slate-100">
      <Sidebar mobileOpen={mobileMenuOpen} onClose={() => setMobileMenuOpen(false)} />
      <div className="lg:pl-[252px]">
        <Header
          title={title}
          subtitle={subtitle}
          onMenuClick={() => setMobileMenuOpen(true)}
        />
        <motion.main
          key={pathname}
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
