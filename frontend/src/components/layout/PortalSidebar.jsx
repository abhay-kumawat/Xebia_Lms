import React from 'react';
import { Link, useLocation } from 'react-router-dom';
import { motion, AnimatePresence } from 'framer-motion';
import { GraduationCap, LogOut, Sun, Moon, ArrowLeftRight, Home, X } from 'lucide-react';
import { cn } from '@/utils';
import { useTheme } from '@/context/ThemeContext';

function PortalBrand({ portalLabel, onClose }) {
  return (
    <div className="flex items-center justify-between border-b border-[#E5E7EB] px-5 py-4 dark:border-slate-800">
      <Link to="/" className="flex items-center gap-3 text-decoration-none">
        <div
          className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl shadow-sm"
          style={{
            background: 'linear-gradient(135deg, #86198F 0%, #701478 100%)',
            boxShadow: '0 4px 12px rgba(134, 25, 143, 0.22)',
          }}
        >
          <GraduationCap className="h-5 w-5 text-white" strokeWidth={2.2} />
        </div>
        <div className="min-w-0">
          <div className="font-display text-base font-extrabold leading-tight tracking-tight text-[#86198F] dark:text-purple-400">
            xebia <span className="text-[#FF6B00]">academy</span>
          </div>
          <span className="mt-0.5 inline-block rounded-full bg-[#86198F]/10 px-2 py-0.5 text-[10px] font-bold uppercase tracking-wider text-[#86198F] dark:bg-purple-900/40 dark:text-purple-300">
            {portalLabel}
          </span>
        </div>
      </Link>
      {onClose && (
        <button
          type="button"
          onClick={onClose}
          className="flex h-8 w-8 items-center justify-center rounded-lg border border-[#E5E7EB] text-[#555555] hover:bg-[#F8F9FC] hover:text-[#171717] lg:hidden dark:border-slate-700 dark:text-slate-300"
          aria-label="Close navigation"
        >
          <X className="h-4 w-4" />
        </button>
      )}
    </div>
  );
}

