import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { motion } from 'framer-motion';
import {
  GraduationCap, Presentation, UserSquare2, ArrowRight, ArrowLeft,
  ShieldCheck, Sparkles, CheckCircle2, KeyRound
} from 'lucide-react';
import Logo from '@/components/common/Logo';

const PORTALS = [
  {
    id: 'student',
    name: 'Student Portal',
    badge: 'Learner Workspace',
    description: 'Access enrolled courses, interactive lessons, progress analytics, assessments, and AI-guided learning paths.',
    highlights: ['Interactive Course Player', 'Assessments & Certificates', 'AI Learning Progress'],
    route: '/student/login',
    demoEmail: 'abhay.kumawat@xebia.com',
    demoPass: 'student123',
    icon: GraduationCap,
    accentColor: '#86198F',
    accentBg: 'rgba(134, 25, 143, 0.10)',
    topBar: 'from-[#86198F] to-[#A21CAF]',
  },
  {
    id: 'teacher',
    name: 'Teacher Portal',
    badge: 'Instructor Workspace',
    description: 'Author assessments, import quizzes from Excel, track learner performance, and evaluate student submissions.',
    highlights: ['Student Progress Tracker', 'Quiz & Assignment Builder', 'Cohort Grade Analytics'],
    route: '/teacher/login',
    demoEmail: 'teacher@xebia.com',
    demoPass: 'teacher123',
    icon: Presentation,
    accentColor: '#FF6B00',
    accentBg: 'rgba(255, 107, 0, 0.10)',
    topBar: 'from-[#FF6B00] to-[#F59E0B]',
  },
  {
    id: 'admin',
    name: 'Admin Panel',
    badge: 'Platform Governance',
    description: 'Manage curriculum catalogs, learning categories, media libraries, branding, and organization-wide analytics.',
    highlights: ['Course & Category Registry', 'Media & Content Library', 'Enterprise Telemetry'],
    route: '/admin/login',
    demoEmail: 'admin@xebia.com',
    demoPass: 'admin123',
    icon: UserSquare2,
    accentColor: '#01AC9F',
    accentBg: 'rgba(1, 172, 159, 0.10)',
    topBar: 'from-[#01AC9F] to-[#0B7F76]',
  },
];

