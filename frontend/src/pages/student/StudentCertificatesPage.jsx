import React, { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Award, Download, ExternalLink, CheckCircle2, FileCheck2, Hourglass, RefreshCw } from 'lucide-react';
import PageHeader from '@/components/layout/PageHeader';
import { assessmentPlatformService } from '@/services/assessmentPlatformService';
import { useToast } from '@/hooks/useToast';

export default function StudentCertificatesPage() {
  const navigate = useNavigate();
  const { showToast } = useToast();
  const [data, setData] = useState({ certificates: [], stats: {} });
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await assessmentPlatformService.studentListCertificates();
      setData(res || { certificates: [], stats: {} });
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to load certificates', 'error');
    } finally {
      setLoading(false);
    }
  }, [showToast]);

  useEffect(() => {
    load();
  }, [load]);

  const stats = data.stats || {};
  const certs = data.certificates || [];

  return (
    <div className="space-y-6">
      <PageHeader
        title="My Certificates"
        description="Download verified PDF certificates and share public QR verification links for passed assessments."
        action={
          <button
            type="button"
            onClick={load}
            className="inline-flex items-center gap-1.5 rounded-xl border border-[#E5E7EB] bg-white px-4 py-2 text-xs font-bold text-[#171717]"
          >
            <RefreshCw className="h-3.5 w-3.5" /> Refresh
          </button>
        }
      />

      {/* 4 Summary Cards */}
      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        {[
          { label: 'Total Certificates', value: stats.totalCertificates ?? 0, icon: Award, color: '#86198F', bg: 'rgba(134, 25, 143, 0.10)' },
          { label: 'Completed Assessments', value: stats.completedAssessments ?? 0, icon: FileCheck2, color: '#01AC9F', bg: 'rgba(1, 172, 159, 0.10)' },
          { label: 'Passed Assessments', value: stats.passedAssessments ?? 0, icon: CheckCircle2, color: '#10B981', bg: 'rgba(16, 185, 129, 0.10)' },
          { label: 'Pending Results', value: stats.pendingResults ?? 0, icon: Hourglass, color: '#FF6B00', bg: 'rgba(255, 107, 0, 0.10)' },
        ].map((c) => {
          const Icon = c.icon;
          return (
            <div key={c.label} className="rounded-2xl border border-[#E5E7EB] bg-white p-4 shadow-xs">
              <div className="flex h-9 w-9 items-center justify-center rounded-xl" style={{ backgroundColor: c.bg, color: c.color }}>
                <Icon className="h-4 w-4" />
              </div>
              <p className="mt-3 text-2xl font-extrabold text-[#171717]">{c.value}</p>
              <p className="text-xs font-semibold text-[#555555]">{c.label}</p>
            </div>
          );
        })}
      </div>

      {loading ? (
        <div className="py-14 text-center text-sm text-[#555555]">Loading your certificates...</div>
      ) : certs.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-[#E5E7EB] bg-white p-12 text-center space-y-2">
          <Award className="mx-auto h-10 w-10 text-[#86198F]/40" />
          <p className="text-sm font-bold text-[#171717]">No certificates earned yet</p>
          <p className="text-xs text-[#555555]">
            Pass assigned quizzes with certificate issuance enabled and await official result publication.
          </p>
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
          {certs.map((c) => (
            <div key={c.certificateId} className="overflow-hidden rounded-2xl border border-[#E5E7EB] bg-white shadow-card">
              <div className="h-2 bg-gradient-to-r from-[#86198F] to-[#FF6B00]" />
              <div className="p-6 space-y-4">
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <span className="font-mono text-xs font-bold text-[#86198F]">{c.certificateId}</span>
                    <h3 className="mt-1 text-lg font-extrabold text-[#171717]">{c.assessmentName}</h3>
                    <p className="text-xs font-medium text-[#555555]">Course: {c.courseName}</p>
                  </div>
                  <span className={`rounded-lg px-2.5 py-0.5 text-xs font-extrabold ${
                    c.status === 'VALID' ? 'bg-emerald-50 text-emerald-700' : 'bg-red-50 text-red-700'
                  }`}>
                    {c.status}
                  </span>
                </div>

                <div className="grid grid-cols-2 gap-2 rounded-xl bg-[#F8F9FC] p-3.5 text-xs text-[#555555]">
                  <span>Score: <strong className="text-[#171717]">{c.finalScoreDisplay}</strong></span>
                  <span>Instructor: <strong className="text-[#171717]">{c.teacherName}</strong></span>
                  <span>Issued: <strong className="text-[#171717]">{c.issuedAt ? new Date(c.issuedAt).toLocaleDateString() : '—'}</strong></span>
                  <span>Completed: <strong className="text-[#171717]">{c.completionDate ? new Date(c.completionDate).toLocaleDateString() : '—'}</strong></span>
                </div>

                <div className="flex flex-wrap gap-2.5 pt-1">
                  <button
                    type="button"
                    disabled={c.status !== 'VALID'}
                    onClick={() => assessmentPlatformService.studentDownloadCertificatePdf(c.certificateId)}
                    className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl bg-[#FF6B00] px-4 py-2.5 text-xs font-bold text-white hover:bg-[#E65D00] disabled:opacity-40"
                  >
                    <Download className="h-4 w-4" /> Download PDF
                  </button>
                  <button
                    type="button"
                    onClick={() => navigate(`/verify-certificate/${c.certificateId}`)}
                    className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl border border-[#E5E7EB] bg-white px-4 py-2.5 text-xs font-bold text-[#171717] hover:border-[#86198F]"
                  >
                    <ExternalLink className="h-4 w-4" /> Verify Certificate
                  </button>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
