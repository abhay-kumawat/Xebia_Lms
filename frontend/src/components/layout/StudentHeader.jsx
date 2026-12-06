import React, { useState, useRef, useEffect } from 'react';
import { Bell, Sun, Moon, LogOut, User, Settings, Menu, ArrowLeftRight } from 'lucide-react';
import { motion, AnimatePresence } from 'framer-motion';
import { Link, useNavigate } from 'react-router-dom';
import { useCatalog } from '@/hooks/useCatalog';
import { useStudentAuth } from '@/hooks/useStudentAuth';
import { useTheme } from '@/context/ThemeContext';
import { cn, formatDateTime } from '@/utils';

function getInitials(name) {
  if (!name) return 'ST';
  const parts = name.trim().split(/\s+/);
  if (parts.length >= 2) {
    return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
  }
  return name.slice(0, 2).toUpperCase();
}

export default function StudentHeader({ title, subtitle, onMenuClick }) {
  const { notifications, markAllNotificationsAsRead, clearNotifications } = useCatalog();
  const { user, logout } = useStudentAuth();
  const { theme, toggleTheme } = useTheme();
  const navigate = useNavigate();

  const [notifOpen, setNotifOpen] = useState(false);
  const [profileOpen, setProfileOpen] = useState(false);

  const notifRef = useRef(null);
  const profileRef = useRef(null);

  useEffect(() => {
    const clickHandler = (e) => {
      if (notifRef.current && !notifRef.current.contains(e.target)) setNotifOpen(false);
      if (profileRef.current && !profileRef.current.contains(e.target)) setProfileOpen(false);
    };
    document.addEventListener('mousedown', clickHandler);
    return () => document.removeEventListener('mousedown', clickHandler);
  }, []);

  const unreadNotifCount = notifications.filter(n => !n.read).length;

  return (
    <header className="sticky top-0 z-30 flex h-16 items-center justify-between gap-4 border-b border-[#E5E7EB] bg-white/95 px-4 backdrop-blur-md transition-colors duration-200 sm:px-6 dark:border-slate-800 dark:bg-slate-900/95">
      <div className="flex min-w-0 items-center gap-3">
        {onMenuClick && (
          <button
            type="button"
            onClick={onMenuClick}
            className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl border border-[#E5E7EB] bg-white text-[#252525] hover:border-[#86198F]/40 hover:text-[#86198F] lg:hidden dark:border-slate-700 dark:bg-slate-800 dark:text-slate-200 cursor-pointer"
            aria-label="Open navigation menu"
          >
            <Menu className="h-5 w-5" />
          </button>
        )}
        <div className="min-w-0">
          {title && (
            <h1 className="truncate font-display text-base font-bold text-[#171717] sm:text-lg dark:text-white">
              {title}
            </h1>
          )}
          {subtitle && (
            <p className="hidden truncate text-xs text-[#555555] sm:block dark:text-slate-400">
              {subtitle}
            </p>
          )}
        </div>
      </div>

      <div className="flex items-center gap-2.5 sm:gap-3">
        {/* Theme Toggle */}
        <button
          type="button"
          onClick={toggleTheme}
          className="rounded-xl p-2 text-[#555555] transition-colors hover:bg-[#F8F9FC] hover:text-[#171717] dark:text-slate-300 dark:hover:bg-slate-800 cursor-pointer"
          aria-label="Toggle dark mode"
        >
          {theme === 'dark' ? <Sun className="h-5 w-5 text-amber-400" /> : <Moon className="h-5 w-5" />}
        </button>

        {/* Notifications */}
        <div className="relative" ref={notifRef}>
          <button
            type="button"
            onClick={() => setNotifOpen(!notifOpen)}
            className="relative rounded-xl p-2 text-[#555555] transition-colors hover:bg-[#F8F9FC] hover:text-[#171717] dark:text-slate-300 dark:hover:bg-slate-800 cursor-pointer"
            aria-label="Notifications"
          >
            <Bell className="h-5 w-5" />
            {unreadNotifCount > 0 && (
              <span className="absolute right-1.5 top-1.5 flex h-4 w-4 items-center justify-center rounded-full bg-[#FF6B00] text-[9px] font-bold text-white ring-2 ring-white dark:ring-slate-900">
                {unreadNotifCount}
              </span>
            )}
          </button>

          <AnimatePresence>
            {notifOpen && (
              <motion.div
                initial={{ opacity: 0, y: 8 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: 8 }}
                className="absolute right-0 top-full z-40 mt-2 w-80 overflow-hidden rounded-2xl border border-[#E5E7EB] bg-white p-2 shadow-modal dark:border-slate-700 dark:bg-slate-900"
              >
                <div className="flex items-center justify-between border-b border-[#E5E7EB] px-3 py-2 dark:border-slate-800">
                  <span className="text-xs font-bold text-[#171717] dark:text-white">Notifications</span>
                  <div className="flex gap-2">
                    <button type="button" onClick={markAllNotificationsAsRead} className="text-[10px] font-bold text-[#86198F] hover:underline dark:text-purple-400 cursor-pointer">Mark all read</button>
                    <span className="text-[#E5E7EB] dark:text-slate-700">|</span>
                    <button type="button" onClick={clearNotifications} className="text-[10px] font-bold text-[#555555] hover:underline dark:text-slate-400 cursor-pointer">Clear</button>
                  </div>
                </div>

                {notifications.length === 0 ? (
                  <div className="p-8 text-center text-xs font-medium text-[#555555] dark:text-slate-400">
                    No new notifications.
                  </div>
                ) : (
                  <div className="max-h-72 overflow-y-auto scrollbar-thin">
                    {notifications.map((notif) => (
                      <div
                        key={notif.id}
                        className={cn(
                          'relative border-b border-[#E5E7EB] p-3 text-left transition-colors last:border-0 hover:bg-[#F8F9FC] dark:border-slate-800 dark:hover:bg-slate-800/50',
                          !notif.read ? 'bg-[#86198F]/[0.04] dark:bg-purple-950/20' : ''
                        )}
                      >
                        {!notif.read && (
                          <div className="absolute left-2.5 top-4 h-1.5 w-1.5 rounded-full bg-[#86198F]" />
                        )}
                        <div className="pl-3">
                          <h4 className="text-xs font-semibold text-[#171717] dark:text-white">{notif.title}</h4>
                          <p className="mt-0.5 text-[11px] text-[#555555] dark:text-slate-400">{notif.message}</p>
                          <p className="mt-1 text-[10px] font-medium text-[#555555]/75 dark:text-slate-500">{formatDateTime(notif.createdAt)}</p>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </motion.div>
            )}
          </AnimatePresence>
        </div>

        {/* Profile Dropdown */}
        <div className="relative" ref={profileRef}>
          <button
            type="button"
            onClick={() => setProfileOpen(!profileOpen)}
            className="flex items-center gap-2.5 rounded-full border border-[#E5E7EB] bg-white px-3 py-1.5 shadow-sm transition-all hover:border-[#86198F]/35 hover:bg-[#F8F9FC] dark:border-slate-700 dark:bg-slate-800 cursor-pointer"
          >
            <div
              className="flex h-7 w-7 shrink-0 select-none items-center justify-center rounded-full text-[10px] font-black text-white shadow-sm"
              style={{ background: 'linear-gradient(135deg, #86198F 0%, #FF6B00 100%)' }}
            >
              {getInitials(user?.fullName)}
            </div>
            <span className="hidden text-xs font-bold text-[#171717] sm:inline dark:text-white">
              {user?.fullName || 'Student'}
            </span>
          </button>

          <AnimatePresence>
            {profileOpen && (
              <motion.div
                initial={{ opacity: 0, y: 8, scale: 0.98 }}
                animate={{ opacity: 1, y: 0, scale: 1 }}
                exit={{ opacity: 0, y: 8, scale: 0.98 }}
                transition={{ duration: 0.18 }}
                className="absolute right-0 top-full z-50 mt-2 w-56 select-none space-y-1 rounded-2xl border border-[#E5E7EB] bg-white p-2.5 shadow-modal dark:border-slate-700 dark:bg-slate-900"
              >
                <div className="mb-1.5 rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2.5 dark:border-slate-800 dark:bg-slate-800">
                  <h4 className="truncate text-xs font-extrabold text-[#171717] dark:text-white">
                    {user?.fullName || 'Student'}
                  </h4>
                  <p className="mt-0.5 text-[10px] font-bold uppercase tracking-wider text-[#86198F] dark:text-purple-400">
                    Student Portal
                  </p>
                </div>

                <Link
                  to="/student/profile"
                  onClick={() => setProfileOpen(false)}
                  className="flex w-full items-center gap-2.5 rounded-xl px-3 py-2 text-xs font-semibold text-[#252525] transition-colors hover:bg-[#F8F9FC] hover:text-[#86198F] dark:text-slate-200 dark:hover:bg-slate-800"
                >
                  <User className="h-4 w-4 text-[#86198F]" />
                  <span>Profile</span>
                </Link>

                <Link
                  to="/student/settings"
                  onClick={() => setProfileOpen(false)}
                  className="flex w-full items-center gap-2.5 rounded-xl px-3 py-2 text-xs font-semibold text-[#252525] transition-colors hover:bg-[#F8F9FC] hover:text-[#86198F] dark:text-slate-200 dark:hover:bg-slate-800"
                >
                  <Settings className="h-4 w-4 text-[#FF6B00]" />
                  <span>Settings</span>
                </Link>

                <Link
                  to="/portal-selector"
                  onClick={() => setProfileOpen(false)}
                  className="flex w-full items-center gap-2.5 rounded-xl px-3 py-2 text-xs font-semibold text-[#252525] transition-colors hover:bg-[#F8F9FC] hover:text-[#86198F] dark:text-slate-200 dark:hover:bg-slate-800"
                >
                  <ArrowLeftRight className="h-4 w-4 text-[#01AC9F]" />
                  <span>Switch Portal</span>
                </Link>

                <div className="my-1.5 border-t border-[#E5E7EB] dark:border-slate-800" />

                <button
                  type="button"
                  onClick={() => {
                    setProfileOpen(false);
                    logout();
                    navigate('/');
                  }}
                  className="flex w-full cursor-pointer items-center gap-2.5 rounded-xl bg-transparent px-3 py-2 text-left text-xs font-bold text-red-600 transition-colors hover:bg-red-50 dark:text-red-400 dark:hover:bg-red-950/40"
                >
                  <LogOut className="h-4 w-4" />
                  <span>Sign Out</span>
                </button>
              </motion.div>
            )}
          </AnimatePresence>
        </div>
      </div>
    </header>
  );
}