export default function LoginSelectorPage() {
  const navigate = useNavigate();
  const [selectedPortal, setSelectedPortal] = useState('student');

  const activePortal = PORTALS.find((p) => p.id === selectedPortal) || PORTALS[0];

  return (
    <div
      className="flex min-h-screen flex-col text-[#171717]"
      style={{
        background:
          'radial-gradient(ellipse 80% 45% at 50% 0%, rgba(134, 25, 143, 0.06) 0%, #F8F9FC 65%)',
        backgroundColor: '#F8F9FC',
      }}
    >
      {/* Consistent Xebia Academy Sticky Navbar */}
      <header
        className="sticky top-0 z-50 w-full border-b border-[#E5E7EB]"
        style={{
          backgroundColor: 'rgba(255, 255, 255, 0.94)',
          backdropFilter: 'blur(16px)',
        }}
      >
        <div className="mx-auto flex max-w-[1200px] items-center justify-between gap-4 px-5 py-3.5 sm:px-8">
          <Logo />

          <nav aria-label="Gateway Navigation" className="hidden items-center gap-8 md:flex">
            <Link to="/" className="xebia-nav-link">Overview</Link>
            <Link to="/verify-certificate" className="xebia-nav-link">Verify Certificate</Link>
          </nav>

          <div className="flex items-center gap-3">
            <Link
              to="/"
              className="inline-flex items-center gap-2 rounded-xl border border-[#E5E7EB] bg-white px-4 py-2 text-sm font-semibold text-[#252525] transition-all hover:border-[#86198F]/40 hover:text-[#86198F]"
            >
              <ArrowLeft className="h-4 w-4" />
              <span>Back to Home</span>
            </Link>
          </div>
        </div>
      </header>

      {/* Main Content */}
      <main className="mx-auto flex w-full max-w-[1200px] flex-1 flex-col justify-center px-5 py-10 sm:px-8 sm:py-12">
        <motion.div
          initial={{ opacity: 0, y: 16 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.4 }}
          className="space-y-10"
        >
          {/* Page Header */}
          <div className="mx-auto max-w-2xl text-center">
            <span className="badge badge-velvet inline-flex items-center gap-1.5 px-3.5 py-1.5 text-[11px] font-bold tracking-wider">
              <Sparkles className="h-3.5 w-3.5 text-[#FF6B00]" />
              XEBIA ACADEMY GATEWAY
            </span>

            <h1 className="mt-4 font-display text-3xl font-extrabold tracking-tight text-[#171717] sm:text-4xl lg:text-[44px]">
              LMS Portal Gateway
            </h1>

            <div
              aria-hidden="true"
              className="mx-auto mt-3 h-1 w-32 rounded-full"
              style={{
                backgroundImage:
                  'linear-gradient(90deg, #86198F 0%, #D9029C 55%, #FF6B00 100%)',
              }}
            />

            <p className="mt-4 text-base leading-relaxed text-[#555555]">
              Choose your login portal to access your personalized Xebia Academy workspace.
            </p>
          </div>

          {/* Portal Cards Grid */}
          <div className="grid grid-cols-1 gap-6 md:grid-cols-3">
            {PORTALS.map((portal, idx) => {
              const Icon = portal.icon;
              const isSelected = selectedPortal === portal.id;

              return (
                <motion.div
                  key={portal.id}
                  initial={{ opacity: 0, y: 14 }}
                  animate={{ opacity: 1, y: 0 }}
                  transition={{ delay: idx * 0.06, duration: 0.35 }}
                  whileHover={{ y: -5 }}
                  onClick={() => setSelectedPortal(portal.id)}
                  role="button"
                  tabIndex={0}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter' || e.key === ' ') {
                      e.preventDefault();
                      setSelectedPortal(portal.id);
                    }
                  }}
                  aria-pressed={isSelected}
                  className={`group relative flex h-full cursor-pointer flex-col justify-between overflow-hidden rounded-2xl border bg-white transition-all duration-200 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#86198F] ${
                    isSelected
                      ? 'border-[#86198F] ring-2 ring-[#86198F]/20 shadow-[0_18px_40px_rgba(134,25,143,0.12)]'
                      : 'border-[#E5E7EB] shadow-card hover:border-[#86198F]/45 hover:shadow-card-hover'
                  }`}
                >
                  {/* Top Accent Bar */}
                  <div className={`h-1.5 w-full bg-gradient-to-r ${portal.topBar}`} />

                  <div className="flex flex-1 flex-col p-6 sm:p-7">
                    {/* Icon & Selected Badge */}
                    <div className="flex items-start justify-between gap-3">
                      <div
                        className="flex h-13 w-13 items-center justify-center rounded-2xl transition-transform duration-200 group-hover:scale-105"
                        style={{
                          height: '52px',
                          width: '52px',
                          backgroundColor: portal.accentBg,
                          color: portal.accentColor,
                        }}
                      >
                        <Icon className="h-6 w-6" strokeWidth={2.2} />
                      </div>

                      {isSelected ? (
                        <span className="inline-flex items-center gap-1 rounded-full bg-[#86198F]/10 px-2.5 py-1 text-[11px] font-bold text-[#86198F]">
                          <CheckCircle2 className="h-3.5 w-3.5" />
                          Selected
                        </span>
                      ) : (
                        <span className="rounded-full border border-[#E5E7EB] bg-[#F8F9FC] px-2.5 py-1 text-[10px] font-bold uppercase tracking-wider text-[#555555]">
                          {portal.badge}
                        </span>
                      )}
                    </div>

                    {/* Title & Description */}
                    <h2 className="mt-5 font-display text-xl font-extrabold tracking-tight text-[#171717]">
                      {portal.name}
                    </h2>
                    <p className="mt-2 text-sm leading-relaxed text-[#555555]">
                      {portal.description}
                    </p>

                    {/* Capabilities */}
                    <ul className="mt-5 space-y-2 border-t border-[#E5E7EB] pt-4 text-xs font-medium text-[#252525]">
                      {portal.highlights.map((item) => (
                        <li key={item} className="flex items-center gap-2">
                          <span
                            className="h-1.5 w-1.5 shrink-0 rounded-full"
                            style={{ backgroundColor: portal.accentColor }}
                          />
                          <span>{item}</span>
                        </li>
                      ))}
                    </ul>

                    {/* Enter Portal Button */}
                    <div className="mt-6 pt-2">
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          setSelectedPortal(portal.id);
                          navigate(portal.route);
                        }}
                        className={`flex w-full items-center justify-center gap-2 rounded-xl px-4 py-3 text-sm font-bold transition-all duration-200 cursor-pointer ${
                          isSelected
                            ? 'bg-[#FF6B00] text-white shadow-md shadow-[#FF6B00]/25 hover:bg-[#E65D00]'
                            : 'border border-[#E5E7EB] bg-[#F8F9FC] text-[#171717] hover:border-[#86198F] hover:bg-[#86198F] hover:text-white'
                        }`}
                      >
                        <span>Enter {portal.name}</span>
                        <ArrowRight className="h-4 w-4 transition-transform group-hover:translate-x-0.5" />
                      </button>
                    </div>
                  </div>
                </motion.div>
              );
            })}
          </div>

          {/* Selected Portal Quick Action Bar + Demo Credentials */}
          <div className="rounded-2xl border border-[#E5E7EB] bg-white p-6 shadow-card">
            <div className="flex flex-col gap-4 border-b border-[#E5E7EB] pb-5 sm:flex-row sm:items-center sm:justify-between">
              <div className="flex items-center gap-3">
                <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#86198F]/10 text-[#86198F]">
                  <KeyRound className="h-5 w-5" />
                </div>
                <div>
                  <p className="text-xs font-bold uppercase tracking-wider text-[#86198F]">
                    Demo Credentials
                  </p>
                  <p className="text-xs text-[#555555]">
                    Currently selected: <strong className="text-[#171717]">{activePortal.name}</strong> — click any account below to sign in directly.
                  </p>
                </div>
              </div>

              <button
                type="button"
                onClick={() => navigate(activePortal.route)}
                className="inline-flex items-center justify-center gap-2 rounded-full bg-[#86198F] px-5 py-2.5 text-xs font-bold text-white shadow-sm transition-all hover:bg-[#701478] cursor-pointer shrink-0"
              >
                <span>Continue to {activePortal.name}</span>
                <ArrowRight className="h-3.5 w-3.5" />
              </button>
            </div>

            <div className="mt-4 grid grid-cols-1 gap-3 sm:grid-cols-3">
              {PORTALS.map((portal) => (
                <button
                  key={portal.id}
                  type="button"
                  onClick={() => navigate(portal.route, { state: { email: portal.demoEmail } })}
                  className={`flex flex-col items-start rounded-xl border p-3.5 text-left transition-all cursor-pointer ${
                    selectedPortal === portal.id
                      ? 'border-[#86198F]/35 bg-[#86198F]/[0.04]'
                      : 'border-[#E5E7EB] bg-[#F8F9FC] hover:border-[#86198F]/30 hover:bg-white'
                  }`}
                >
                  <span className="text-xs font-bold" style={{ color: portal.accentColor }}>
                    {portal.name}
                  </span>
                  <span className="mt-1 font-mono text-xs font-semibold text-[#171717]">
                    {portal.demoEmail}
                  </span>
                  <span className="mt-0.5 font-mono text-[11px] text-[#555555]">
                    Password: {portal.demoPass}
                  </span>
                </button>
              ))}
            </div>

            <div className="mt-4 flex flex-wrap items-center justify-between gap-2 pt-2 text-xs text-[#555555]">
              <span className="inline-flex items-center gap-1.5 font-semibold text-[#171717]">
                <ShieldCheck className="h-4 w-4 text-[#01AC9F]" />
                Secure Enterprise Learning Management Ecosystem
              </span>
              <Link
                to="/verify-certificate"
                className="font-semibold text-[#86198F] hover:text-[#FF6B00] transition-colors"
              >
                Verify an issued certificate →
              </Link>
            </div>
          </div>
        </motion.div>
      </main>
    </div>
  );
}
