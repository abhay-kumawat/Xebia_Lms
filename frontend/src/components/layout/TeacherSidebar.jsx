import React from 'react';
import {
  BookOpen, LayoutDashboard, Users, ClipboardList, BarChart2, FileCheck2, BrainCircuit
} from 'lucide-react';
import PortalSidebar from './PortalSidebar';
import { useTeacherAuth } from '@/hooks/useTeacherAuth';

const TEACHER_NAV_ITEMS = [
  { href: '/teacher/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { href: '/teacher/intelligence', label: 'Intelligence Hub', icon: BrainCircuit },
  {
    href: '/teacher/courses',
    label: 'Course Management',
    icon: BookOpen,
    children: [
      { href: '/teacher/courses', label: 'My Courses' },
      { href: '/teacher/courses/new', label: 'Create New Course' },
      { href: '/teacher/courses?status=DRAFT', label: 'Draft Courses' },
      { href: '/teacher/courses?status=PUBLISHED', label: 'Published Courses' },
      { href: '/teacher/courses?status=ARCHIVED', label: 'Archived Courses' },
      { href: '/teacher/courses/analytics', label: 'Course Analytics' },
    ],
  },
  { href: '/teacher/students', label: 'Student Tracker', icon: Users },
  { href: '/teacher/assessments', label: 'Quizzes & Assign', icon: ClipboardList },
  { href: '/teacher/evaluations', label: 'Evaluation Center', icon: FileCheck2 },
  { href: '/teacher/analytics', label: 'Analytics', icon: BarChart2 },
];

export default function TeacherSidebar({ mobileOpen = false, onClose }) {
  const { user, logout } = useTeacherAuth();

  return (
    <PortalSidebar
      portalLabel="Teacher Portal"
      menuLabel="Instructor Menu"
      navItems={TEACHER_NAV_ITEMS}
      user={user}
      onLogout={logout}
      layoutId="activeNavBackgroundTeacher"
      mobileOpen={mobileOpen}
      onClose={onClose}
    />
  );
}
