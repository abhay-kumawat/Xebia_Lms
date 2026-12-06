import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useNavigate, useParams, useSearchParams } from 'react-router-dom';
import {
  ArrowLeft,
  ArrowRight,
  Clock,
  Flag,
  CheckCircle2,
  Upload,
  Send,
  Award,
  Download,
  ExternalLink,
  AlertTriangle,
  Lock,
} from 'lucide-react';
import { assessmentPlatformService } from '@/services/assessmentPlatformService';
import { useToast } from '@/hooks/useToast';

function formatClock(totalSeconds) {
  const s = Math.max(0, Math.floor(totalSeconds || 0));
  const m = Math.floor(s / 60);
  const rem = s % 60;
  return `${String(m).padStart(2, '0')}:${String(rem).padStart(2, '0')}`;
}

export default function StudentQuizRunner() {
  const { quizId } = useParams();
  const [searchParams] = useSearchParams();
  const requestedAttemptId = searchParams.get('attemptId');
  const navigate = useNavigate();
  const { showToast } = useToast();

  const [attempt, setAttempt] = useState(null);
  const [loading, setLoading] = useState(true);
  const [currentIndex, setCurrentIndex] = useState(0);
  const [remainingSeconds, setRemainingSeconds] = useState(0);
  const [answersState, setAnswersState] = useState({});
  const [savingStatus, setSavingStatus] = useState('Saved');
  const [confirmSubmitOpen, setConfirmSubmitOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const autoSubmitFiredRef = useRef(false);

  const hydrateAttempt = useCallback((data) => {
    setAttempt(data);
    setRemainingSeconds(data.remainingSeconds || 0);
    const map = {};
    (data.answers || []).forEach((a) => {
      map[a.questionId] = {
        selectedOptionIds: a.selectedOptionIds || [],
        textAnswer: a.textAnswer || '',
        fileUrl: a.fileUrl || '',
        fileName: a.fileName || '',
        markedForReview: Boolean(a.markedForReview),
      };
    });
    setAnswersState(map);
  }, []);

  useEffect(() => {
    setLoading(true);
    const req = requestedAttemptId
      ? assessmentPlatformService.studentGetAttempt(requestedAttemptId)
      : assessmentPlatformService.studentStartOrResumeAttempt(quizId);

    req
      .then(hydrateAttempt)
      .catch((err) => {
        showToast(err?.response?.data?.message || 'Unable to open quiz session', 'error');
        navigate('/student/assessments', { replace: true });
      })
      .finally(() => setLoading(false));
  }, [quizId, requestedAttemptId, hydrateAttempt, navigate, showToast]);

  const handleFinalSubmit = useCallback(
    async (isAuto = false) => {
      if (!attempt || submitting) return;
      setSubmitting(true);
      try {
        const answers = Object.entries(answersState).map(([qId, val]) => ({
          questionId: Number(qId),
          ...val,
        }));
        const submitted = await assessmentPlatformService.studentSubmitAttempt(attempt.attemptId, {
          answers,
          autoSubmitted: isAuto,
        });
        hydrateAttempt(submitted);
        setConfirmSubmitOpen(false);
        showToast(
          isAuto ? 'Time expired — quiz submitted automatically.' : 'Quiz submitted successfully!',
          'success'
        );
      } catch (err) {
        showToast(err?.response?.data?.message || 'Submission failed', 'error');
      } finally {
        setSubmitting(false);
      }
    },
    [attempt, answersState, submitting, hydrateAttempt, showToast]
  );

  // Server-synced countdown timer
  useEffect(() => {
    if (!attempt || attempt.locked || attempt.status !== 'IN_PROGRESS') return;

    const timer = setInterval(() => {
      setRemainingSeconds((prev) => {
        if (prev <= 1) {
          clearInterval(timer);
          if (!autoSubmitFiredRef.current) {
            autoSubmitFiredRef.current = true;
            handleFinalSubmit(true);
          }
          return 0;
        }
        return prev - 1;
      });
    }, 1000);

    return () => clearInterval(timer);
  }, [attempt, handleFinalSubmit]);

  const persistAnswer = async (questionId, nextPartial) => {
    const merged = {
      ...(answersState[questionId] || {
        selectedOptionIds: [],
        textAnswer: '',
        fileUrl: '',
        fileName: '',
        markedForReview: false,
      }),
      ...nextPartial,
    };

    setAnswersState((prev) => ({ ...prev, [questionId]: merged }));
    if (!attempt || attempt.locked) return;

    setSavingStatus('Saving...');
    try {
      await assessmentPlatformService.studentSaveAnswer(attempt.attemptId, {
        questionId,
        ...merged,
      });
      setSavingStatus('Auto-saved');
    } catch {
      setSavingStatus('Save delayed');
    }
  };

  const handleFileUpload = async (questionId, file) => {
    if (!file || !attempt) return;
    try {
      setSavingStatus('Uploading...');
      const uploaded = await assessmentPlatformService.studentUploadAnswerFile(attempt.attemptId, file);
      await persistAnswer(questionId, {
        fileUrl: uploaded.url,
        fileName: uploaded.fileName,
      });
      showToast('File uploaded & attached to answer', 'success');
    } catch (err) {
      setSavingStatus('Upload failed');
      showToast(err?.response?.data?.message || 'Upload failed', 'error');
    }
  };

  const questions = attempt?.answers || [];
  const currentQ = questions[currentIndex];
  const currentAns = currentQ ? answersState[currentQ.questionId] || {} : {};

  const questionStatusStats = useMemo(() => {
    let answered = 0;
    let flagged = 0;
    questions.forEach((q) => {
      const a = answersState[q.questionId];
      const hasVal =
        (a?.selectedOptionIds?.length || 0) > 0 ||
        Boolean(a?.textAnswer?.trim()) ||
        Boolean(a?.fileUrl);
      if (hasVal) answered++;
      if (a?.markedForReview) flagged++;
    });
    return { answered, flagged, unanswered: Math.max(0, questions.length - answered) };
  }, [questions, answersState]);

  if (loading || !attempt) {
    return (
      <div className="flex h-80 items-center justify-center">
        <div className="h-9 w-9 animate-spin rounded-full border-4 border-[#86198F] border-t-transparent" />
      </div>
    );
  }

  // ─── Locked / Post-Submission & Result View ──────────────────────────────────
  if (attempt.locked || attempt.status !== 'IN_PROGRESS') {
    return (
      <div className="mx-auto max-w-4xl space-y-6 pb-12">
        <div className="flex items-center justify-between">
          <button
            type="button"
            onClick={() => navigate('/student/assessments')}
            className="inline-flex items-center gap-1.5 rounded-xl border border-[#E5E7EB] bg-white px-4 py-2 text-xs font-bold text-[#171717]"
          >
            <ArrowLeft className="h-4 w-4" /> Back to Assessments
          </button>
        </div>

        <div className="rounded-2xl border border-[#E5E7EB] bg-white p-8 shadow-card text-center space-y-4">
          <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-[#86198F]/10 text-[#86198F]">
            {attempt.resultPublished ? <Award className="h-7 w-7" /> : <Lock className="h-7 w-7" />}
          </div>
          <h1 className="text-2xl font-extrabold text-[#171717]">{attempt.quizTitle}</h1>
          <p className="text-xs font-semibold text-[#555555]">
            Attempt #{attempt.attemptNumber} · Submitted{' '}
            {attempt.submittedAt ? new Date(attempt.submittedAt).toLocaleString() : ''}
          </p>

          {!attempt.resultPublished ? (
            <div className="mx-auto max-w-lg rounded-xl border border-amber-200 bg-amber-50 p-4 text-xs font-medium text-amber-900">
              Your responses are securely locked and recorded ({attempt.status.replace(/_/g, ' ')}). Final marks and feedback will appear here once your instructor publishes the results.
            </div>
          ) : (
            <div className="space-y-5 pt-2">
              <div className="mx-auto grid max-w-2xl grid-cols-2 gap-3 sm:grid-cols-4">
                <div className="rounded-xl bg-[#F8F9FC] p-3">
                  <p className="text-xs text-[#555555]">Final Score</p>
                  <p className="text-xl font-extrabold text-[#86198F]">
                    {attempt.obtainedMarks} / {attempt.totalMarks}
                  </p>
                </div>
                <div className="rounded-xl bg-[#F8F9FC] p-3">
                  <p className="text-xs text-[#555555]">Percentage</p>
                  <p className="text-xl font-extrabold text-[#171717]">{attempt.percentage}%</p>
                </div>
                <div className="rounded-xl bg-[#F8F9FC] p-3">
                  <p className="text-xs text-[#555555]">Status</p>
                  <p className={`text-xl font-extrabold ${attempt.passed ? 'text-emerald-600' : 'text-red-600'}`}>
                    {attempt.passed ? 'PASSED' : 'FAILED'}
                  </p>
                </div>
                <div className="rounded-xl bg-[#F8F9FC] p-3">
                  <p className="text-xs text-[#555555]">Passing Marks</p>
                  <p className="text-xl font-extrabold text-[#171717]">{attempt.passingMarks}</p>
                </div>
              </div>

              {attempt.overallFeedback && (
                <div className="mx-auto max-w-2xl rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-4 text-left text-sm">
                  <p className="text-xs font-bold uppercase tracking-wider text-[#86198F]">Instructor Feedback</p>
                  <p className="mt-1 text-[#171717]">{attempt.overallFeedback}</p>
                </div>
              )}

              {attempt.certificateId && (
                <div className="flex flex-wrap justify-center gap-3 pt-2">
                  <button
                    type="button"
                    onClick={() => assessmentPlatformService.studentDownloadCertificatePdf(attempt.certificateId)}
                    className="inline-flex items-center gap-2 rounded-xl bg-[#FF6B00] px-5 py-2.5 text-xs font-bold text-white shadow-sm hover:bg-[#E65D00]"
                  >
                    <Download className="h-4 w-4" /> Download Verified Certificate PDF ({attempt.certificateId})
                  </button>
                  <button
                    type="button"
                    onClick={() => navigate(`/verify-certificate/${attempt.certificateId}`)}
                    className="inline-flex items-center gap-2 rounded-xl border border-[#E5E7EB] bg-white px-4 py-2.5 text-xs font-bold text-[#171717]"
                  >
                    <ExternalLink className="h-4 w-4" /> Verify QR Link
                  </button>
                </div>
              )}
            </div>
          )}
        </div>

        {/* Question-wise published review */}
        {attempt.resultPublished && (
          <div className="space-y-4">
            <h2 className="text-base font-extrabold text-[#171717]">Question-wise Evaluation Review</h2>
            {questions.map((q, idx) => (
              <div key={q.questionId} className="rounded-2xl border border-[#E5E7EB] bg-white p-5 space-y-2.5">
                <div className="flex items-center justify-between text-xs font-bold">
                  <span className="text-[#86198F]">Question {idx + 1} · {q.questionType}</span>
                  <span className="text-[#171717]">
                    Awarded: {q.finalMarks ?? q.manualMarksAwarded ?? q.autoMarksAwarded ?? 0} / {q.maxMarks}
                  </span>
                </div>
                <p className="text-sm font-bold text-[#171717]">{q.questionText}</p>
                {q.options?.length > 0 && (
                  <div className="space-y-1">
                    {q.options.map((o) => {
                      const picked = (q.selectedOptionIds || []).includes(o.id);
                      return (
                        <div
                          key={o.id}
                          className={`rounded-lg border px-3 py-2 text-xs ${
                            o.isCorrect
                              ? 'border-emerald-300 bg-emerald-50 font-bold text-emerald-900'
                              : picked
                                ? 'border-red-300 bg-red-50 text-red-800'
                                : 'border-[#E5E7EB] bg-[#F8F9FC]'
                          }`}
                        >
                          {o.optionLabel}. {o.optionText} {picked ? '(Your choice)' : ''} {o.isCorrect ? '✓' : ''}
                        </div>
                      );
                    })}
                  </div>
                )}
                {q.textAnswer && <p className="rounded-lg bg-[#F8F9FC] p-3 text-xs text-[#171717]">Your Answer: {q.textAnswer}</p>}
                {q.teacherComment && <p className="text-xs font-semibold text-[#FF6B00]">Teacher Comment: {q.teacherComment}</p>}
                {q.explanation && <p className="text-xs text-[#555555]">Explanation: {q.explanation}</p>}
              </div>
            ))}
          </div>
        )}
      </div>
    );
  }

  // ─── Active Timed Quiz Taking Interface ─────────────────────────────────────
  return (
    <div className="mx-auto max-w-6xl space-y-5 pb-12">
      {/* Top Bar */}
      <div className="sticky top-0 z-20 flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[#E5E7EB] bg-white px-5 py-3.5 shadow-sm">
        <div>
          <h1 className="text-base font-extrabold text-[#171717]">{attempt.quizTitle}</h1>
          <p className="text-xs text-[#555555]">
            {attempt.courseName} · Attempt #{attempt.attemptNumber} ·{' '}
            <span className="font-semibold text-[#01AC9F]">{savingStatus}</span>
          </p>
        </div>

        <div className="flex items-center gap-3">
          <div className={`inline-flex items-center gap-1.5 rounded-xl px-3.5 py-2 text-sm font-extrabold ${
            remainingSeconds < 120 ? 'bg-red-50 text-red-600' : 'bg-[#86198F]/10 text-[#86198F]'
          }`}>
            <Clock className="h-4 w-4" />
            <span>{formatClock(remainingSeconds)}</span>
          </div>

          <button
            type="button"
            onClick={() => setConfirmSubmitOpen(true)}
            className="inline-flex items-center gap-1.5 rounded-xl bg-[#FF6B00] px-4 py-2 text-xs font-bold text-white shadow-sm hover:bg-[#E65D00]"
          >
            <Send className="h-3.5 w-3.5" /> Submit Quiz
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-4">
        {/* Question Card */}
        <div className="lg:col-span-3 rounded-2xl border border-[#E5E7EB] bg-white p-6 shadow-card space-y-5">
          {currentQ && (
            <>
              <div className="flex flex-wrap items-center justify-between gap-2 border-b border-[#E5E7EB] pb-3">
                <span className="text-xs font-extrabold text-[#86198F]">
                  Question {currentIndex + 1} of {questions.length} · {currentQ.questionType.replace(/_/g, ' ')} · {currentQ.maxMarks} Marks
                </span>
                <button
                  type="button"
                  onClick={() => persistAnswer(currentQ.questionId, { markedForReview: !currentAns.markedForReview })}
                  className={`inline-flex items-center gap-1.5 rounded-xl border px-3 py-1.5 text-xs font-bold ${
                    currentAns.markedForReview
                      ? 'border-amber-300 bg-amber-50 text-amber-700'
                      : 'border-[#E5E7EB] text-[#555555]'
                  }`}
                >
                  <Flag className="h-3.5 w-3.5" />
                  <span>{currentAns.markedForReview ? 'Marked for Review' : 'Mark for Review'}</span>
                </button>
              </div>

              <div className="space-y-2">
                <p className="text-base font-bold leading-relaxed text-[#171717]">{currentQ.questionText}</p>
                {currentQ.instructions && (
                  <p className="text-xs italic text-[#555555]">{currentQ.instructions}</p>
                )}
                {currentQ.attachmentUrl && (
                  <a
                    href={currentQ.attachmentUrl}
                    target="_blank"
                    rel="noreferrer"
                    className="inline-flex items-center gap-1.5 text-xs font-bold text-[#86198F] underline"
                  >
                    View Reference Attachment
                  </a>
                )}
              </div>

              {/* Dynamic Answer Input by Question Type */}
              {(currentQ.questionType === 'MCQ' || currentQ.questionType === 'TRUE_FALSE') && (
                <div className="space-y-2.5">
                  {(currentQ.options || []).map((opt) => {
                    const checked = (currentAns.selectedOptionIds || []).includes(opt.id);
                    return (
                      <label
                        key={opt.id}
                        className={`flex cursor-pointer items-center gap-3 rounded-xl border p-3.5 text-sm transition-all ${
                          checked
                            ? 'border-[#86198F] bg-[#86198F]/[0.06] font-semibold text-[#171717]'
                            : 'border-[#E5E7EB] hover:border-[#86198F]/40'
                        }`}
                      >
                        <input
                          type="radio"
                          name={`q-${currentQ.questionId}`}
                          checked={checked}
                          onChange={() => persistAnswer(currentQ.questionId, { selectedOptionIds: [opt.id] })}
                          className="h-4 w-4 accent-[#86198F]"
                        />
                        <span className="font-bold text-[#86198F]">{opt.optionLabel}.</span>
                        <span>{opt.optionText}</span>
                      </label>
                    );
                  })}
                </div>
              )}

              {currentQ.questionType === 'MULTI_SELECT' && (
                <div className="space-y-2.5">
                  {(currentQ.options || []).map((opt) => {
                    const selected = currentAns.selectedOptionIds || [];
                    const checked = selected.includes(opt.id);
                    return (
                      <label
                        key={opt.id}
                        className={`flex cursor-pointer items-center gap-3 rounded-xl border p-3.5 text-sm transition-all ${
                          checked
                            ? 'border-[#86198F] bg-[#86198F]/[0.06] font-semibold text-[#171717]'
                            : 'border-[#E5E7EB] hover:border-[#86198F]/40'
                        }`}
                      >
                        <input
                          type="checkbox"
                          checked={checked}
                          onChange={() => {
                            const nextIds = checked
                              ? selected.filter((id) => id !== opt.id)
                              : [...selected, opt.id];
                            persistAnswer(currentQ.questionId, { selectedOptionIds: nextIds });
                          }}
                          className="h-4 w-4 accent-[#86198F]"
                        />
                        <span className="font-bold text-[#86198F]">{opt.optionLabel}.</span>
                        <span>{opt.optionText}</span>
                      </label>
                    );
                  })}
                </div>
              )}

              {(currentQ.questionType === 'SHORT_ANSWER' || currentQ.questionType === 'LONG_ANSWER') && (
                <textarea
                  rows={currentQ.questionType === 'LONG_ANSWER' ? 7 : 3}
                  value={currentAns.textAnswer || ''}
                  onChange={(e) => {
                    const val = e.target.value;
                    setAnswersState((prev) => ({
                      ...prev,
                      [currentQ.questionId]: { ...(prev[currentQ.questionId] || {}), textAnswer: val },
                    }));
                  }}
                  onBlur={(e) => persistAnswer(currentQ.questionId, { textAnswer: e.target.value })}
                  placeholder="Type your response here (saved automatically)..."
                  className="w-full rounded-xl border border-[#E5E7EB] p-3.5 text-sm text-[#171717] outline-none focus:border-[#86198F]"
                />
              )}

              {currentQ.questionType === 'FILE_UPLOAD' && (
                <div className="rounded-xl border border-dashed border-[#86198F]/40 bg-[#F8F9FC] p-6 text-center space-y-3">
                  <Upload className="mx-auto h-7 w-7 text-[#86198F]" />
                  <p className="text-xs font-semibold text-[#555555]">
                    Upload PDF, DOCX, ZIP, or image file as your submission
                  </p>
                  <label className="inline-flex cursor-pointer items-center gap-2 rounded-xl bg-[#86198F] px-4 py-2 text-xs font-bold text-white">
                    <span>Choose File</span>
                    <input
                      type="file"
                      className="hidden"
                      onChange={(e) => handleFileUpload(currentQ.questionId, e.target.files?.[0])}
                    />
                  </label>
                  {currentAns.fileUrl && (
                    <p className="text-xs font-bold text-emerald-700">
                      <CheckCircle2 className="mr-1 inline h-4 w-4" /> Attached: {currentAns.fileName || currentAns.fileUrl}
                    </p>
                  )}
                </div>
              )}

              {/* Previous / Next Controls */}
              <div className="flex items-center justify-between border-t border-[#E5E7EB] pt-4">
                <button
                  type="button"
                  disabled={currentIndex === 0}
                  onClick={() => setCurrentIndex((i) => Math.max(0, i - 1))}
                  className="inline-flex items-center gap-1.5 rounded-xl border border-[#E5E7EB] px-4 py-2 text-xs font-bold text-[#171717] disabled:opacity-40"
                >
                  <ArrowLeft className="h-3.5 w-3.5" /> Previous
                </button>
                <button
                  type="button"
                  disabled={currentIndex >= questions.length - 1}
                  onClick={() => setCurrentIndex((i) => Math.min(questions.length - 1, i + 1))}
                  className="inline-flex items-center gap-1.5 rounded-xl bg-[#86198F] px-4 py-2 text-xs font-bold text-white disabled:opacity-40"
                >
                  Next <ArrowRight className="h-3.5 w-3.5" />
                </button>
              </div>
            </>
          )}
        </div>

        {/* Question Palette Sidebar */}
        <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-card space-y-4 h-fit">
          <h3 className="text-sm font-extrabold text-[#171717]">Question Navigator</h3>
          <div className="grid grid-cols-5 gap-2">
            {questions.map((q, i) => {
              const a = answersState[q.questionId];
              const isAnswered =
                (a?.selectedOptionIds?.length || 0) > 0 ||
                Boolean(a?.textAnswer?.trim()) ||
                Boolean(a?.fileUrl);
              const isReview = Boolean(a?.markedForReview);
              const isCurrent = i === currentIndex;

              let style = 'border-[#E5E7EB] bg-[#F8F9FC] text-[#555555]';
              if (isReview) style = 'border-amber-300 bg-amber-100 text-amber-800';
              else if (isAnswered) style = 'border-emerald-300 bg-emerald-100 text-emerald-800';
              if (isCurrent) style += ' ring-2 ring-[#86198F]';

              return (
                <button
                  key={q.questionId}
                  type="button"
                  onClick={() => setCurrentIndex(i)}
                  className={`h-9 rounded-lg border text-xs font-extrabold transition-all ${style}`}
                >
                  {i + 1}
                </button>
              );
            })}
          </div>

          <div className="space-y-1.5 border-t border-[#E5E7EB] pt-3 text-xs text-[#555555]">
            <p>Answered: <strong className="text-emerald-700">{questionStatusStats.answered}</strong></p>
            <p>Marked for Review: <strong className="text-amber-700">{questionStatusStats.flagged}</strong></p>
            <p>Unanswered: <strong className="text-[#171717]">{questionStatusStats.unanswered}</strong></p>
          </div>
        </div>
      </div>

      {/* Confirmation Dialog */}
      {confirmSubmitOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4 backdrop-blur-xs">
          <div className="w-full max-w-md rounded-2xl border border-[#E5E7EB] bg-white p-6 shadow-2xl space-y-4">
            <div className="flex items-start gap-3">
              <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-[#FF6B00]/10 text-[#FF6B00]">
                <AlertTriangle className="h-5 w-5" />
              </div>
              <div>
                <h3 className="text-base font-extrabold text-[#171717]">Submit Quiz Attempt?</h3>
                <p className="mt-1 text-xs leading-relaxed text-[#555555]">
                  Once submitted, this attempt will be permanently locked. You have answered{' '}
                  <strong>{questionStatusStats.answered}</strong> of <strong>{questions.length}</strong> questions
                  {questionStatusStats.flagged > 0 ? ` (${questionStatusStats.flagged} marked for review)` : ''}.
                </p>
              </div>
            </div>

            <div className="flex justify-end gap-2.5 pt-2">
              <button
                type="button"
                disabled={submitting}
                onClick={() => setConfirmSubmitOpen(false)}
                className="rounded-xl border border-[#E5E7EB] px-4 py-2 text-xs font-bold text-[#555555]"
              >
                Continue Quiz
              </button>
              <button
                type="button"
                disabled={submitting}
                onClick={() => handleFinalSubmit(false)}
                className="rounded-xl bg-[#FF6B00] px-5 py-2 text-xs font-bold text-white hover:bg-[#E65D00] disabled:opacity-50"
              >
                {submitting ? 'Submitting...' : 'Confirm & Submit'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
