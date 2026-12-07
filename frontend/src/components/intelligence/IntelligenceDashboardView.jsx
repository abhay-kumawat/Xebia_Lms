import React, { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  BrainCircuit, Users, ShieldAlert, TrendingUp, Award, Download, Eye,
  Search, X, ArrowRight, Sparkles, Info, AlertTriangle
} from 'lucide-react';
import { intelligenceService } from '@/services/intelligenceService';
import { useToast } from '@/hooks/useToast';
import Button from '@/components/ui/Button';
import {
  ReadinessGaugeRing,
  TopicMasteryBarChart,
  ProgressTrendChart,
} from '@/components/intelligence/IntelligenceCharts';

const SUPPORT_BADGE = {
  HIGH: 'bg-red-100 text-red-700 border-red-200',
  MEDIUM: 'bg-amber-100 text-amber-700 border-amber-200',
  LOW: 'bg-emerald-100 text-emerald-700 border-emerald-200',
};

export default function IntelligenceDashboardView({ mode = 'teacher' }) {
  const isAdmin = mode === 'admin';
  const [dashboard, setDashboard] = useState(null);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [supportFilter, setSupportFilter] = useState('ALL');
  const [reportModalData, setReportModalData] = useState(null);
  const [reportLoading, setReportLoading] = useState(false);
  const { showToast } = useToast();

  useEffect(() => {
    const req = isAdmin ? intelligenceService.getAdminOverview() : intelligenceService.getTeacherDashboard();
    req
      .then((res) => setDashboard(res))
      .catch((err) => showToast(err?.response?.data?.message || 'Failed to load Learning Intelligence', 'error'))
      .finally(() => setLoading(false));
  }, [isAdmin]);

  const filteredStudents = useMemo(() => {
    const q = search.trim().toLowerCase();
    return (dashboard?.students || []).filter((s) => {
      const matchSearch =
        !q || s.studentName?.toLowerCase().includes(q) || s.studentEmail?.toLowerCase().includes(q);
      const matchSupport = supportFilter === 'ALL' || s.supportLevel === supportFilter;
      return matchSearch && matchSupport;
    });
  }, [dashboard, search, supportFilter]);

  const openStudentReport = async (studentId) => {
    setReportLoading(true);
    setReportModalData({ loading: true });
    try {
      const data = isAdmin
        ? await intelligenceService.getAdminStudentReport(studentId)
        : await intelligenceService.getTeacherStudentReport(studentId);
      setReportModalData(data);
    } catch (err) {
      setReportModalData(null);
      showToast(err?.response?.data?.message || 'Unable to load student report', 'error');
    } finally {
      setReportLoading(false);
    }
  };

  const downloadStudentPassport = async (studentId, studentName) => {
    try {
      const blob = isAdmin
        ? await intelligenceService.downloadAdminStudentPassportPdf(studentId)
        : await intelligenceService.downloadTeacherStudentPassportPdf(studentId);
      const url = window.URL.createObjectURL(new Blob([blob], { type: 'application/pdf' }));
      const a = document.createElement('a');
      a.href = url;
      a.download = `Skill-Passport-${(studentName || 'student').replace(/\s+/g, '-')}.pdf`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      window.URL.revokeObjectURL(url);
      showToast('Student Skill Passport PDF downloaded', 'success');
    } catch {
      showToast('Failed to download Skill Passport PDF', 'error');
    }
  };

  if (loading) {
    return (
      <div className="min-h-screen bg-[#F8F9FC] p-8 text-center text-sm font-bold text-[#86198F] dark:bg-slate-950">
        Loading {isAdmin ? 'Platform' : 'Class'} Learning Intelligence...
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-[#F8F9FC] p-6 lg:p-8 text-[#171717] dark:bg-slate-950 dark:text-slate-100">
      <div>
        <span className="inline-flex items-center gap-1.5 rounded-full bg-[#86198F]/10 px-3 py-1 text-[11px] font-bold uppercase tracking-wider text-[#86198F] dark:bg-purple-900/40 dark:text-purple-300">
          <Sparkles className="h-3.5 w-3.5 text-[#FF6B00]" />
          {isAdmin ? 'Admin Platform Intelligence' : 'Teacher Intelligence Dashboard'}
        </span>
        <h1 className="mt-2 font-display text-2xl font-extrabold text-[#171717] dark:text-white">
          {isAdmin ? 'Organization Learning Intelligence' : 'Cohort & Student Learning Intelligence'}
        </h1>
        <p className="mt-1 text-sm text-[#555555] dark:text-slate-400">
          Explainable learner performance insights, academic support flags, difficult topics, and targeted activity recommendations.
        </p>
      </div>

      {/* KPI Strip */}
      <div className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
        {[
          { label: 'Students Analyzed', value: dashboard?.totalStudentsAnalyzed ?? 0, icon: Users },
          { label: 'Need Support', value: dashboard?.studentsNeedingSupportCount ?? 0, icon: ShieldAlert },
          { label: 'Class Quiz Avg', value: `${dashboard?.classAverageQuizScorePercent ?? 0}%`, icon: Award },
          { label: 'Class Progress Avg', value: `${dashboard?.classAverageCourseProgressPercent ?? 0}%`, icon: TrendingUp },
          { label: 'Difficult Topics', value: dashboard?.difficultTopicsCount ?? 0, icon: AlertTriangle },
        ].map((k) => {
          const Icon = k.icon;
          return (
            <div key={k.label} className="rounded-2xl border border-[#E5E7EB] bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900">
              <div className="flex items-center justify-between">
                <span className="text-[11px] font-bold uppercase text-[#555555] dark:text-slate-400">{k.label}</span>
                <Icon className="h-4 w-4 text-[#86198F]" />
              </div>
              <p className="mt-2 font-display text-2xl font-extrabold text-[#171717] dark:text-white">{k.value}</p>
            </div>
          );
        })}
      </div>

      {/* Targeted Recommendations + Category Mastery Chart */}
      <div className="mt-6 grid gap-6 xl:grid-cols-2">
        <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <h2 className="font-display text-base font-extrabold">Targeted Learning Activity Recommendations</h2>
          <p className="text-xs text-[#555555] dark:text-slate-400">Generated directly from real assessment failures and learner progress</p>
          <div className="mt-4 space-y-3">
            {(dashboard?.targetedRecommendations || []).length === 0 ? (
              <p className="text-xs text-[#555555]">No targeted interventions needed yet.</p>
            ) : (
              dashboard.targetedRecommendations.map((rec, idx) => (
                <div key={idx} className="flex flex-col gap-2 rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3.5 sm:flex-row sm:items-center sm:justify-between dark:border-slate-700 dark:bg-slate-800/60">
                  <div>
                    <span className={`inline-block rounded-full px-2 py-0.5 text-[10px] font-extrabold uppercase ${
                      rec.priority === 'HIGH' ? 'bg-red-100 text-red-700' : 'bg-[#86198F]/10 text-[#86198F]'
                    }`}>
                      {rec.priority} · {rec.targetGroup}
                    </span>
                    <p className="mt-1 text-xs font-extrabold">{rec.title}</p>
                    <p className="text-[11px] text-[#555555] dark:text-slate-400">{rec.rationale}</p>
                  </div>
                  <Link
                    to={rec.suggestedRoute}
                    className="inline-flex shrink-0 items-center gap-1 rounded-xl bg-[#86198F] px-3 py-1.5 text-xs font-bold text-white hover:bg-[#701478]"
                  >
                    {rec.suggestedActionLabel} <ArrowRight className="h-3.5 w-3.5" />
                  </Link>
                </div>
              ))
            )}
          </div>
        </div>

        <TopicMasteryBarChart
          topics={dashboard?.categoryMasteryDistribution || []}
          title="Cohort Mastery Across Topics"
        />
      </div>

      {/* Difficult Topics Table */}
      <div className="mt-6 overflow-hidden rounded-2xl border border-[#E5E7EB] bg-white shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <div className="border-b border-[#E5E7EB] px-6 py-4 dark:border-slate-800">
          <h2 className="font-display text-base font-extrabold">Difficult Topics Based on Assessment Performance</h2>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-[#F8F9FC] text-[11px] font-extrabold uppercase text-[#555555] dark:bg-slate-800 dark:text-slate-300">
              <tr>
                <th className="px-6 py-3.5">Topic / Assessment</th>
                <th className="px-4 py-3.5">Course</th>
                <th className="px-4 py-3.5">Attempts (Failed)</th>
                <th className="px-4 py-3.5">Avg Score</th>
                <th className="px-4 py-3.5">Pass Rate</th>
                <th className="px-4 py-3.5">Difficulty</th>
                <th className="px-4 py-3.5">Recommended Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E5E7EB] dark:divide-slate-800">
              {(dashboard?.difficultTopics || []).length === 0 ? (
                <tr><td colSpan={7} className="px-6 py-8 text-center text-[#555555]">No published quiz attempts recorded yet.</td></tr>
              ) : (
                dashboard.difficultTopics.map((d) => (
                  <tr key={d.quizId} className="hover:bg-[#F8F9FC]/60 dark:hover:bg-slate-800/40">
                    <td className="px-6 py-4 font-extrabold">{d.topicTitle}</td>
                    <td className="px-4 py-4">{d.courseTitle}</td>
                    <td className="px-4 py-4 font-bold">{d.totalAttempts} ({d.failedAttempts} failed)</td>
                    <td className="px-4 py-4 font-bold">{d.averageScorePercent}%</td>
                    <td className="px-4 py-4 font-bold">{d.passRatePercent}%</td>
                    <td className="px-4 py-4">
                      <span className={`rounded-full px-2.5 py-0.5 text-[10px] font-extrabold uppercase ${
                        d.difficultyRating === 'CRITICAL' ? 'bg-red-100 text-red-700' :
                        d.difficultyRating === 'MODERATE' ? 'bg-amber-100 text-amber-700' : 'bg-emerald-100 text-emerald-700'
                      }`}>
                        {d.difficultyRating}
                      </span>
                    </td>
                    <td className="px-4 py-4 text-[11px] text-[#555555] dark:text-slate-300">{d.recommendedAction}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Individual Students & Support Indicators */}
      <div className="mt-6 overflow-hidden rounded-2xl border border-[#E5E7EB] bg-white shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#E5E7EB] px-6 py-4 dark:border-slate-800">
          <h2 className="font-display text-base font-extrabold">
            Student Progress &amp; Academic Support Indicators ({filteredStudents.length})
          </h2>
          <div className="flex flex-wrap items-center gap-2.5">
            <div className="relative">
              <Search className="pointer-events-none absolute left-3 top-1/2 h-3.5 w-3.5 -translate-y-1/2 text-[#555555]" />
              <input
                type="text"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Search student..."
                className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] py-1.5 pl-8 pr-3 text-xs font-semibold outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
              />
            </div>
            <select
              value={supportFilter}
              onChange={(e) => setSupportFilter(e.target.value)}
              className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-1.5 text-xs font-bold dark:border-slate-700 dark:bg-slate-800 dark:text-white"
            >
              <option value="ALL">All Support Levels</option>
              <option value="HIGH">HIGH Support Needed</option>
              <option value="MEDIUM">MEDIUM Support Watch</option>
              <option value="LOW">LOW (On Track)</option>
            </select>
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-[#F8F9FC] text-[11px] font-extrabold uppercase text-[#555555] dark:bg-slate-800 dark:text-slate-300">
              <tr>
                <th className="px-6 py-3.5">Student</th>
                <th className="px-4 py-3.5">Courses</th>
                <th className="px-4 py-3.5">Avg Progress</th>
                <th className="px-4 py-3.5">Quiz Avg</th>
                <th className="px-4 py-3.5">Support Level</th>
                <th className="px-4 py-3.5">Explainable Reason</th>
                <th className="px-4 py-3.5 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E5E7EB] dark:divide-slate-800">
              {filteredStudents.length === 0 ? (
                <tr><td colSpan={7} className="px-6 py-8 text-center text-[#555555]">No student activity records yet.</td></tr>
              ) : (
                filteredStudents.map((s) => (
                  <tr key={s.studentId} className="hover:bg-[#F8F9FC]/60 dark:hover:bg-slate-800/40">
                    <td className="px-6 py-4">
                      <p className="font-extrabold">{s.studentName}</p>
                      <p className="text-[11px] text-[#555555] dark:text-slate-400">{s.studentEmail}</p>
                    </td>
                    <td className="px-4 py-4 font-bold">{s.enrolledCoursesCount}</td>
                    <td className="px-4 py-4 font-bold">{s.averageProgressPercent}%</td>
                    <td className="px-4 py-4 font-bold text-[#86198F]">{s.averageQuizScorePercent}%</td>
                    <td className="px-4 py-4">
                      <span className={`rounded-full border px-2.5 py-0.5 text-[10px] font-extrabold uppercase ${SUPPORT_BADGE[s.supportLevel] || SUPPORT_BADGE.LOW}`}>
                        {s.supportLevel}
                      </span>
                    </td>
                    <td className="px-4 py-4 max-w-xs text-[11px] text-[#555555] dark:text-slate-300">
                      {(s.supportReasons || [])[0] || 'On track'}
                    </td>
                    <td className="px-4 py-4 text-right">
                      <div className="inline-flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() => openStudentReport(s.studentId)}
                          className="inline-flex items-center gap-1 rounded-lg bg-[#86198F] px-2.5 py-1.5 text-[11px] font-bold text-white hover:bg-[#701478]"
                        >
                          <Eye className="h-3.5 w-3.5" /> Report
                        </button>
                        <button
                          type="button"
                          onClick={() => downloadStudentPassport(s.studentId, s.studentName)}
                          className="inline-flex items-center gap-1 rounded-lg border border-[#E5E7EB] px-2.5 py-1.5 text-[11px] font-bold hover:bg-slate-100 dark:border-slate-700"
                          title="Download Skill Passport PDF"
                        >
                          <Download className="h-3.5 w-3.5 text-[#FF6B00]" /> PDF
                        </button>
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Explainable Rules Transparency */}
      <div className="mt-6 rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <h3 className="flex items-center gap-2 text-xs font-extrabold uppercase tracking-wider text-[#86198F]">
          <Info className="h-4 w-4" /> Explainable Intelligence Rules
        </h3>
        <div className="mt-3 grid gap-3 md:grid-cols-2">
          {(dashboard?.explainableRules || []).map((r) => (
            <div key={r.metricName} className="rounded-xl bg-[#F8F9FC] p-3 text-xs dark:bg-slate-800">
              <p className="font-extrabold">{r.metricName}</p>
              <p className="mt-0.5 text-[11px] text-[#555555] dark:text-slate-400">{r.formulaDescription}</p>
            </div>
          ))}
        </div>
      </div>

      {/* Individual Student Progress Report Modal */}
      {reportModalData && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4 backdrop-blur-sm">
          <div className="max-h-[90vh] w-full max-w-4xl overflow-y-auto rounded-3xl bg-white p-6 text-[#171717] shadow-2xl dark:bg-slate-900 dark:text-slate-100">
            <div className="flex items-center justify-between border-b border-[#E5E7EB] pb-4 dark:border-slate-800">
              <div>
                <span className="text-[10px] font-extrabold uppercase text-[#FF6B00]">Individual Progress Report</span>
                <h3 className="font-display text-xl font-extrabold">
                  {reportModalData.loading ? 'Loading Report...' : `${reportModalData.studentName} (${reportModalData.studentEmail})`}
                </h3>
              </div>
              <button
                type="button"
                onClick={() => setReportModalData(null)}
                className="rounded-xl p-2 hover:bg-slate-100 dark:hover:bg-slate-800"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            {reportLoading || reportModalData.loading ? (
              <div className="p-10 text-center text-sm font-bold text-[#86198F]">Loading student analytics...</div>
            ) : (
              <div className="mt-5 space-y-5">
                <div className="grid gap-5 md:grid-cols-[200px_1fr]">
                  <div className="flex items-center justify-center rounded-2xl bg-[#F8F9FC] p-4 dark:bg-slate-800">
                    <ReadinessGaugeRing score={reportModalData.overallReadinessScore} label="Readiness" size={116} />
                  </div>
                  <div className="grid gap-3 sm:grid-cols-3">
                    <div className="rounded-xl bg-[#F8F9FC] p-3.5 dark:bg-slate-800">
                      <p className="text-[10px] font-bold uppercase text-[#555555]">Quiz Avg</p>
                      <p className="mt-1 text-xl font-extrabold text-[#86198F]">{reportModalData.averageQuizScorePercent}%</p>
                    </div>
                    <div className="rounded-xl bg-[#F8F9FC] p-3.5 dark:bg-slate-800">
                      <p className="text-[10px] font-bold uppercase text-[#555555]">Course Progress</p>
                      <p className="mt-1 text-xl font-extrabold">{reportModalData.averageCourseProgressPercent}%</p>
                    </div>
                    <div className="rounded-xl bg-[#F8F9FC] p-3.5 dark:bg-slate-800">
                      <p className="text-[10px] font-bold uppercase text-[#555555]">Support Level</p>
                      <p className="mt-1 text-xl font-extrabold text-[#FF6B00]">{reportModalData.supportIndicator?.supportLevel}</p>
                    </div>
                    <div className="sm:col-span-3 rounded-xl border border-[#E5E7EB] p-3 text-xs dark:border-slate-700">
                      <p className="font-bold">Support Assessment Reasons:</p>
                      <ul className="mt-1 space-y-0.5 text-[#555555] dark:text-slate-300">
                        {(reportModalData.supportIndicator?.reasons || []).map((r, i) => <li key={i}>• {r}</li>)}
                      </ul>
                    </div>
                  </div>
                </div>

                <div className="grid gap-5 md:grid-cols-2">
                  <TopicMasteryBarChart topics={reportModalData.allTopics || []} title="Student Topic Performance" />
                  <ProgressTrendChart points={reportModalData.progressTimeline || []} title="Student Progress Timeline" />
                </div>

                <div className="flex justify-end gap-3 border-t border-[#E5E7EB] pt-4 dark:border-slate-800">
                  <Button
                    onClick={() => downloadStudentPassport(reportModalData.studentId, reportModalData.studentName)}
                    className="gap-2 bg-[#86198F] text-white"
                  >
                    <Download className="h-4 w-4" />
                    Download Student Skill Passport PDF
                  </Button>
                </div>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
