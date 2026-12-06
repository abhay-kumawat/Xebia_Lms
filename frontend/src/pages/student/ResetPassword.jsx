import React, { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { motion } from 'framer-motion';
import { Lock, ShieldAlert, CheckCircle, Eye, EyeOff } from 'lucide-react';
import { studentAuthService } from '@/services/studentAuthService';
import Button from '@/components/ui/Button';
import Input from '@/components/ui/Input';
import Logo from '@/components/ui/Logo';
import { useToast } from '@/hooks/useToast';

export default function StudentResetPasswordPage() {
  const [searchParams] = useSearchParams();
  const { showToast } = useToast();
  
  const token = searchParams.get('token') || 'mock-reset-token';

  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    if (!password) {
      setError('Password is required.');
      return;
    }
    if (password.length < 6) {
      setError('Password must be at least 6 characters long.');
      return;
    }
    if (password !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }

    setLoading(true);
    try {
      await studentAuthService.resetPassword(token, password);
      setSuccess(true);
      showToast('Password has been updated!', 'success');
    } catch (err) {
      setError(err.message || 'Failed to reset password.');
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
        <div className="flex flex-col items-center justify-center text-center">
          <Logo subtitle="ACCOUNT SECURITY" />
          <h1 className="mt-5 font-display text-2xl font-extrabold tracking-tight text-[#171717] sm:text-3xl">
            Set New Password
          </h1>
          <p className="mt-1.5 text-sm text-[#555555]">
            Set a new secure password for your student profile
          </p>
        </div>

        {error && (
          <motion.div
            initial={{ opacity: 0, scale: 0.96 }}
            animate={{ opacity: 1, scale: 1 }}
            className="flex items-center gap-3 rounded-xl border border-red-200 bg-red-50 p-3.5 text-xs text-red-700"
          >
            <ShieldAlert className="h-4 w-4 shrink-0 text-red-600" />
            <p className="font-semibold">{error}</p>
          </motion.div>
        )}

        {success ? (
          <motion.div
            initial={{ opacity: 0, scale: 0.96 }}
            animate={{ opacity: 1, scale: 1 }}
            className="space-y-6 text-center"
          >
            <div className="flex justify-center">
              <div className="rounded-full bg-emerald-50 p-3 text-emerald-600">
                <CheckCircle className="h-10 w-10" />
              </div>
            </div>
            <div className="space-y-2">
              <p className="text-sm font-bold text-[#171717]">Reset Successful!</p>
              <p className="text-xs leading-relaxed text-[#555555]">
                Your password has been updated. You can now use your new password to log in.
              </p>
            </div>
            <Link to="/student/login" className="block">
              <Button className="w-full">Sign In Now</Button>
            </Link>
          </motion.div>
        ) : (
          <form className="space-y-5" onSubmit={handleSubmit}>
            <div className="space-y-4">
              <div className="relative">
                <Input
                  label="New Password"
                  type={showPassword ? 'text' : 'password'}
                  required
                  placeholder="••••••••"
                  value={password}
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
                  label="Confirm New Password"
                  type={showPassword ? 'text' : 'password'}
                  required
                  placeholder="••••••••"
                  value={confirmPassword}
                  onChange={(e) => setConfirmPassword(e.target.value)}
                  className="pr-10"
                />
                <Lock className="pointer-events-none absolute right-3.5 top-[38px] h-4 w-4 text-[#555555]" />
              </div>
            </div>

            <Button
              type="submit"
              disabled={loading}
              variant="primary"
              className="w-full py-3 text-sm font-bold"
            >
              {loading ? 'Updating password...' : 'Update Password'}
            </Button>
          </form>
        )}
      </motion.div>
    </div>
  );
}
