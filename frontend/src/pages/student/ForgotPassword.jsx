import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { motion } from 'framer-motion';
import { Mail, ShieldAlert, CheckCircle, ArrowLeft } from 'lucide-react';
import { studentAuthService } from '@/services/studentAuthService';
import Button from '@/components/ui/Button';
import Input from '@/components/ui/Input';
import Logo from '@/components/ui/Logo';

export default function StudentForgotPasswordPage() {
  const [email, setEmail] = useState('');
  const [loading, setLoading] = useState(false);
  const [success, setSuccess] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    
    if (!email) {
      setError('Please enter your email address.');
      return;
    }

    setLoading(true);
    try {
      await studentAuthService.forgotPassword(email);
      setSuccess(true);
    } catch (err) {
      setError(err.message || 'Failed to submit request.');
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
          <Logo subtitle="ACCOUNT RECOVERY" />
          <h1 className="mt-5 font-display text-2xl font-extrabold tracking-tight text-[#171717] sm:text-3xl">
            Reset Password
          </h1>
          <p className="mt-1.5 text-sm text-[#555555]">
            Enter your student email to request a recovery link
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
              <p className="text-sm font-bold text-[#171717]">Recovery Link Sent!</p>
              <p className="text-xs leading-relaxed text-[#555555]">
                If the email matches a student account, we have sent instructions to reset your password.
              </p>
            </div>
            <Link to="/student/login" className="block">
              <Button className="w-full">Back to Login</Button>
            </Link>
          </motion.div>
        ) : (
          <form className="space-y-5" onSubmit={handleSubmit}>
            <div className="relative">
              <Input
                label="Student Email Address"
                type="email"
                required
                placeholder="abhay.kumawat@xebia.com"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="pr-10"
              />
              <Mail className="pointer-events-none absolute right-3.5 top-[38px] h-4 w-4 text-[#555555]" />
            </div>

            <Button
              type="submit"
              disabled={loading}
              variant="primary"
              className="w-full py-3 text-sm font-bold"
            >
              {loading ? 'Sending link...' : 'Send Recovery Link'}
            </Button>

            <div className="pt-2 text-center">
              <Link
                to="/student/login"
                className="inline-flex items-center gap-2 text-xs font-bold text-[#555555] hover:text-[#86198F]"
              >
                <ArrowLeft className="h-3.5 w-3.5" /> Back to Login
              </Link>
            </div>
          </form>
        )}
      </motion.div>
    </div>
  );
}
