import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  PlayCircle,
  Clock,
  Award,
  CheckCircle2,
  Eye,
  Download,
  Search,
  RefreshCw,
  BookOpen,
  User,
  Calendar,
  Hourglass,
  FileCheck2,
} from 'lucide-react';
import PageHeader from '@/components/layout/PageHeader';
import { assessmentPlatformService } from '@/services/assessmentPlatformService';
import { useToast } from '@/hooks/useToast';

export default function StudentAssessmentsPage() {
  const navigate = useNavigate();
  const { showToast } = useToast();

  const [quizzes, setQuizzes] = useState([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [filter, setFilter] = useState('all'); // 'all' | 'todo' | 'pending' | 'published'

  const loadQuizzes = useCallback(async () => {
    setLoading(true);
    try {
      const data = await assessmentPlatformService.studentListAssignedQuizzes();
      setQuizzes(data || []);
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to load assigned quizzes', 'error');
    } finally {
      setLoading(false);
    }
  }, [showToast]);

  useEffect(() => {
    loadQuizzes();
  }, [loadQuizzes]);

  const filtered = useMemo(() => {
    return quizzes.filter((q) => {
      const qStr = `${q.title || ''} ${q.courseName || ''} ${q.teacherName || ''}`.toLowerCase();
      if (search.trim() && !qStr.includes(search.trim().toLowerCase())) return false;
      if (filter === 'todo') return !q.latestAttemptId || q.activeAttemptId;
      if (filter === 'pending') return q.attemptsUsed > 0 && !q.resultPublished;
      if (filter === 'published') return Boolean(q.resultPublished);
      return true;
    });
  }, [quizzes, search, filter]);

  const stats = useMemo(() => {
    const total = quizzes.length;
    const completed = quizzes.filter((q) => q.attemptsUsed > 0).length;
    const passed = quizzes.filter((q) => q.resultPublished && q.passed).length;
    const pendingResults = quizzes.filter((q) => q.attemptsUsed > 0 && !q.resultPublished).length;
    return { total, completed, passed, pendingResults };
  }, [quizzes]);

  return (
    <div className="space-y-6">
      <PageHeader
        title="My Assigned Quizzes & Assessments"
        description="Complete timed assessments, track evaluation progress, inspect published results, and earn verified certificates."
        action={
          <div className="flex items-center gap-2.5">
            <button
              type="button"
              onClick={() => navigate('/student/certificates')}
              className="inline-flex items-center gap-1.5 rounded-xl border border-[#86198F]/30 bg-[#86198F]/10 px-4 py-2.5 text-xs font-bold text-[#86198F] hover:bg-[#86198F]/15"
            >
              <Award className="h-4 w-4" /> My Certificates
            </button>
            <button
              type="button"
              onClick={loadQuizzes}
              className="inline-flex items-center gap-1.5 rounded-xl border border-[#E5E7EB] bg-white px-3.5 py-2.5 text-xs font-bold text-[#171717]"
            >
              <RefreshCw className="h-3.5 w-3.5" /> Refresh
            </button>
          </div>
        }
      />

      {/* Summary KPIs */}
      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        {[
          { label: 'Assigned Quizzes', value: stats.total, icon: FileCheck2, color: '#86198F', bg: 'rgba(134, 25, 143, 0.10)' },
          { label: 'Submitted Attempts', value: stats.completed, icon: CheckCircle2, color: '#01AC9F', bg: 'rgba(1, 172, 159, 0.10)' },
          { label: 'Pending Results', value: stats.pendingResults, icon: Hourglass, color: '#F59E0B', bg: 'rgba(245, 158, 11, 0.12)' },
          { label: 'Passed Assessments', value: stats.passed, icon: Award, color: '#FF6B00', bg: 'rgba(255, 107, 0, 0.10)' },
        ].map((s) => {
          const Icon = s.icon;
          return (
            <div key={s.label} className="rounded-2xl border border-[#E5E7EB] bg-white p-4 shadow-xs">
              <div className="flex h-9 w-9 items-center justify-center rounded-xl" style={{ backgroundColor: s.bg, color: s.color }}>
                <Icon className="h-4 w-4" />
              </div>
              <p className="mt-3 text-2xl font-extrabold text-[#171717]">{s.value}</p>
              <p className="text-xs font-semibold text-[#555555]">{s.label}</p>
            </div>
          );
        })}
      </div>

      {/* Filters */}
      <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[#E5E7EB] bg-white p-4 shadow-xs">
        <div className="flex flex-wrap gap-2">
          {[
            { id: 'all', label: 'All Assigned' },
            { id: 'todo', label: 'Ready to Start' },
            { id: 'pending', label: 'Under Evaluation' },
            { id: 'published', label: 'Published Results' },
          ].map((t) => (
            <button
              key={t.id}
              type="button"
              onClick={() => setFilter(t.id)}
              className={`rounded-xl px-3.5 py-2 text-xs font-bold transition-all ${
                filter === t.id ? 'bg-[#86198F] text-white' : 'bg-[#F8F9FC] text-[#555555] hover:text-[#171717]'
              }`}
            >
              {t.label}
            </button>
          ))}
        </div>

        <div className="relative w-full sm:w-72">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#555555]" />
          <input
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search quiz, course, or teacher..."
            className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] py-2 pl-9 pr-3 text-xs outline-none focus:border-[#86198F] focus:bg-white"
          />
        </div>
      </div>

      {/* Assigned Quizzes Grid */}
      {loading ? (
        <div className="py-14 text-center text-sm text-[#555555]">Loading your assigned quizzes...</div>
      ) : filtered.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-[#E5E7EB] bg-white p-12 text-center">
          <p className="text-sm font-semibold text-[#555555]">No assigned quizzes match this view yet.</p>
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-5 md:grid-cols-2 xl:grid-cols-3">
          {filtered.map((q) => {
            const canStart = q.attemptsRemaining > 0 && q.quizStatus !== 'CLOSED' && q.quizStatus !== 'SCHEDULED';
            const statusText = q.resultPublished
              ? q.passed
                ? 'PASSED'
                : 'FAILED'
              : q.activeAttemptId
                ? 'IN PROGRESS'
                : q.attemptsUsed > 0
                  ? 'PENDING RESULT'
                  : q.quizStatus;

            const badgeCls = q.resultPublished
              ? q.passed
                ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
                : 'bg-red-50 text-red-700 border-red-200'
              : q.activeAttemptId
                ? 'bg-amber-50 text-amber-700 border-amber-200'
                : q.attemptsUsed > 0
                  ? 'bg-blue-50 text-blue-700 border-blue-200'
                  : 'bg-[#86198F]/10 text-[#86198F] border-[#86198F]/20';

            return (
              <div key={q.quizId} className="flex flex-col justify-between rounded-2xl border border-[#E5E7EB] bg-white p-6 shadow-card transition-all hover:border-[#86198F]/35">
                <div className="space-y-3.5">
                  <div className="flex items-start justify-between gap-2">
                    <span className={`rounded-lg border px-2.5 py-0.5 text-[11px] font-bold ${badgeCls}`}>
                      {statusText}
                    </span>
                    {q.resultPublished && (
                      <span className="text-sm font-extrabold text-[#86198F]">
                        {q.latestPercentage}%
                      </span>
                    )}
                  </div>

                  <div>
                    <h3 className="text-base font-extrabold text-[#171717]">{q.title}</h3>
                    <p className="mt-1 flex items-center gap-1.5 text-xs text-[#555555]">
                      <BookOpen className="h-3.5 w-3.5 text-[#86198F]" /> {q.courseName || 'General Course'}
                    </p>
                    <p className="mt-0.5 flex items-center gap-1.5 text-xs text-[#555555]">
                      <User className="h-3.5 w-3.5 text-[#FF6B00]" /> {q.teacherName}
                    </p>
                  </div>

                  <div className="grid grid-cols-2 gap-2 rounded-xl bg-[#F8F9FC] p-3 text-xs text-[#555555]">
                    <span>Total Marks: <strong className="text-[#171717]">{q.totalMarks}</strong></span>
                    <span>Passing: <strong className="text-[#171717]">{q.passingMarks}</strong></span>
                    <span className="flex items-center gap-1"><Clock className="h-3 w-3" /> {q.durationMinutes} min</span>
                    <span>Attempts Left: <strong className="text-[#86198F]">{q.attemptsRemaining}</strong></span>
                  </div>

                  {q.dueDate && (
                    <p className="flex items-center gap-1.5 text-xs font-medium text-[#555555]">
                      <Calendar className="h-3.5 w-3.5" /> Due: {new Date(q.dueDate).toLocaleString()}
                    </p>
                  )}
                </div>

                <div className="mt-5 flex flex-wrap gap-2 border-t border-[#E5E7EB] pt-4">
                  {(q.activeAttemptId || (canStart && (!q.resultPublished || !q.passed))) && (
                    <button
                      type="button"
                      onClick={() => navigate(`/student/quiz/${q.quizId}`)}
                      className="flex flex-1 items-center justify-center gap-1.5 rounded-xl bg-[#FF6B00] px-4 py-2.5 text-xs font-bold text-white shadow-xs hover:bg-[#E65D00]"
                    >
                      <PlayCircle className="h-4 w-4" />
                      <span>{q.activeAttemptId ? 'Resume Quiz' : q.attemptsUsed > 0 ? 'Retake Quiz' : 'Start Quiz'}</span>
                    </button>
                  )}

                  {q.latestAttemptId && !q.activeAttemptId && (
                    <button
                      type="button"
                      onClick={() => navigate(`/student/quiz/${q.quizId}?attemptId=${q.latestAttemptId}`)}
                      className="flex flex-1 items-center justify-center gap-1.5 rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-4 py-2.5 text-xs font-bold text-[#171717] hover:border-[#86198F] hover:text-[#86198F]"
                    >
                      <Eye className="h-4 w-4" />
                      <span>{q.resultPublished ? 'View Result' : 'Submission Status'}</span>
                    </button>
                  )}

                  {q.certificateId && (
                    <button
                      type="button"
                      onClick={() => assessmentPlatformService.studentDownloadCertificatePdf(q.certificateId)}
                      className="inline-flex items-center justify-center gap-1.5 rounded-xl bg-[#86198F] px-3.5 py-2.5 text-xs font-bold text-white hover:bg-[#701a75]"
                    >
                      <Download className="h-3.5 w-3.5" /> PDF
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
