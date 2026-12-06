import React, { useState, useEffect } from 'react';
import { useNavigate, useLocation, Link } from 'react-router-dom';
import { motion, AnimatePresence } from 'framer-motion';
import {
  Mail, Lock, ShieldAlert, CheckCircle, Eye, EyeOff,
  ArrowRight, ArrowLeft, Sparkles, BookOpen, Trophy, Users
} from 'lucide-react';
import { useStudentAuth } from '@/hooks/useStudentAuth';
import Logo from '@/components/ui/Logo';
import GoogleSignInButton from '@/components/auth/GoogleSignInButton';

export default function StudentLoginPage() {
  const { login, googleLogin } = useStudentAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const [email, setEmail] = useState(location.state?.email || '');
  const [password, setPassword] = useState(
    location.state?.email === 'abhay.kumawat@xebia.com' ? 'student123' : ''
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
      const user = await login(email, password);
      const userRole = user.role?.toLowerCase();
      if (userRole === 'admin') {
        navigate('/admin/dashboard', { replace: true });
      } else {
        navigate('/student/dashboard', { replace: true });
      }
    } catch (err) {
      setServerError(err.message || 'Invalid Email or Password.');
    } finally {
      setLoading(false);
    }
  };

  const fillDemo = () => {
    setEmail('abhay.kumawat@xebia.com');
    setPassword('student123');
    setErrors({});
  };

  const stats = [
    { icon: BookOpen, label: 'Courses', value: '200+' },
    { icon: Users, label: 'Students', value: '12K+' },
    { icon: Trophy, label: 'Certifications', value: '500+' },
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
            <Logo subtitle="STUDENT PORTAL" />
          </Link>
        </div>

        <div className="relative z-10 my-auto max-w-lg space-y-7">
          <div className="inline-flex items-center gap-2 rounded-full border border-[#86198F]/20 bg-[#86198F]/[0.07] px-3.5 py-1.5">
            <Sparkles className="h-3.5 w-3.5 text-[#FF6B00]" />
            <span className="text-xs font-bold uppercase tracking-wider text-[#86198F]">
              AI-Powered Learning Experience
            </span>
          </div>

          <h1 className="font-display text-4xl font-extrabold leading-[1.12] tracking-tight text-[#171717] xl:text-5xl">
            Accelerate Your{' '}
            <span
              className="bg-clip-text text-transparent"
              style={{
                backgroundImage: 'linear-gradient(90deg, #86198F 0%, #FF6B00 100%)',
              }}
            >
              Career Growth
            </span>
          </h1>

          <p className="max-w-md text-base leading-relaxed text-[#555555]">
            Access world-class enterprise training programs, certifications, and hands-on projects — all in one unified Xebia Academy workspace.
          </p>

          <div className="grid grid-cols-3 gap-4 pt-2">
            {stats.map(({ icon: Icon, label, value }) => (
              <div key={label} className="rounded-2xl border border-[#E5E7EB] bg-[#F8F9FC] p-4">
                <div className="flex items-center gap-2">
                  <Icon className="h-4 w-4 text-[#FF6B00]" />
                  <span className="font-display text-xl font-extrabold text-[#171717]">{value}</span>
                </div>
                <p className="mt-1 text-xs font-semibold text-[#555555]">{label}</p>
              </div>
            ))}
          </div>

          <div className="rounded-2xl border border-[#E5E7EB] bg-[#F8F9FC] p-5">
            <p className="text-sm italic leading-relaxed text-[#252525]">
              "Xebia Academy transformed how our team learns. The structured curriculum and real-world projects helped us close critical skill gaps in under 3 months."
            </p>
            <div className="mt-4 flex items-center gap-3">
              <div
                className="flex h-8 w-8 items-center justify-center rounded-full text-xs font-black text-white"
                style={{ background: 'linear-gradient(135deg, #86198F 0%, #FF6B00 100%)' }}
              >
                R
              </div>
              <div>
                <p className="text-xs font-bold text-[#171717]">Rahul Sharma</p>
                <p className="text-[11px] text-[#555555]">Engineering Lead, Tech Corp</p>
              </div>
            </div>
          </div>
        </div>

        <p className="relative z-10 text-xs font-medium text-[#555555]">
          © {new Date().getFullYear()} Xebia Academy. All rights reserved.
        </p>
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

          <div className="mb-6">
            <h2 className="font-display text-2xl font-extrabold tracking-tight text-[#171717] sm:text-3xl">
              Student Sign In
            </h2>
            <p className="mt-1.5 text-sm text-[#555555]">
              Continue with your Google account or sign in with email
            </p>
          </div>

          <div className="mb-5 space-y-3">
            <GoogleSignInButton
              onCredential={async (idToken) => {
                const user = await googleLogin(idToken);
                if (user?.role === 'ADMIN') {
                  navigate('/admin/dashboard', { replace: true });
                } else {
                  navigate('/student/dashboard', { replace: true });
                }
              }}
              buttonText="continue_with"
              portalLabel="Student Portal"
            />
            <div className="relative flex items-center py-1">
              <div className="flex-grow border-t border-[#E5E7EB]" />
              <span className="mx-3 shrink-0 text-[11px] font-bold uppercase tracking-wider text-[#555555]">
                or with credentials
              </span>
              <div className="flex-grow border-t border-[#E5E7EB]" />
            </div>
          </div>

          <AnimatePresence mode="wait">
            {successMessage && (
              <motion.div
                key="success"
                initial={{ opacity: 0, y: -8 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: -8 }}
                className="mb-5 flex items-center gap-3 rounded-xl border border-emerald-200 bg-emerald-50 p-3.5 text-xs text-emerald-700"
              >
                <CheckCircle className="h-4 w-4 shrink-0" />
                <p className="font-semibold">{successMessage}</p>
              </motion.div>
            )}
            {serverError && (
              <motion.div
                key="error"
                initial={{ opacity: 0, y: -8 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: -8 }}
                className="mb-5 flex items-center gap-3 rounded-xl border border-red-200 bg-red-50 p-3.5 text-xs text-red-700"
              >
                <ShieldAlert className="h-4 w-4 shrink-0" />
                <p className="font-semibold">{serverError}</p>
              </motion.div>
            )}
          </AnimatePresence>

          <form className="space-y-5" onSubmit={handleSubmit}>
            <div className="space-y-1.5">
              <label className="block text-xs font-bold uppercase tracking-wider text-[#555555]">
                Email Address
              </label>
              <div className="relative">
                <Mail className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#555555]" />
                <input
                  type="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="you@xebia.com"
                  className={`w-full rounded-xl border bg-white py-3 pl-10 pr-4 text-sm text-[#171717] placeholder:text-[#555555]/60 outline-none transition-all focus:ring-2 focus:ring-[#86198F]/15 ${
                    errors.email
                      ? 'border-red-400 focus:border-red-500'
                      : 'border-[#E5E7EB] hover:border-[#86198F]/40 focus:border-[#86198F]'
                  }`}
                />
              </div>
              {errors.email && (
                <p className="mt-1 text-xs font-medium text-red-600">{errors.email}</p>
              )}
            </div>

            <div className="space-y-1.5">
              <label className="block text-xs font-bold uppercase tracking-wider text-[#555555]">
                Password
              </label>
              <div className="relative">
                <Lock className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#555555]" />
                <input
                  type={showPassword ? 'text' : 'password'}
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="••••••••"
                  className={`w-full rounded-xl border bg-white py-3 pl-10 pr-10 text-sm text-[#171717] placeholder:text-[#555555]/60 outline-none transition-all focus:ring-2 focus:ring-[#86198F]/15 ${
                    errors.password
                      ? 'border-red-400 focus:border-red-500'
                      : 'border-[#E5E7EB] hover:border-[#86198F]/40 focus:border-[#86198F]'
                  }`}
                />
                <button
                  type="button"
                  onClick={() => setShowPassword(!showPassword)}
                  className="absolute right-3.5 top-1/2 -translate-y-1/2 border-0 bg-transparent p-0 text-[#555555] hover:text-[#171717] cursor-pointer"
                >
                  {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                </button>
              </div>
              {errors.password && (
                <p className="mt-1 text-xs font-medium text-red-600">{errors.password}</p>
              )}
            </div>

            <div className="flex items-center justify-between">
              <label className="flex cursor-pointer items-center gap-2">
                <input
                  id="remember-me"
                  type="checkbox"
                  defaultChecked
                  className="h-4 w-4 cursor-pointer rounded border-[#E5E7EB] text-[#86198F] focus:ring-[#86198F]"
                />
                <span className="text-xs font-medium text-[#555555]">Remember me</span>
              </label>
              <Link
                to="/student/forgot-password"
                className="text-xs font-bold text-[#86198F] transition-colors hover:text-[#FF6B00]"
              >
                Forgot password?
              </Link>
            </div>

            <button
              type="submit"
              disabled={loading}
              className="flex w-full cursor-pointer items-center justify-center gap-2 rounded-xl bg-[#FF6B00] py-3 text-sm font-bold text-white shadow-md shadow-[#FF6B00]/25 transition-all hover:bg-[#E65D00] disabled:cursor-not-allowed disabled:opacity-60"
            >
              {loading ? (
                <>
                  <div className="h-4 w-4 animate-spin rounded-full border-2 border-white/30 border-t-white" />
                  <span>Signing In...</span>
                </>
              ) : (
                <>
                  <span>Sign In</span>
                  <ArrowRight className="h-4 w-4" />
                </>
              )}
            </button>
          </form>

          {/* Demo Credentials */}
          <div className="mt-6 flex items-center justify-between rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3.5">
            <div>
              <p className="text-[10px] font-bold uppercase tracking-wider text-[#86198F]">Demo Account</p>
              <p className="mt-0.5 font-mono text-xs font-semibold text-[#171717]">abhay.kumawat@xebia.com</p>
              <p className="font-mono text-[11px] text-[#555555]">Password: student123</p>
            </div>
            <button
              type="button"
              onClick={fillDemo}
              className="rounded-lg border border-[#86198F]/25 bg-white px-3 py-1.5 text-xs font-bold text-[#86198F] hover:bg-[#86198F] hover:text-white transition-colors cursor-pointer"
            >
              Auto-Fill
            </button>
          </div>

          <p className="mt-5 text-center text-xs text-[#555555]">
            Don&apos;t have an account?{' '}
            <Link
              to="/student/register"
              className="font-bold text-[#86198F] transition-colors hover:text-[#FF6B00]"
            >
              Create account
            </Link>
          </p>
        </motion.div>
      </div>
    </div>
  );
}