function SidebarContent({
  portalLabel,
  menuLabel,
  navItems,
  user,
  onLogout,
  layoutId = 'portalActiveNav',
  isActiveMatcher,
  onNavigate,
  onClose,
}) {
  const { pathname, search } = useLocation();
  const fullPath = `${pathname}${search || ''}`;
  const { theme, toggleTheme } = useTheme();

  return (
    <div className="flex h-full flex-col bg-white text-[#171717] dark:bg-slate-900 dark:text-slate-100">
      <PortalBrand portalLabel={portalLabel} onClose={onClose} />

      <div className="px-5 pt-5 pb-2">
        <p className="text-[11px] font-bold uppercase tracking-[0.14em] text-[#555555] dark:text-slate-400">
          {menuLabel}
        </p>
      </div>

      <nav aria-label={menuLabel} className="flex flex-1 flex-col gap-1 overflow-y-auto px-3 pb-4 scrollbar-thin">
        {navItems.map((item) => {
          const { href, label, icon: Icon, children } = item;
          const hasChildren = Array.isArray(children) && children.length > 0;
          const active = isActiveMatcher
            ? isActiveMatcher(item, pathname, search)
            : pathname === href || pathname.startsWith(`${href}/`) ||
              (hasChildren && children.some((ch) => fullPath === ch.href || pathname === ch.href));

          return (
            <div key={href} className="space-y-1">
              <Link
                to={href}
                onClick={onNavigate}
                className={cn(
                  'group relative flex items-center gap-3 rounded-xl px-3.5 py-2.5 text-[14px] transition-all duration-200',
                  active
                    ? 'font-bold text-[#86198F] dark:text-purple-300'
                    : 'font-semibold text-[#252525] hover:bg-[#F8F9FC] hover:text-[#86198F] dark:text-slate-300 dark:hover:bg-slate-800/70 dark:hover:text-white'
                )}
              >
                {active && (
                  <motion.div
                    layoutId={layoutId}
                    className="absolute inset-0 rounded-xl border border-[#86198F]/15 bg-[#86198F]/[0.07] dark:border-purple-500/30 dark:bg-purple-500/15"
                    transition={{ type: 'spring', stiffness: 380, damping: 32 }}
                  />
                )}
                {active && (
                  <span className="absolute left-0 top-2 bottom-2 w-1 rounded-r-full bg-[#86198F]" />
                )}

                <Icon
                  className={cn(
                    'relative z-10 h-[18px] w-[18px] shrink-0 transition-transform duration-200 group-hover:scale-105',
                    active
                      ? 'text-[#FF6B00]'
                      : 'text-[#555555] group-hover:text-[#86198F] dark:text-slate-400 dark:group-hover:text-purple-300'
                  )}
                  strokeWidth={active ? 2.4 : 2}
                />
                <span className="relative z-10 truncate">{label}</span>
              </Link>

              {hasChildren && (
                <div className="ml-6 flex flex-col gap-0.5 border-l border-[#E5E7EB] pl-3 dark:border-slate-700">
                  {children.map((sub) => {
                    const subActive = sub.href.includes('?')
                      ? fullPath === sub.href
                      : (pathname === sub.href && !search);
                    return (
                      <Link
                        key={sub.href}
                        to={sub.href}
                        onClick={onNavigate}
                        className={cn(
                          'rounded-lg px-2.5 py-1.5 text-[12.5px] transition-colors',
                          subActive
                            ? 'bg-[#86198F]/10 font-bold text-[#86198F] dark:bg-purple-500/20 dark:text-purple-300'
                            : 'font-medium text-[#555555] hover:bg-[#F8F9FC] hover:text-[#171717] dark:text-slate-400 dark:hover:bg-slate-800/60 dark:hover:text-white'
                        )}
                      >
                        {sub.label}
                      </Link>
                    );
                  })}
                </div>
              )}
            </div>
          );
        })}
      </nav>

      {/* Cross-Portal Links */}
      <div className="border-t border-[#E5E7EB] px-3 py-2.5 dark:border-slate-800">
        <div className="grid grid-cols-2 gap-1.5">
          <Link
            to="/portal-selector"
            onClick={onNavigate}
            className="flex items-center justify-center gap-1.5 rounded-lg border border-[#E5E7EB] bg-[#F8F9FC] px-2.5 py-2 text-[11px] font-semibold text-[#252525] transition-colors hover:border-[#86198F]/30 hover:text-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-slate-200"
          >
            <ArrowLeftRight className="h-3.5 w-3.5 text-[#86198F]" />
            <span>Portals</span>
          </Link>
          <Link
            to="/"
            onClick={onNavigate}
            className="flex items-center justify-center gap-1.5 rounded-lg border border-[#E5E7EB] bg-[#F8F9FC] px-2.5 py-2 text-[11px] font-semibold text-[#252525] transition-colors hover:border-[#FF6B00]/40 hover:text-[#FF6B00] dark:border-slate-700 dark:bg-slate-800 dark:text-slate-200"
          >
            <Home className="h-3.5 w-3.5 text-[#FF6B00]" />
            <span>Home</span>
          </Link>
        </div>
      </div>

      {/* User Footer Card */}
      {user && (
        <div className="border-t border-[#E5E7EB] p-3.5 dark:border-slate-800">
          <div className="rounded-2xl border border-[#E5E7EB] bg-[#F8F9FC] p-3 dark:border-slate-800 dark:bg-slate-800/60">
            <div className="flex items-center gap-3">
              <div
                className="relative flex h-9 w-9 shrink-0 items-center justify-center rounded-xl text-sm font-extrabold text-white shadow-sm"
                style={{ background: 'linear-gradient(135deg, #86198F 0%, #FF6B00 100%)' }}
              >
                {(user.fullName || 'U')[0].toUpperCase()}
                <span className="absolute -bottom-0.5 -right-0.5 h-2.5 w-2.5 rounded-full bg-[#01AC9F] ring-2 ring-white dark:ring-slate-900" />
              </div>
              <div className="min-w-0 flex-1">
                <p className="truncate text-xs font-bold text-[#171717] dark:text-white">
                  {user.fullName || 'Portal User'}
                </p>
                <p className="truncate text-[11px] font-medium text-[#555555] dark:text-slate-400">
                  {user.email || 'user@xebia.com'}
                </p>
              </div>
            </div>

            <div className="mt-2.5 flex items-center justify-between border-t border-[#E5E7EB] pt-2 dark:border-slate-700">
              <button
                type="button"
                onClick={toggleTheme}
                className="inline-flex items-center gap-1.5 rounded-lg px-2.5 py-1.5 text-[11px] font-semibold text-[#555555] transition-colors hover:bg-white hover:text-[#171717] dark:text-slate-300 dark:hover:bg-slate-700 cursor-pointer"
                title="Toggle theme"
              >
                {theme === 'dark' ? (
                  <>
                    <Sun className="h-3.5 w-3.5 text-amber-400" />
                    <span>Light</span>
                  </>
                ) : (
                  <>
                    <Moon className="h-3.5 w-3.5 text-[#86198F]" />
                    <span>Dark</span>
                  </>
                )}
              </button>

              <button
                type="button"
                onClick={onLogout}
                className="inline-flex items-center gap-1.5 rounded-lg px-2.5 py-1.5 text-[11px] font-semibold text-red-600 transition-colors hover:bg-red-50 dark:text-red-400 dark:hover:bg-red-950/40 cursor-pointer"
                title="Log out"
              >
                <LogOut className="h-3.5 w-3.5" />
                <span>Sign Out</span>
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

export default function PortalSidebar({
  mobileOpen = false,
  onClose,
  ...props
}) {
  return (
    <>
      {/* Desktop Fixed Rail */}
      <aside className="fixed left-0 top-0 z-40 hidden h-screen w-[252px] border-r border-[#E5E7EB] bg-white lg:block dark:border-slate-800 dark:bg-slate-900">
        <SidebarContent {...props} />
      </aside>

      {/* Mobile & Tablet Collapsible Drawer */}
      <AnimatePresence>
        {mobileOpen && (
          <div className="fixed inset-0 z-50 lg:hidden">
            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              onClick={onClose}
              className="fixed inset-0 bg-black/40 backdrop-blur-xs"
            />
            <motion.aside
              initial={{ x: -260 }}
              animate={{ x: 0 }}
              exit={{ x: -260 }}
              transition={{ type: 'spring', stiffness: 360, damping: 34 }}
              className="fixed left-0 top-0 bottom-0 z-50 w-[264px] border-r border-[#E5E7EB] bg-white shadow-2xl dark:border-slate-800 dark:bg-slate-900"
            >
              <SidebarContent
                {...props}
                onNavigate={onClose}
                onClose={onClose}
              />
            </motion.aside>
          </div>
        )}
      </AnimatePresence>
    </>
  );
}
