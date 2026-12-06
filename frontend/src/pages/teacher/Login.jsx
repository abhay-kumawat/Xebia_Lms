import React, { useState, useEffect } from 'react';
import { useNavigate, useLocation, Link } from 'react-router-dom';
import { motion, AnimatePresence } from 'framer-motion';
import {
  Mail, Lock, ShieldAlert, Eye, EyeOff, ArrowRight,
  ArrowLeft, BookOpen, GraduationCap, Users, Sparkles
} from 'lucide-react';
import { useTeacherAuth } from '@/hooks/useTeacherAuth';
import Logo from '@/components/ui/Logo';
import GoogleSignInButton from '@/components/auth/GoogleSignInButton';

export default function TeacherLoginPage() {
  const { login, googleLogin } = useTeacherAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const [email, setEmail] = useState(location.state?.email || '');
  const [password, setPassword] = useState(
    location.state?.email === 'teacher@xebia.com' ? 'teacher123' : ''
  );
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [errors, setErrors] = useState({});
  const [serverError, setServerError] = useState('');
  const [successMessage, setSuccessMessage] = useState(location.state?.successMsg || '');

  useEffect(() => {
    if (successMessage) {
      const timer = setTimeout(() => setSuccessMessage(''), 5000);
      return () => clearTimeout(timer);
    }
  }, [successMessage]);

  const validate = () => {
    const e = {};
    if (!email) e.email = 'Email address is required';
    else if (!/\S+@\S+\.\S+/.test(email)) e.email = 'Please enter a valid email address';
    if (!password) e.password = 'Password is required';
    setErrors(e);
    return Object.keys(e).length === 0;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setServerError('');
    setSuccessMessage('');
    if (!validate()) return;
    setLoading(true);
    try {
      await login(email, password);
      navigate('/teacher/dashboard', { replace: true });
    } catch (err) {
      setServerError(err.message || 'Invalid Email or Password.');
    } finally {
      setLoading(false);
    }
  };

  const autofillCredentials = () => {
    setEmail('teacher@xebia.com');
    setPassword('teacher123');
    setErrors({});
  };

  const stats = [
    { icon: BookOpen, label: 'Curriculums', value: '120+' },
    { icon: Users, label: 'Active Students', value: '1,500+' },
    { icon: GraduationCap, label: 'Passing Rate', value: '94%' },
  ];

  return (
    <div
      className="flex min-h-screen flex-col lg:flex-row"
      style={{
        background:
          'radial-gradient(ellipse 80% 45% at 50% 0%, rgba(134, 25, 143, 0.05) 0%, #F8F9FC 65%)',
        backgroundColor: '#F8F9FC',
      }}
    >
      {/* Left Branding Panel */}
      <div className="relative hidden flex-col justify-between overflow-hidden border-r border-[#E5E7EB] bg-white p-12 lg:flex lg:w-[50%]">
        <div
          aria-hidden="true"
          className="pointer-events-none absolute -top-24 -left-24 h-80 w-80 rounded-full blur-3xl"
          style={{ background: 'rgba(134, 25, 143, 0.08)' }}
        />
        <div
          aria-hidden="true"
          className="pointer-events-none absolute -bottom-24 -right-24 h-80 w-80 rounded-full blur-3xl"
          style={{ background: 'rgba(255, 107, 0, 0.08)' }}
        />

        <div className="relative z-10">
          <Link to="/">
            <Logo subtitle="INSTRUCTOR PORTAL" />
          </Link>
        </div>

        <div className="relative z-10 my-auto max-w-lg space-y-6">
          <div className="inline-flex items-center gap-2 rounded-full border border-[#FF6B00]/25 bg-[#FF6B00]/[0.08] px-3.5 py-1.5 text-xs font-bold text-[#E65D00]">
            <Sparkles className="h-3.5 w-3.5" />
            <span>Instructor Workspace</span>
          </div>

          <h1 className="font-display text-4xl font-extrabold leading-[1.12] tracking-tight text-[#171717] xl:text-5xl">
            Powering Next-Gen{' '}
            <span
              className="bg-clip-text text-transparent"
              style={{
                backgroundImage: 'linear-gradient(90deg, #86198F 0%, #FF6B00 100%)',
              }}
            >
              Enterprise Education.
            </span>
          </h1>

          <p className="max-w-md text-base leading-relaxed text-[#555555]">
            Publish courses, configure assessments, monitor student progress, and analyze training statistics from one centralized instructor dashboard.
          </p>

          <div className="grid grid-cols-3 gap-4 border-t border-[#E5E7EB] pt-6">
            {stats.map((s, i) => (
              <div key={i} className="rounded-2xl border border-[#E5E7EB] bg-[#F8F9FC] p-4">
                <div className="flex items-center gap-2 text-[#FF6B00]">
                  <s.icon className="h-4 w-4" />
                  <span className="font-display text-lg font-extrabold text-[#171717]">{s.value}</span>
                </div>
                <p className="mt-1 text-[11px] font-bold uppercase tracking-wider text-[#555555]">{s.label}</p>
              </div>
            ))}
          </div>
        </div>

        <div className="relative z-10 text-xs font-medium text-[#555555]">
          © {new Date().getFullYear()} Xebia Academy Global. All rights reserved.
        </div>
      </div>

      {/* Right Login Panel */}
      <div className="flex flex-1 flex-col items-center justify-center px-5 py-10 sm:px-10 lg:px-16">
        <motion.div
          initial={{ opacity: 0, y: 18 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.45 }}
          className="w-full max-w-md rounded-2xl border border-[#E5E7EB] bg-white p-8 shadow-card"
        >
          <div className="mb-6 flex items-center justify-between">
            <Link
              to="/portal-selector"
              className="group inline-flex items-center gap-2 text-xs font-bold text-[#555555] transition-colors hover:text-[#86198F]"
            >
              <ArrowLeft className="h-3.5 w-3.5 transition-transform group-hover:-translate-x-0.5" />
              Back to Portal Selector
            </Link>
            <div className="lg:hidden">
              <Logo iconOnly />
            </div>
          </div>

          <div className="space-y-3 mb-5">
            <h2 className="font-display text-2xl font-extrabold tracking-tight text-[#171717]">
              Teacher Portal Sign In
            </h2>
            <p className="text-sm text-[#555555]">
              Invited teachers sign in with their authorized Google account, or use credentials below.
            </p>

            <div className="pt-1">
              <GoogleSignInButton
                onCredential={async (idToken) => {
                  const user = await googleLogin(idToken);
                  if (user?.role === 'ADMIN') {
                    navigate('/admin/dashboard', { replace: true });
                  } else {
                    navigate('/teacher/dashboard', { replace: true });
                  }
                }}
                buttonText="continue_with"
                portalLabel="Teacher Portal"
              />
            </div>

            <div className="relative flex items-center py-1">
              <div className="flex-grow border-t border-[#E5E7EB]" />
              <span className="mx-3 shrink-0 text-[11px] font-bold uppercase tracking-wider text-[#555555]">
                or use password login
              </span>
              <div className="flex-grow border-t border-[#E5E7EB]" />
            </div>

            <button
              onClick={autofillCredentials}
              type="button"
              className="inline-flex cursor-pointer items-center gap-2 rounded-xl border border-dashed border-[#86198F]/35 bg-[#86198F]/[0.06] px-4 py-2 text-xs font-bold text-[#86198F] transition-all hover:bg-[#86198F]/10"
            >
              <span>Auto-Fill Demo Account</span>
              <ArrowRight className="h-3.5 w-3.5" />
            </button>
          </div>

          <form onSubmit={handleSubmit} className="space-y-5">
            <AnimatePresence>
              {serverError && (
                <motion.div
                  initial={{ opacity: 0, y: -8 }}
                  animate={{ opacity: 1, y: 0 }}
                  exit={{ opacity: 0, y: -8 }}
                  className="flex items-start gap-3 rounded-xl border border-red-200 bg-red-50 p-3.5 text-xs font-semibold text-red-700"
                >
                  <ShieldAlert className="h-4 w-4 shrink-0 mt-0.5" />
                  <span>{serverError}</span>
                </motion.div>
              )}
            </AnimatePresence>

            <div className="space-y-1.5">
              <label className="text-xs font-bold uppercase tracking-wider text-[#555555]">Email Address</label>
              <div className="relative">
                <Mail className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#555555]" />
                <input
                  type="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  className={`w-full rounded-xl border bg-white py-3 pl-10 pr-4 text-sm text-[#171717] outline-none transition-all focus:ring-2 focus:ring-[#86198F]/15 ${
                    errors.email ? 'border-red-400 focus:border-red-500' : 'border-[#E5E7EB] hover:border-[#86198F]/40 focus:border-[#86198F]'
                  }`}
                  placeholder="name@xebia.com"
                />
              </div>
              {errors.email && <p className="text-xs font-semibold text-red-600">{errors.email}</p>}
            </div>

            <div className="space-y-1.5">
              <label className="text-xs font-bold uppercase tracking-wider text-[#555555]">Password</label>
              <div className="relative">
                <Lock className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#555555]" />
                <input
                  type={showPassword ? 'text' : 'password'}
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  className={`w-full rounded-xl border bg-white py-3 pl-10 pr-10 text-sm text-[#171717] outline-none transition-all focus:ring-2 focus:ring-[#86198F]/15 ${
                    errors.password ? 'border-red-400 focus:border-red-500' : 'border-[#E5E7EB] hover:border-[#86198F]/40 focus:border-[#86198F]'
                  }`}
                  placeholder="••••••••"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword(!showPassword)}
                  className="absolute right-3.5 top-1/2 -translate-y-1/2 cursor-pointer border-0 bg-transparent text-[#555555] hover:text-[#171717]"
                >
                  {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                </button>
              </div>
              {errors.password && <p className="text-xs font-semibold text-red-600">{errors.password}</p>}
            </div>

            <button
              type="submit"
              disabled={loading}
              className="mt-2 flex w-full cursor-pointer items-center justify-center gap-2 rounded-xl bg-[#86198F] py-3 text-sm font-bold text-white shadow-md shadow-[#86198F]/20 transition-all hover:bg-[#701478] disabled:opacity-50"
            >
              <span>{loading ? 'Signing in...' : 'Sign In as Teacher'}</span>
              {!loading && <ArrowRight className="h-4 w-4" />}
            </button>
          </form>

          <div className="mt-6 rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3.5 text-center">
            <p className="text-[10px] font-bold uppercase tracking-wider text-[#FF6B00]">Demo Credentials</p>
            <p className="mt-1 font-mono text-xs text-[#171717]">teacher@xebia.com / teacher123</p>
          </div>
        </motion.div>
      </div>
    </div>
  );
}
