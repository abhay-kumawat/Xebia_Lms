import React from 'react';
import {
  BookOpen, LayoutDashboard, PlayCircle, FileCheck2, BellRing,
  User, Settings, Award, Compass, BrainCircuit
} from 'lucide-react';
import PortalSidebar from './PortalSidebar';
import { useStudentAuth } from '@/hooks/useStudentAuth';

const STUDENT_NAV_ITEMS = [
  { href: '/student/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { href: '/student/intelligence', label: 'Intelligence Hub', icon: BrainCircuit },
  { href: '/student/catalog', label: 'Course Catalog', icon: Compass },
  { href: '/student/courses', label: 'My Courses', icon: BookOpen },
  { href: '/student/learning-content', label: 'Learning Content', icon: PlayCircle },
  { href: '/student/assessments', label: 'Assessments', icon: FileCheck2 },
  { href: '/student/certificates', label: 'My Certificates', icon: Award },
  { href: '/student/notifications', label: 'Notifications', icon: BellRing },
  { href: '/student/profile', label: 'Profile', icon: User },
  { href: '/student/settings', label: 'Settings', icon: Settings },
];

export default function StudentSidebar({ mobileOpen = false, onClose }) {
  const { user, logout } = useStudentAuth();

  return (
    <PortalSidebar
      portalLabel="Student Portal"
      menuLabel="Learning Menu"
      navItems={STUDENT_NAV_ITEMS}
      user={user}
      onLogout={logout}
      layoutId="activeNavBackgroundStudent"
      mobileOpen={mobileOpen}
      onClose={onClose}
    />
  );
}
