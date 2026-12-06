'use client';

import { useState } from 'react';
import { useNavigate, useLocation, Link } from 'react-router-dom';
import { motion } from 'framer-motion';
import { Mail, Lock, ShieldAlert, ArrowLeft, ArrowRight } from 'lucide-react';
import { useAuth } from '@/hooks/useAuth';
import Button from '@/components/ui/Button';
import Input from '@/components/ui/Input';
import Logo from '@/components/ui/Logo';
import GoogleSignInButton from '@/components/auth/GoogleSignInButton';

export default function LoginPage() {
  const { login, googleLogin } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  
  const [email, setEmail] = useState(location.state?.email || '');
  const [password, setPassword] = useState(
    location.state?.email === 'admin@xebia.com' ? 'admin123' :
    location.state?.email === 'john.doe@xebia.com' ? 'trainer123' :
    location.state?.email === 'sarah.c@xebia.com' ? 'manager123' : ''
  );
  const [loading, setLoading] = useState(false);
  const [errors, setErrors] = useState({});
  const [serverError, setServerError] = useState('');

  const from = location.state?.from?.pathname || '/admin/dashboard';

  const validate = () => {
    const e = {};
    if (!email) {
      e.email = 'Email address is required';
    } else if (!/\S+@\S+\.\S+/.test(email)) {
      e.email = 'Please enter a valid email address';
    }
    
    if (!password) {
      e.password = 'Password is required';
    } else if (password.length < 6) {
      e.password = 'Password must be at least 6 characters long';
    }
    
    setErrors(e);
    return Object.keys(e).length === 0;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setServerError('');
    if (!validate()) return;
    
    setLoading(true);
    try {
      await login(email, password);
      navigate(from, { replace: true });
    } catch (err) {
      let errorMsg;
      if (err.response) {
        errorMsg = err.response.data?.message
          || (err.response.status === 401 || err.response.status === 403
            ? 'Invalid email or password. Please try again.'
            : `Server error (${err.response.status}). Please try again.`);
      } else if (err.request) {
        errorMsg = `Can't reach the server at ${import.meta.env.VITE_API_URL || '/api'}. Make sure the backend is running and allows requests from this origin (CORS).`;
      } else {
        errorMsg = err.message || 'Something went wrong. Please try again.';
      }
      setServerError(errorMsg);
    } finally {
      setLoading(false);
    }
  };

  const fillDemo = () => {
    setEmail('admin@xebia.com');
    setPassword('admin123');
    setErrors({});
  };

  return (
    <div
      className="relative flex min-h-screen items-center justify-center px-4 py-12 overflow-hidden"
      style={{
        background:
          'radial-gradient(ellipse 80% 45% at 50% 0%, rgba(134, 25, 143, 0.06) 0%, #F8F9FC 65%)',
        backgroundColor: '#F8F9FC',
      }}
    >
      <motion.div
        initial={{ opacity: 0, y: 18 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.45 }}
        className="w-full max-w-md space-y-6 rounded-2xl border border-[#E5E7EB] bg-white p-8 shadow-card"
      >
        <Link
          to="/portal-selector"
          className="group inline-flex items-center gap-2 text-xs font-bold text-[#555555] transition-colors hover:text-[#86198F]"
        >
          <ArrowLeft className="h-3.5 w-3.5 transition-transform group-hover:-translate-x-0.5" />
          Back to Portal Selector
        </Link>

        <div className="flex flex-col items-center justify-center text-center">
          <Logo subtitle="ADMIN PANEL" />
          <h1 className="mt-5 font-display text-2xl font-extrabold tracking-tight text-[#171717] sm:text-3xl">
            Admin Sign In
          </h1>
          <p className="mt-1.5 text-sm text-[#555555]">
            Sign in with an authorized administrator Google account or credentials
          </p>
        </div>

        <div className="space-y-3">
          <GoogleSignInButton
            onCredential={async (idToken) => {
              await googleLogin(idToken);
              navigate(from, { replace: true });
            }}
            buttonText="continue_with"
            portalLabel="Admin Panel"
          />
          <div className="relative flex items-center py-1">
            <div className="flex-grow border-t border-[#E5E7EB]" />
            <span className="mx-3 shrink-0 text-[11px] font-bold uppercase tracking-wider text-[#555555]">
              or sign in with email
            </span>
            <div className="flex-grow border-t border-[#E5E7EB]" />
          </div>
        </div>

        {serverError && (
          <motion.div
            initial={{ opacity: 0, scale: 0.96 }}
            animate={{ opacity: 1, scale: 1 }}
            className="flex items-start gap-3 rounded-xl border border-red-200 bg-red-50 p-3.5 text-xs text-red-700"
          >
            <ShieldAlert className="h-4 w-4 shrink-0 mt-0.5 text-red-600" />
            <p className="font-medium">{serverError}</p>
          </motion.div>
        )}

        <form className="space-y-5" onSubmit={handleSubmit}>
          <div className="space-y-4">
            <div className="relative">
              <Input
                label="Email Address"
                type="email"
                required
                placeholder="admin@xebia.com"
                value={email}
                error={errors.email}
                onChange={(e) => setEmail(e.target.value)}
                className="pr-10"
              />
              <Mail className="pointer-events-none absolute right-3.5 top-[38px] h-4 w-4 text-[#555555]" />
            </div>

            <div className="relative">
              <Input
                label="Password"
                type="password"
                required
                placeholder="••••••••"
                value={password}
                error={errors.password}
                onChange={(e) => setPassword(e.target.value)}
                className="pr-10"
              />
              <Lock className="pointer-events-none absolute right-3.5 top-[38px] h-4 w-4 text-[#555555]" />
            </div>
          </div>

          <div className="flex items-center justify-between text-xs">
            <label className="flex items-center gap-2 cursor-pointer text-[#555555]">
              <input
                id="remember-me"
                name="remember-me"
                type="checkbox"
                defaultChecked
                className="h-4 w-4 rounded border-[#E5E7EB] text-[#86198F] focus:ring-[#86198F]"
              />
              <span>Remember me</span>
            </label>
            
            <button
              type="button"
              onClick={fillDemo}
              className="font-bold text-[#86198F] hover:text-[#FF6B00] transition-colors cursor-pointer"
            >
              Auto-fill Demo
            </button>
          </div>

          <Button
            type="submit"
            disabled={loading}
            variant="primary"
            className="w-full py-3 text-sm font-bold"
          >
            {loading ? (
              <>
                <div className="h-4 w-4 animate-spin rounded-full border-2 border-white border-t-transparent" />
                Signing in...
              </>
            ) : (
              <>
                <span>Sign In to Admin Panel</span>
                <ArrowRight className="h-4 w-4" />
              </>
            )}
          </Button>
        </form>

        <div className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3.5 text-center text-xs text-[#555555]">
          <p className="font-bold uppercase tracking-wider text-[10px] text-[#86198F]">Demo Account</p>
          <p className="mt-1 font-mono text-[#171717]">
            admin@xebia.com <span className="text-[#555555]">/</span> admin123
          </p>
        </div>
      </motion.div>
    </div>
  );
}
