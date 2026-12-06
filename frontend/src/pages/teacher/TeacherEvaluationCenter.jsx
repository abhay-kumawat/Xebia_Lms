import React, { useCallback, useEffect, useState } from 'react';
import {
  Users,
  ClipboardCheck,
  Clock,
  CheckCircle2,
  Award,
  XCircle,
  Eye,
  Save,
  Send,
  RefreshCw,
  FileText,
  X,
} from 'lucide-react';
import PageHeader from '@/components/layout/PageHeader';
import { assessmentPlatformService } from '@/services/assessmentPlatformService';
import { useToast } from '@/hooks/useToast';

const STATUS_BADGES = {
  PENDING_TEACHER_EVALUATION: 'bg-amber-50 text-amber-700 border-amber-200',
  UNDER_EVALUATION: 'bg-blue-50 text-blue-700 border-blue-200',
  AUTO_GRADED: 'bg-indigo-50 text-indigo-700 border-indigo-200',
  EVALUATION_COMPLETED: 'bg-purple-50 text-[#86198F] border-[#86198F]/20',
  PUBLISHED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
};

export default function TeacherEvaluationCenter() {
  const { showToast } = useToast();

  const [stats, setStats] = useState(null);
  const [submissions, setSubmissions] = useState([]);
  const [quizzes, setQuizzes] = useState([]);
  const [quizFilter, setQuizFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [loading, setLoading] = useState(true);

  const [activeDetail, setActiveDetail] = useState(null);
  const [gradeMap, setGradeMap] = useState({});
  const [overallFeedback, setOverallFeedback] = useState('');
  const [savingEval, setSavingEval] = useState(false);

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const [statsRes, subsRes, quizRes] = await Promise.all([
        assessmentPlatformService.teacherGetEvaluationStats(),
        assessmentPlatformService.teacherListSubmissions(quizFilter, statusFilter),
        assessmentPlatformService.teacherListQuizzes(),
      ]);
      setStats(statsRes);
      setSubmissions(subsRes || []);
      setQuizzes(quizRes || []);
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to load evaluation dashboard', 'error');
    } finally {
      setLoading(false);
    }
  }, [quizFilter, statusFilter, showToast]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const openEvaluationModal = async (attemptId) => {
    try {
      const detail = await assessmentPlatformService.teacherGetSubmissionDetail(attemptId);
      setActiveDetail(detail);
      setOverallFeedback(detail.overallFeedback || '');
      const initialGrades = {};
      (detail.answers || []).forEach((ans) => {
        const defaultMark =
          ans.manualMarksAwarded !== null && ans.manualMarksAwarded !== undefined
            ? ans.manualMarksAwarded
            : ans.autoMarksAwarded !== null && ans.autoMarksAwarded !== undefined
              ? ans.autoMarksAwarded
              : 0;
        initialGrades[ans.questionId] = {
          marksAwarded: defaultMark,
          comment: ans.teacherComment || '',
        };
      });
      setGradeMap(initialGrades);
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to load submission', 'error');
    }
  };

  const handleSaveEvaluation = async ({ saveAsDraft, publishImmediately }) => {
    if (!activeDetail) return;
    setSavingEval(true);
    try {
      const questionGrades = Object.entries(gradeMap).map(([qId, val]) => ({
        questionId: Number(qId),
        marksAwarded: Number(val.marksAwarded) || 0,
        comment: val.comment || '',
      }));

      const updated = await assessmentPlatformService.teacherEvaluateSubmission(activeDetail.attemptId, {
        questionGrades,
        overallFeedback,
        saveAsDraft,
        publishImmediately,
      });

      setActiveDetail(updated);
      showToast(
        publishImmediately
          ? updated.certificateId
            ? `Results published & Certificate ${updated.certificateId} issued!`
            : 'Results published to student!'
          : saveAsDraft
            ? 'Evaluation saved as draft'
            : 'Evaluation finalized (ready to publish)',
        'success'
      );
      if (publishImmediately) setActiveDetail(null);
      await loadData();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Evaluation save failed', 'error');
    } finally {
      setSavingEval(false);
    }
  };

  const statCards = [
    { label: 'Total Assigned', value: stats?.totalAssignedStudents ?? 0, icon: Users, color: '#86198F', bg: 'rgba(134, 25, 143, 0.10)' },
    { label: 'Total Submissions', value: stats?.totalSubmissions ?? 0, icon: ClipboardCheck, color: '#FF6B00', bg: 'rgba(255, 107, 0, 0.10)' },
    { label: 'Pending Evaluation', value: stats?.pendingEvaluation ?? 0, icon: Clock, color: '#F59E0B', bg: 'rgba(245, 158, 11, 0.12)' },
    { label: 'Evaluated', value: stats?.evaluatedSubmissions ?? 0, icon: CheckCircle2, color: '#01AC9F', bg: 'rgba(1, 172, 159, 0.10)' },
    { label: 'Passed Students', value: stats?.passedStudents ?? 0, icon: Award, color: '#10B981', bg: 'rgba(16, 185, 129, 0.10)' },
    { label: 'Failed Students', value: stats?.failedStudents ?? 0, icon: XCircle, color: '#EF4444', bg: 'rgba(239, 68, 68, 0.10)' },
  ];

  return (
    <div className="space-y-6">
      <PageHeader
        title="Teacher Evaluation Center"
        description="Review auto-graded objective scores, grade subjective & file answers, provide feedback, and publish official results."
        action={
          <button
            type="button"
            onClick={loadData}
            className="inline-flex items-center gap-2 rounded-xl border border-[#E5E7EB] bg-white px-4 py-2.5 text-xs font-bold text-[#171717] hover:border-[#86198F]"
          >
            <RefreshCw className="h-3.5 w-3.5" /> Refresh
          </button>
        }
      />

      {/* 6 KPI Stat Cards */}
      <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 xl:grid-cols-6">
        {statCards.map((c) => {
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

      {/* Filters & Submissions Table */}
      <div className="rounded-2xl border border-[#E5E7EB] bg-white p-6 shadow-card space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="text-base font-extrabold text-[#171717]">Student Submissions</h2>
          <div className="flex flex-wrap gap-2.5">
            <select
              value={quizFilter}
              onChange={(e) => setQuizFilter(e.target.value)}
              className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 text-xs font-semibold"
            >
              <option value="">All Quizzes</option>
              {quizzes.map((q) => (
                <option key={q.id} value={q.id}>{q.title}</option>
              ))}
            </select>

            <select
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 text-xs font-semibold"
            >
              <option value="">All Statuses</option>
              <option value="PENDING_TEACHER_EVALUATION">Pending Evaluation</option>
              <option value="UNDER_EVALUATION">Under Evaluation (Draft)</option>
              <option value="AUTO_GRADED">Auto-Graded</option>
              <option value="EVALUATION_COMPLETED">Evaluation Completed</option>
              <option value="PUBLISHED">Published</option>
            </select>
          </div>
        </div>

        <div className="overflow-x-auto rounded-xl border border-[#E5E7EB]">
          <table className="w-full min-w-[940px] border-collapse text-left text-sm">
            <thead className="bg-[#F8F9FC] text-xs font-bold uppercase tracking-wider text-[#555555]">
              <tr>
                <th className="px-4 py-3.5">Student</th>
                <th className="px-4 py-3.5">Quiz</th>
                <th className="px-4 py-3.5">Submitted</th>
                <th className="px-4 py-3.5">Auto Marks</th>
                <th className="px-4 py-3.5">Final Score</th>
                <th className="px-4 py-3.5">Evaluation Status</th>
                <th className="px-4 py-3.5">Result</th>
                <th className="px-4 py-3.5 text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E5E7EB]">
              {loading ? (
                <tr><td colSpan={8} className="px-4 py-10 text-center text-sm text-[#555555]">Loading submissions...</td></tr>
              ) : submissions.length === 0 ? (
                <tr><td colSpan={8} className="px-4 py-10 text-center text-sm text-[#555555]">No submissions found yet.</td></tr>
              ) : (
                submissions.map((s) => (
                  <tr key={s.attemptId} className="hover:bg-[#F8F9FC]/60">
                    <td className="px-4 py-3.5">
                      <p className="font-bold text-[#171717]">{s.studentName}</p>
                      <p className="text-xs text-[#555555]">{s.studentEmail}</p>
                    </td>
                    <td className="px-4 py-3.5">
                      <p className="font-semibold text-[#171717]">{s.quizName}</p>
                      <p className="text-xs text-[#555555]">{s.courseName}</p>
                    </td>
                    <td className="px-4 py-3.5 text-xs text-[#555555]">
                      {s.submissionDate ? new Date(s.submissionDate).toLocaleString() : '—'}
                    </td>
                    <td className="px-4 py-3.5 text-xs font-bold text-[#171717]">{s.autoGradedMarks}</td>
                    <td className="px-4 py-3.5 text-xs font-extrabold text-[#86198F]">
                      {s.finalMarks} / {s.totalMarks} ({s.percentage}%)
                    </td>
                    <td className="px-4 py-3.5">
                      <span className={`inline-flex rounded-lg border px-2.5 py-0.5 text-[11px] font-bold ${STATUS_BADGES[s.attemptStatus] || ''}`}>
                        {s.attemptStatus?.replace(/_/g, ' ')}
                      </span>
                    </td>
                    <td className="px-4 py-3.5">
                      {s.resultStatus === 'PUBLISHED' ? (
                        <span className={`inline-flex rounded-lg px-2.5 py-0.5 text-xs font-extrabold ${s.passed ? 'bg-emerald-100 text-emerald-700' : 'bg-red-100 text-red-700'}`}>
                          {s.passed ? 'PASSED' : 'FAILED'}
                        </span>
                      ) : (
                        <span className="text-xs font-medium text-[#555555]">Unpublished</span>
                      )}
                    </td>
                    <td className="px-4 py-3.5 text-right">
                      <button
                        type="button"
                        onClick={() => openEvaluationModal(s.attemptId)}
                        className="inline-flex items-center gap-1.5 rounded-xl bg-[#86198F] px-3.5 py-1.5 text-xs font-bold text-white hover:bg-[#701a75]"
                      >
                        <Eye className="h-3.5 w-3.5" />
                        <span>{s.resultStatus === 'PUBLISHED' ? 'Inspect' : 'Evaluate'}</span>
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Detailed Evaluation Workspace Modal */}
      {activeDetail && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/55 p-4 backdrop-blur-xs">
          <div className="flex max-h-[90vh] w-full max-w-4xl flex-col rounded-2xl border border-[#E5E7EB] bg-white shadow-2xl">
            <div className="flex items-center justify-between border-b border-[#E5E7EB] px-6 py-4">
              <div>
                <h3 className="text-lg font-extrabold text-[#171717]">
                  {activeDetail.quizTitle} — {activeDetail.studentName}
                </h3>
                <p className="text-xs text-[#555555]">
                  {activeDetail.studentEmail} · Attempt #{activeDetail.attemptNumber} · Auto Marks: {activeDetail.autoGradedMarks} · Status: {activeDetail.status}
                </p>
              </div>
              <button type="button" onClick={() => setActiveDetail(null)} className="rounded-lg p-1 text-[#555555] hover:bg-slate-100">
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="flex-1 overflow-y-auto p-6 space-y-5">
              {(activeDetail.answers || []).map((ans, idx) => {
                const isObjective =
                  ans.questionType === 'MCQ' ||
                  ans.questionType === 'MULTI_SELECT' ||
                  ans.questionType === 'TRUE_FALSE';
                const currentGrade = gradeMap[ans.questionId] || { marksAwarded: 0, comment: '' };

                return (
                  <div key={ans.questionId} className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC]/60 p-4 space-y-3">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <span className="text-xs font-extrabold text-[#86198F]">
                        Question {idx + 1} · {ans.questionType} · Max Marks: {ans.maxMarks}
                      </span>
                      {isObjective && (
                        <span className={`rounded-lg px-2.5 py-0.5 text-xs font-bold ${ans.isCorrect ? 'bg-emerald-100 text-emerald-700' : 'bg-red-100 text-red-700'}`}>
                          {ans.isCorrect ? 'Auto-Graded Correct' : 'Incorrect / Unanswered'} ({ans.autoMarksAwarded ?? 0}/{ans.maxMarks})
                        </span>
                      )}
                    </div>

                    <p className="text-sm font-bold text-[#171717]">{ans.questionText}</p>

                    {isObjective ? (
                      <div className="space-y-1.5">
                        {(ans.options || []).map((o) => {
                          const picked = (ans.selectedOptionIds || []).includes(o.id);
                          return (
                            <div
                              key={o.id}
                              className={`flex items-center justify-between rounded-lg border px-3 py-2 text-xs ${
                                o.isCorrect
                                  ? 'border-emerald-300 bg-emerald-50 font-bold text-emerald-900'
                                  : picked
                                    ? 'border-red-300 bg-red-50 font-semibold text-red-800'
                                    : 'border-[#E5E7EB] bg-white text-[#555555]'
                              }`}
                            >
                              <span>{o.optionLabel}. {o.optionText}</span>
                              <div className="flex gap-2">
                                {picked && <span className="rounded bg-slate-800 px-1.5 py-0.5 text-[10px] text-white">Student Picked</span>}
                                {o.isCorrect && <span className="rounded bg-emerald-600 px-1.5 py-0.5 text-[10px] text-white">Correct Answer</span>}
                              </div>
                            </div>
                          );
                        })}
                      </div>
                    ) : (
                      <div className="space-y-2 rounded-xl border border-[#E5E7EB] bg-white p-3.5">
                        <p className="text-[11px] font-bold uppercase tracking-wider text-[#555555]">Student Response</p>
                        {ans.textAnswer && (
                          <p className="whitespace-pre-wrap text-sm text-[#171717]">{ans.textAnswer}</p>
                        )}
                        {ans.fileUrl && (
                          <a
                            href={ans.fileUrl}
                            target="_blank"
                            rel="noreferrer"
                            className="inline-flex items-center gap-1.5 rounded-lg border border-[#86198F]/30 bg-[#86198F]/5 px-3 py-1.5 text-xs font-bold text-[#86198F]"
                          >
                            <FileText className="h-3.5 w-3.5" /> Open Uploaded File ({ans.fileName || 'Attachment'})
                          </a>
                        )}
                        {!ans.textAnswer && !ans.fileUrl && (
                          <p className="text-xs italic text-[#555555]">No answer submitted.</p>
                        )}
                      </div>
                    )}

                    {/* Manual marks & question comment */}
                    <div className="grid grid-cols-1 gap-3 pt-1 sm:grid-cols-4">
                      <div>
                        <label className="block text-[11px] font-bold text-[#555555]">Marks (0 - {ans.maxMarks})</label>
                        <input
                          type="number"
                          min={0}
                          max={ans.maxMarks}
                          step={0.5}
                          value={currentGrade.marksAwarded}
                          onChange={(e) =>
                            setGradeMap((prev) => ({
                              ...prev,
                              [ans.questionId]: { ...currentGrade, marksAwarded: e.target.value },
                            }))
                          }
                          className="mt-1 w-full rounded-lg border border-[#E5E7EB] bg-white px-3 py-1.5 text-xs font-bold"
                        />
                      </div>
                      <div className="sm:col-span-3">
                        <label className="block text-[11px] font-bold text-[#555555]">Answer-wise Teacher Comment</label>
                        <input
                          value={currentGrade.comment}
                          onChange={(e) =>
                            setGradeMap((prev) => ({
                              ...prev,
                              [ans.questionId]: { ...currentGrade, comment: e.target.value },
                            }))
                          }
                          placeholder="Add feedback on this answer..."
                          className="mt-1 w-full rounded-lg border border-[#E5E7EB] bg-white px-3 py-1.5 text-xs"
                        />
                      </div>
                    </div>
                  </div>
                );
              })}

              <div className="rounded-xl border border-[#E5E7EB] bg-white p-4">
                <label className="block text-xs font-bold uppercase tracking-wider text-[#555555]">
                  Overall Evaluation Feedback
                </label>
                <textarea
                  rows={2}
                  value={overallFeedback}
                  onChange={(e) => setOverallFeedback(e.target.value)}
                  placeholder="Write summary feedback for the learner (visible only after result publication)..."
                  className="mt-2 w-full rounded-xl border border-[#E5E7EB] px-3.5 py-2.5 text-sm outline-none focus:border-[#86198F]"
                />
              </div>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-3 border-t border-[#E5E7EB] bg-[#F8F9FC] px-6 py-4 rounded-b-2xl">
              <div className="text-xs font-bold text-[#171717]">
                Calculated Total:{' '}
                <span className="text-[#86198F]">
                  {Object.values(gradeMap).reduce((sum, g) => sum + (Number(g.marksAwarded) || 0), 0)} / {activeDetail.totalMarks}
                </span>
                {' · '}Passing Marks: {activeDetail.passingMarks}
              </div>

              <div className="flex flex-wrap items-center gap-2.5">
                <button
                  type="button"
                  disabled={savingEval}
                  onClick={() => handleSaveEvaluation({ saveAsDraft: true, publishImmediately: false })}
                  className="inline-flex items-center gap-1.5 rounded-xl border border-[#E5E7EB] bg-white px-4 py-2 text-xs font-bold text-[#171717] hover:border-[#86198F]"
                >
                  <Save className="h-3.5 w-3.5" /> Save Draft
                </button>
                <button
                  type="button"
                  disabled={savingEval}
                  onClick={() => handleSaveEvaluation({ saveAsDraft: false, publishImmediately: false })}
                  className="inline-flex items-center gap-1.5 rounded-xl bg-[#86198F] px-4 py-2 text-xs font-bold text-white hover:bg-[#701a75]"
                >
                  <CheckCircle2 className="h-3.5 w-3.5" /> Finalize Evaluation
                </button>
                <button
                  type="button"
                  disabled={savingEval}
                  onClick={() => handleSaveEvaluation({ saveAsDraft: false, publishImmediately: true })}
                  className="inline-flex items-center gap-1.5 rounded-xl bg-[#FF6B00] px-4 py-2 text-xs font-bold text-white shadow-sm hover:bg-[#E65D00]"
                >
                  <Send className="h-3.5 w-3.5" /> Finalize & Publish Results
                </button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
