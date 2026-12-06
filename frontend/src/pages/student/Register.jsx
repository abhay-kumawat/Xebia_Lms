import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { motion } from 'framer-motion';
import { Mail, User, AlertTriangle, Eye, EyeOff, ArrowLeft, ArrowRight } from 'lucide-react';
import { useStudentAuth } from '@/hooks/useStudentAuth';
import Button from '@/components/ui/Button';
import Input from '@/components/ui/Input';
import StudentLogo from '@/components/ui/StudentLogo';
import GoogleSignInButton from '@/components/auth/GoogleSignInButton';

export default function StudentRegisterPage() {
  const { register, googleLogin } = useStudentAuth();
  const navigate = useNavigate();

  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);
  
  const [loading, setLoading] = useState(false);
  const [errors, setErrors] = useState({});
  const [serverError, setServerError] = useState('');

  const validate = () => {
    const e = {};
    if (!fullName.trim()) {
      e.fullName = 'Full Name is required';
    }

    if (!email) {
      e.email = 'Email address is required';
    } else if (!/\S+@\S+\.\S+/.test(email)) {
      e.email = 'Please enter a valid email address';
    }

    const passwordRegex = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[@$!%*?&])[A-Za-z\d@$!%*?&]{8,}$/;
    if (!password) {
      e.password = 'Password is required';
    } else if (password.length < 8) {
      e.password = 'Password must be at least 8 characters long';
    } else if (!passwordRegex.test(password)) {
      e.password = 'Password must contain an uppercase letter, lowercase letter, number, and special character';
    }

    if (!confirmPassword) {
      e.confirmPassword = 'Confirm Password is required';
    } else if (confirmPassword !== password) {
      e.confirmPassword = 'Passwords do not match';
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
      await register(fullName, email, password);
      navigate('/student/login', { 
        state: { successMsg: 'Account created successfully. Please sign in.' } 
      });
    } catch (err) {
      setServerError(err.message || 'Registration failed. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div
      className="relative flex min-h-screen items-center justify-center px-4 py-12"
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
          to="/student/login"
          className="group inline-flex items-center gap-2 text-xs font-bold text-[#555555] transition-colors hover:text-[#86198F]"
        >
          <ArrowLeft className="h-3.5 w-3.5 transition-transform group-hover:-translate-x-0.5" />
          Back to Sign In
        </Link>

        <div className="flex flex-col items-center justify-center text-center">
          <StudentLogo size="lg" />
          <span className="mt-3 rounded-full bg-[#86198F]/10 px-3 py-1 text-[10px] font-bold uppercase tracking-wider text-[#86198F]">
            Student Registration
          </span>
          <h1 className="mt-3 font-display text-2xl font-extrabold tracking-tight text-[#171717] sm:text-3xl">
            Create Account
          </h1>
          <p className="mt-1 text-sm text-[#555555]">
            Register instantly with Google or create a student account below
          </p>
        </div>

        <div className="space-y-3">
          <GoogleSignInButton
            onCredential={async (idToken) => {
              await googleLogin(idToken);
              navigate('/student/dashboard', { replace: true });
            }}
            buttonText="signup_with"
            portalLabel="Student Portal"
          />
          <div className="relative flex items-center py-1">
            <div className="flex-grow border-t border-[#E5E7EB]" />
            <span className="mx-3 shrink-0 text-[11px] font-bold uppercase tracking-wider text-[#555555]">
              or register with email
            </span>
            <div className="flex-grow border-t border-[#E5E7EB]" />
          </div>
        </div>

        {serverError && (
          <motion.div
            initial={{ opacity: 0, scale: 0.96 }}
            animate={{ opacity: 1, scale: 1 }}
            className="flex items-center gap-3 rounded-xl border border-red-200 bg-red-50 p-3.5 text-xs text-red-700"
          >
            <AlertTriangle className="h-4 w-4 shrink-0 text-red-600" />
            <p className="font-semibold">{serverError}</p>
          </motion.div>
        )}

        <form className="space-y-4" onSubmit={handleSubmit}>
          <div className="relative">
            <Input
              label="Full Name"
              type="text"
              required
              placeholder="Enter your full name"
              value={fullName}
              error={errors.fullName}
              onChange={(e) => setFullName(e.target.value)}
              className="pr-10"
            />
            <User className="pointer-events-none absolute right-3.5 top-[38px] h-4 w-4 text-[#555555]" />
          </div>

          <div className="relative">
            <Input
              label="Email Address"
              type="email"
              required
              placeholder="Enter your email address"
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
              type={showPassword ? 'text' : 'password'}
              required
              placeholder="••••••••"
              value={password}
              error={errors.password}
              onChange={(e) => setPassword(e.target.value)}
              className="pr-10"
            />
            <button
              type="button"
              onClick={() => setShowPassword(!showPassword)}
              className="absolute right-3.5 top-[38px] text-[#555555] hover:text-[#171717] cursor-pointer"
            >
              {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
            </button>
          </div>

          <div className="relative">
            <Input
              label="Confirm Password"
              type={showConfirmPassword ? 'text' : 'password'}
              required
              placeholder="••••••••"
              value={confirmPassword}
              error={errors.confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
              className="pr-10"
            />
            <button
              type="button"
              onClick={() => setShowConfirmPassword(!showConfirmPassword)}
              className="absolute right-3.5 top-[38px] text-[#555555] hover:text-[#171717] cursor-pointer"
            >
              {showConfirmPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
            </button>
          </div>

          <Button
            type="submit"
            disabled={loading}
            variant="cta"
            className="mt-2 w-full py-3 text-sm font-bold"
          >
            {loading ? (
              <>
                <div className="h-4 w-4 animate-spin rounded-full border-2 border-white border-t-transparent" />
                Creating account...
              </>
            ) : (
              <>
                <span>Create Student Account</span>
                <ArrowRight className="h-4 w-4" />
              </>
            )}
          </Button>
        </form>

        <div className="border-t border-[#E5E7EB] pt-4 text-center text-sm text-[#555555]">
          Already have an account?{' '}
          <Link
            to="/student/login"
            className="font-bold text-[#86198F] transition-colors hover:text-[#FF6B00]"
          >
            Sign In
          </Link>
        </div>
      </motion.div>
    </div>
  );
}
