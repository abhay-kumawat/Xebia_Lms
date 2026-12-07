import React from 'react';
import { BookOpen, Tag, LayoutDashboard, Users, Award, BrainCircuit } from 'lucide-react';
import PortalSidebar from './PortalSidebar';
import { useAuth } from '@/hooks/useAuth';

const NAV_ITEMS = [
  { href: '/admin/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { href: '/admin/intelligence', label: 'Intelligence Hub', icon: BrainCircuit },
  { href: '/admin/users', label: 'Users & Access', icon: Users },
  { href: '/admin/courses', label: 'Course Governance', icon: BookOpen },
  { href: '/admin/assessments', label: 'Assessments & Certs', icon: Award },
  { href: '/admin/categories', label: 'Categories', icon: Tag },
];

export default function Sidebar({ mobileOpen = false, onClose }) {
  const { user, logout } = useAuth();

  return (
    <PortalSidebar
      portalLabel="Admin Panel"
      menuLabel="Administration"
      navItems={NAV_ITEMS}
      user={user}
      onLogout={logout}
      layoutId="activeNavBackgroundAdmin"
      mobileOpen={mobileOpen}
      onClose={onClose}
      isActiveMatcher={(item, pathname) => {
        if (item.label === 'Course Governance') {
          return pathname === item.href || pathname.startsWith('/admin/courses');
        }
        return pathname === item.href || pathname.startsWith(`${item.href}/`);
      }}
    />
  );
}
