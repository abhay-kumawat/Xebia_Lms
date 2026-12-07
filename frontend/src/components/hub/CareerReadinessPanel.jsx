import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Briefcase, Upload, CheckCircle2, AlertTriangle, Compass, FileText, ArrowRight, Info, Sparkles
} from 'lucide-react';
import { hubService } from '@/services/hubService';
import { useToast } from '@/hooks/useToast';
import { ReadinessGaugeRing } from '@/components/intelligence/IntelligenceCharts';

const STATUS_BADGE = {
  MET: 'bg-emerald-100 text-emerald-700 border-emerald-200',
  PARTIAL: 'bg-amber-100 text-[#FF6B00] border-amber-200',
  GAP: 'bg-red-100 text-red-700 border-red-200',
};

export default function CareerReadinessPanel() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [uploading, setUploading] = useState(false);
  const [updatingRole, setUpdatingRole] = useState(false);
  const { showToast } = useToast();

  useEffect(() => {
    hubService
      .getCareerReadiness()
      .then((res) => setData(res))
      .catch((err) => showToast(err?.response?.data?.message || 'Unable to load Career Readiness', 'error'))
      .finally(() => setLoading(false));
  }, []);

  const handleRoleChange = async (roleKey) => {
    setUpdatingRole(true);
    try {
      const updated = await hubService.selectTargetCareerRole(roleKey);
      setData(updated);
      showToast(`Target role switched to ${updated.targetRoleTitle}`, 'success');
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to update target role', 'error');
    } finally {
      setUpdatingRole(false);
    }
  };

  const handleResumeUpload = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploading(true);
    try {
      const updated = await hubService.uploadResume(file);
      setData(updated);
      showToast(`Resume analyzed: ${updated.extractedResumeSkills?.length || 0} skills extracted`, 'success');
    } catch (err) {
      showToast(err?.response?.data?.message || 'Resume upload failed', 'error');
    } finally {
      setUploading(false);
    }
  };

  if (loading) {
    return (
      <div className="rounded-2xl border border-[#E5E7EB] bg-white p-8 text-center text-xs font-bold text-[#86198F]">
        Evaluating LMS Competencies &amp; Resume Alignment...
      </div>
    );
  }

  if (!data) {
    return (
      <div className="rounded-2xl border border-amber-200 bg-amber-50 p-8 text-center text-sm font-bold text-amber-800">
        Career Readiness data is unavailable right now.
      </div>
    );
  }

  return (
    <div className="space-y-6">
      {/* Top Role Selector & Resume Analyzer */}
      <div className="grid gap-5 lg:grid-cols-3">
        <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900 flex flex-col items-center justify-center text-center">
          <ReadinessGaugeRing score={data.readinessScore || 0} label={data.targetRoleTitle || 'Role Readiness'} size={136} />
          <p className="mt-3 text-[11px] font-semibold text-[#555555] dark:text-slate-400">
            {data.readinessFormulaBreakdown}
          </p>
          <div className="mt-3 flex items-start gap-1.5 rounded-xl bg-amber-50 p-2.5 text-left text-[10px] font-semibold text-amber-800 dark:bg-amber-950/40 dark:text-amber-200">
            <Info className="mt-0.5 h-3.5 w-3.5 shrink-0" />
            <span>{data.disclaimer}</span>
          </div>
        </div>

        <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900 lg:col-span-2 space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <span className="inline-flex items-center gap-1 text-[11px] font-extrabold uppercase tracking-wider text-[#86198F]">
                <Briefcase className="h-3.5 w-3.5" /> Target Career Track
              </span>
              <h3 className="mt-1 font-display text-lg font-extrabold text-[#171717] dark:text-white">
                {data.targetRoleTitle}
              </h3>
            </div>

            <select
              disabled={updatingRole}
              value={data.targetRoleKey}
              onChange={(e) => handleRoleChange(e.target.value)}
              className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3.5 py-2 text-xs font-extrabold text-[#171717] outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
            >
              {(data.availableRoles || []).map((r) => (
                <option key={r.roleKey} value={r.roleKey}>
                  {r.title} ({r.track})
                </option>
              ))}
            </select>
          </div>

          {/* Resume Upload Box */}
          <div className="rounded-xl border border-dashed border-[#86198F]/40 bg-purple-50/40 p-4 dark:border-purple-800 dark:bg-purple-950/20">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div className="flex items-center gap-2.5">
                <FileText className="h-6 w-6 text-[#86198F]" />
                <div>
                  <p className="text-xs font-extrabold text-[#171717] dark:text-white">
                    {data.resumeFileName ? `Analyzed Resume: ${data.resumeFileName}` : 'Upload Resume for Automated Skill Extraction'}
                  </p>
                  <p className="text-[11px] text-[#555555] dark:text-slate-400">
                    Supports PDF, DOCX, DOC, TXT, MD (max 10 MB). Stored privately for your Career Profile.
                  </p>
                </div>
              </div>

              <label className="inline-flex items-center gap-1.5 rounded-xl bg-[#86198F] px-3.5 py-2 text-xs font-bold text-white hover:bg-[#701478] cursor-pointer">
                <Upload className="h-3.5 w-3.5" />
                {uploading ? 'Extracting Skills...' : data.resumeFileName ? 'Replace Resume' : 'Upload Resume'}
                <input type="file" accept=".pdf,.doc,.docx,.txt,.md" onChange={handleResumeUpload} className="hidden" />
              </label>
            </div>

            {(data.extractedResumeSkills || []).length > 0 && (
              <div className="mt-3 flex flex-wrap items-center gap-1.5">
                <span className="text-[10px] font-extrabold uppercase text-[#86198F]">Extracted Skills:</span>
                {data.extractedResumeSkills.map((sk) => (
                  <span key={sk} className="rounded-full bg-white px-2.5 py-0.5 text-[10px] font-bold text-[#171717] shadow-sm dark:bg-slate-800 dark:text-slate-200">
                    {sk}
                  </span>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>

      {/* Required Skill Comparison Matrix */}
      <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <h3 className="font-display text-base font-extrabold text-[#171717] dark:text-white">
          Role Skill Comparison &amp; Gap Matrix
        </h3>
        <div className="mt-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          {(data.skillComparison || []).map((row) => (
            <div key={row.skillName} className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3.5 dark:border-slate-800 dark:bg-slate-800/50">
              <div className="flex items-center justify-between">
                <span className="text-xs font-extrabold text-[#171717] dark:text-white">{row.skillName}</span>
                <span className={`rounded-full border px-2 py-0.5 text-[10px] font-extrabold ${STATUS_BADGE[row.status] || STATUS_BADGE.GAP}`}>
                  {row.status}
                </span>
              </div>
              <div className="mt-2 h-2 w-full overflow-hidden rounded-full bg-slate-200 dark:bg-slate-700">
                <div
                  className={`h-full rounded-full ${row.status === 'MET' ? 'bg-emerald-500' : row.status === 'PARTIAL' ? 'bg-[#FF6B00]' : 'bg-red-500'}`}
                  style={{ width: `${Math.min(100, row.studentPercent)}%` }}
                />
              </div>
              <p className="mt-1.5 text-[11px] font-semibold text-[#555555] dark:text-slate-400">
                Current: {row.studentPercent}% · Target: {row.targetPercent}%
              </p>
              <p className="mt-0.5 text-[10px] text-[#555555] dark:text-slate-400">{row.evidenceSource}</p>
            </div>
          ))}
        </div>
      </div>

      {/* Recommendations: Courses + Challenges + Interview Roadmap */}
      <div className="grid gap-6 lg:grid-cols-2">
        <div className="space-y-4">
          <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
            <div className="flex items-center gap-2">
              <Compass className="h-4 w-4 text-[#86198F]" />
              <h3 className="font-display text-base font-extrabold text-[#171717] dark:text-white">
                Recommended Courses to Close Skill Gaps
              </h3>
            </div>
            {(data.recommendedCourses || []).length === 0 ? (
              <p className="mt-3 text-xs text-[#555555]">Explore the Course Catalog to enroll in domain courses.</p>
            ) : (
              <div className="mt-3 space-y-2.5">
                {data.recommendedCourses.map((c) => (
                  <div key={c.courseId} className="flex items-center justify-between gap-3 rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3 dark:border-slate-800 dark:bg-slate-800/40">
                    <div>
                      <p className="text-xs font-extrabold text-[#171717] dark:text-white">{c.title}</p>
                      <p className="text-[11px] text-[#555555]">
                        {c.categoryName} · {c.level || 'Intermediate'} · Targets: {(c.matchedSkills || []).join(', ')}
                      </p>
                    </div>
                    <Link
                      to={c.route}
                      className="inline-flex shrink-0 items-center gap-1 rounded-lg bg-[#86198F] px-3 py-1.5 text-[11px] font-bold text-white hover:bg-[#701478]"
                    >
                      Open <ArrowRight className="h-3 w-3" />
                    </Link>
                  </div>
                ))}
              </div>
            )}
          </div>

          <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
            <div className="flex items-center gap-2">
              <Sparkles className="h-4 w-4 text-[#FF6B00]" />
              <h3 className="font-display text-base font-extrabold text-[#171717] dark:text-white">
                Recommended Portfolio Projects
              </h3>
            </div>
            {(data.recommendedChallenges || []).length === 0 ? (
              <p className="mt-3 text-xs text-[#555555]">Check Challenge Arena for hands-on portfolio projects.</p>
            ) : (
              <div className="mt-3 space-y-2">
                {data.recommendedChallenges.map((ch) => (
                  <div key={ch.id} className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3 text-xs dark:border-slate-800 dark:bg-slate-800/40">
                    <p className="font-extrabold text-[#171717] dark:text-white">{ch.title}</p>
                    <p className="mt-0.5 text-[11px] text-[#555555]">{ch.category} · Skills: {(ch.skillTags || []).join(', ')}</p>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>

        {/* Interview Preparation Roadmap */}
        <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <div className="flex items-center gap-2">
            <CheckCircle2 className="h-4 w-4 text-emerald-600" />
            <h3 className="font-display text-base font-extrabold text-[#171717] dark:text-white">
              Personalized Interview Preparation Roadmap
            </h3>
          </div>
          <div className="mt-4 space-y-3">
            {(data.interviewRoadmap || []).map((step, i) => (
              <div key={i} className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3.5 dark:border-slate-800 dark:bg-slate-800/50">
                <div className="flex items-center justify-between">
                  <span className="text-[10px] font-extrabold uppercase tracking-wider text-[#86198F]">{step.phase}</span>
                  <span className="rounded-full bg-white px-2 py-0.5 text-[10px] font-extrabold text-[#FF6B00] dark:bg-slate-900">
                    {step.priority}
                  </span>
                </div>
                <p className="mt-1 text-xs font-extrabold text-[#171717] dark:text-white">{step.topic}</p>
                <p className="mt-1 text-[11px] text-[#555555] dark:text-slate-300">{step.recommendedPractice}</p>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
