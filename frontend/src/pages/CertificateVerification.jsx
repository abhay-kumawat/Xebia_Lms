import React, { useCallback, useEffect, useState } from 'react';
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import { Search, ShieldCheck, ShieldAlert, Award, ArrowLeft, Clock } from 'lucide-react';
import Logo from '@/components/common/Logo';
import { assessmentPlatformService } from '@/services/assessmentPlatformService';

export default function CertificateVerification() {
  const { certificateId: routeCertId } = useParams();
  const location = useLocation();
  const navigate = useNavigate();

  const [searchId, setSearchId] = useState('');
  const [result, setResult] = useState(null);
  const [errorMsg, setErrorMsg] = useState('');
  const [loading, setLoading] = useState(false);

  const handleVerify = useCallback(async (idToVerify) => {
    const id = (idToVerify ?? searchId).trim();
    if (!id) return;
    setLoading(true);
    setErrorMsg('');
    setResult(null);
    try {
      const data = await assessmentPlatformService.verifyCertificatePublic(id);
      setResult(data);
    } catch (err) {
      setErrorMsg(err?.response?.data?.message || `No certificate record found for "${id}".`);
    } finally {
      setLoading(false);
    }
  }, [searchId]);

  useEffect(() => {
    const queryId = new URLSearchParams(location.search).get('id');
    const target = routeCertId || queryId;
    if (target) {
      setSearchId(target);
      handleVerify(target);
    }
  }, [routeCertId, location.search]);

  const statusTone =
    result?.status === 'VALID'
      ? { bg: 'bg-emerald-50 border-emerald-200 text-emerald-800', badge: 'bg-emerald-600 text-white', Icon: ShieldCheck }
      : result?.status === 'EXPIRED'
        ? { bg: 'bg-amber-50 border-amber-200 text-amber-800', badge: 'bg-amber-600 text-white', Icon: Clock }
        : { bg: 'bg-red-50 border-red-200 text-red-800', badge: 'bg-red-600 text-white', Icon: ShieldAlert };

  return (
    <div
      className="flex min-h-screen flex-col text-[#171717]"
      style={{
        background: 'radial-gradient(ellipse 80% 45% at 50% 0%, rgba(134, 25, 143, 0.06) 0%, #F8F9FC 65%)',
      }}
    >
      <header className="sticky top-0 z-30 border-b border-[#E5E7EB] bg-white/95 backdrop-blur-md">
        <div className="mx-auto flex max-w-5xl items-center justify-between px-6 py-3.5">
          <Logo />
          <button
            type="button"
            onClick={() => navigate('/')}
            className="inline-flex items-center gap-1.5 rounded-xl border border-[#E5E7EB] px-4 py-2 text-xs font-bold text-[#171717]"
          >
            <ArrowLeft className="h-3.5 w-3.5" /> Home
          </button>
        </div>
      </header>

      <main className="flex flex-1 items-center justify-center p-6">
        <div className="w-full max-w-xl rounded-3xl border border-[#E5E7EB] bg-white p-8 shadow-card space-y-6">
          <div className="text-center space-y-2">
            <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-2xl bg-gradient-to-br from-[#86198F] to-[#FF6B00] text-white shadow-md">
              <Award className="h-6 w-6" />
            </div>
            <h1 className="text-2xl font-extrabold text-[#171717]">Certificate Verification</h1>
            <p className="text-xs text-[#555555]">
              Verify authentic credentials issued by Xebia Academy LMS.
            </p>
          </div>

          <form
            onSubmit={(e) => {
              e.preventDefault();
              handleVerify();
            }}
            className="flex gap-2"
          >
            <div className="relative flex-1">
              <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#555555]" />
              <input
                value={searchId}
                onChange={(e) => setSearchId(e.target.value)}
                placeholder="Enter Certificate ID (e.g. XEB-2026-XXXXXXXX)"
                className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] py-3 pl-10 pr-4 text-sm outline-none focus:border-[#86198F] focus:bg-white"
              />
            </div>
            <button
              type="submit"
              disabled={loading}
              className="rounded-xl bg-[#86198F] px-5 py-3 text-xs font-bold text-white hover:bg-[#701a75] disabled:opacity-50"
            >
              {loading ? 'Checking...' : 'Verify'}
            </button>
          </form>

          {errorMsg && (
            <div className="flex items-start gap-2.5 rounded-2xl border border-red-200 bg-red-50 p-4 text-xs font-semibold text-red-700">
              <ShieldAlert className="mt-0.5 h-4 w-4 shrink-0" />
              <span>{errorMsg}</span>
            </div>
          )}

          {result && (
            <div className={`rounded-2xl border p-5 space-y-4 ${statusTone.bg}`}>
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2 font-extrabold text-sm">
                  <statusTone.Icon className="h-5 w-5" />
                  <span>{result.statusReason}</span>
                </div>
                <span className={`rounded-lg px-2.5 py-0.5 text-xs font-extrabold ${statusTone.badge}`}>
                  {result.status}
                </span>
              </div>

              <div className="grid grid-cols-1 gap-2.5 rounded-xl bg-white p-4 text-xs text-[#171717] sm:grid-cols-2">
                <div>
                  <p className="text-[#555555]">Certificate ID</p>
                  <p className="font-mono font-bold text-[#86198F]">{result.certificateId}</p>
                </div>
                <div>
                  <p className="text-[#555555]">Student Name</p>
                  <p className="font-bold">{result.studentName}</p>
                </div>
                <div>
                  <p className="text-[#555555]">Course Name</p>
                  <p className="font-bold">{result.courseName}</p>
                </div>
                <div>
                  <p className="text-[#555555]">Assessment Name</p>
                  <p className="font-bold">{result.assessmentName}</p>
                </div>
                <div>
                  <p className="text-[#555555]">Issue Date</p>
                  <p className="font-semibold">{result.issueDate ? new Date(result.issueDate).toLocaleDateString() : '—'}</p>
                </div>
                <div>
                  <p className="text-[#555555]">Issuing Teacher</p>
                  <p className="font-semibold">{result.issuingTeacher}</p>
                </div>
              </div>
            </div>
          )}
        </div>
      </main>
    </div>
  );
}
