import React, { useEffect, useMemo, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  Plus,
  Trash2,
  ArrowUp,
  ArrowDown,
  Save,
  Send,
  Eye,
  Paperclip,
  CheckCircle2,
  Award,
  Sparkles,
  X,
} from 'lucide-react';
import PageHeader from '@/components/layout/PageHeader';
import { useToast } from '@/hooks/useToast';
import { useCatalog } from '@/hooks/useCatalog';
import { assessmentPlatformService } from '@/services/assessmentPlatformService';

const QUESTION_TYPES = [
  { value: 'MCQ', label: 'MCQ (Single Choice)' },
  { value: 'MULTI_SELECT', label: 'Multiple Select' },
  { value: 'TRUE_FALSE', label: 'True / False' },
  { value: 'SHORT_ANSWER', label: 'Short Answer' },
  { value: 'LONG_ANSWER', label: 'Long Answer' },
  { value: 'FILE_UPLOAD', label: 'File Upload' },
];

function createBlankQuestion(type = 'MCQ') {
  if (type === 'TRUE_FALSE') {
    return {
      questionType: 'TRUE_FALSE',
      question: '',
      instructions: '',
      attachmentUrl: '',
      marks: 2,
      explanation: '',
      options: [
        { optionText: 'True', isCorrect: true },
        { optionText: 'False', isCorrect: false },
      ],
    };
  }
  if (type === 'SHORT_ANSWER' || type === 'LONG_ANSWER' || type === 'FILE_UPLOAD') {
    return {
      questionType: type,
      question: '',
      instructions: '',
      attachmentUrl: '',
      marks: type === 'LONG_ANSWER' ? 10 : 5,
      explanation: '',
      options: [],
    };
  }
  return {
    questionType: type,
    question: '',
    instructions: '',
    attachmentUrl: '',
    marks: 2,
    explanation: '',
    options: [
      { optionText: '', isCorrect: true },
      { optionText: '', isCorrect: false },
      { optionText: '', isCorrect: false },
      { optionText: '', isCorrect: false },
    ],
  };
}

export default function TeacherQuizBuilderPage() {
  const { quizId } = useParams();
  const isEdit = Boolean(quizId);
  const navigate = useNavigate();
  const { showToast } = useToast();
  const { courses } = useCatalog();

  const [loading, setLoading] = useState(isEdit);
  const [saving, setSaving] = useState(false);
  const [previewOpen, setPreviewOpen] = useState(false);

  const [form, setForm] = useState({
    title: '',
    course: '',
    courseId: '',
    description: '',
    instructions: 'Read every question carefully. Objective questions are auto-graded.',
    durationMinutes: 30,
    passingPercent: 60,
    passingMarks: '',
    maxAttempts: 2,
    startDate: '',
    dueDateTs: '',
    certificateEnabled: true,
    randomizeQuestions: false,
    showExplanations: true,
  });

  const [questions, setQuestions] = useState([createBlankQuestion('MCQ')]);

  useEffect(() => {
    if (!isEdit) return;
    setLoading(true);
    assessmentPlatformService
      .teacherGetQuiz(quizId)
      .then((detail) => {
        if (!detail?.summary) return;
        const s = detail.summary;
        setForm({
          title: s.title || '',
          course: s.course || '',
          courseId: s.courseId ? String(s.courseId) : '',
          description: s.description || '',
          instructions: s.instructions || '',
          durationMinutes: s.durationMinutes ?? 30,
          passingPercent: s.passingPercent ?? 60,
          passingMarks: s.passingMarks ?? '',
          maxAttempts: s.maxAttempts ?? 1,
          startDate: s.startDate ? s.startDate.slice(0, 16) : '',
          dueDateTs: s.dueDateTs ? s.dueDateTs.slice(0, 16) : '',
          certificateEnabled: s.certificateEnabled !== false,
          randomizeQuestions: Boolean(s.randomizeQuestions),
          showExplanations: s.showExplanations !== false,
        });
        if (detail.questions?.length) {
          setQuestions(
            detail.questions.map((q) => ({
              questionType: q.questionType || 'MCQ',
              question: q.question || '',
              instructions: q.instructions || '',
              attachmentUrl: q.attachmentUrl || '',
              marks: q.marks ?? 2,
              explanation: q.explanation || '',
              options: (q.options || []).map((o) => ({
                optionText: o.optionText || '',
                isCorrect: Boolean(o.isCorrect),
              })),
            }))
          );
        }
      })
      .catch((err) => showToast(err?.response?.data?.message || 'Failed to load quiz', 'error'))
      .finally(() => setLoading(false));
  }, [isEdit, quizId, showToast]);

  const computedTotalMarks = useMemo(
    () => questions.reduce((sum, q) => sum + (Number(q.marks) || 1), 0),
    [questions]
  );

  const handleQuestionTypeChange = (idx, nextType) => {
    setQuestions((prev) =>
      prev.map((q, i) => {
        if (i !== idx) return q;
        const template = createBlankQuestion(nextType);
        return {
          ...template,
          question: q.question,
          instructions: q.instructions,
          attachmentUrl: q.attachmentUrl,
          explanation: q.explanation,
          marks: q.marks,
          options:
            (nextType === 'MCQ' || nextType === 'MULTI_SELECT') &&
            (q.questionType === 'MCQ' || q.questionType === 'MULTI_SELECT') &&
            q.options?.length
              ? q.options
              : template.options,
        };
      })
    );
  };

  const handleMoveQuestion = (idx, dir) => {
    const target = idx + dir;
    if (target < 0 || target >= questions.length) return;
    setQuestions((prev) => {
      const next = [...prev];
      [next[idx], next[target]] = [next[target], next[idx]];
      return next;
    });
  };

  const handleUploadAttachment = async (qIdx, file) => {
    if (!file) return;
    try {
      const uploaded = await assessmentPlatformService.teacherUploadQuestionAttachment(file);
      if (uploaded?.url) {
        setQuestions((prev) =>
          prev.map((q, i) => (i === qIdx ? { ...q, attachmentUrl: uploaded.url } : q))
        );
        showToast('Question attachment uploaded', 'success');
      }
    } catch (err) {
      showToast(err?.response?.data?.message || 'Attachment upload failed', 'error');
    }
  };

  const handleSave = async (status) => {
    if (!form.title.trim()) {
      showToast('Please enter a quiz title', 'error');
      return;
    }
    if (questions.some((q) => !q.question.trim())) {
      showToast('Every question must have question text', 'error');
      return;
    }

    setSaving(true);
    try {
      const payload = {
        title: form.title.trim(),
        course: form.course || 'General',
        courseId: form.courseId ? Number(form.courseId) : null,
        description: form.description,
        instructions: form.instructions,
        durationMinutes: Number(form.durationMinutes) || 30,
        passingPercent: Number(form.passingPercent) || 60,
        passingMarks: form.passingMarks ? Number(form.passingMarks) : null,
        maxAttempts: Number(form.maxAttempts) || 1,
        startDate: form.startDate ? `${form.startDate}:00` : null,
        dueDateTs: form.dueDateTs ? `${form.dueDateTs}:00` : null,
        status,
        certificateEnabled: Boolean(form.certificateEnabled),
        randomizeQuestions: Boolean(form.randomizeQuestions),
        showExplanations: Boolean(form.showExplanations),
        questions: questions.map((q) => ({
          questionType: q.questionType,
          question: q.question.trim(),
          instructions: q.instructions,
          attachmentUrl: q.attachmentUrl,
          marks: Number(q.marks) || 1,
          explanation: q.explanation,
          options: q.options || [],
        })),
      };

      if (isEdit) {
        await assessmentPlatformService.teacherUpdateQuiz(quizId, payload);
      } else {
        await assessmentPlatformService.teacherCreateQuiz(payload);
      }

      showToast(
        status === 'PUBLISHED' ? 'Quiz published and ready for assignment!' : 'Quiz saved as draft',
        'success'
      );
      navigate('/teacher/assessments');
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to save quiz', 'error');
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return (
      <div className="flex h-72 items-center justify-center">
        <div className="h-8 w-8 animate-spin rounded-full border-4 border-[#86198F] border-t-transparent" />
      </div>
    );
  }

  return (
    <div className="space-y-6 pb-12">
      <PageHeader
        title={isEdit ? 'Edit Quiz Assessment' : 'Create Quiz Assessment'}
        description="Configure quiz settings, availability window, certificate eligibility, and build multi-format questions."
        action={
          <div className="flex flex-wrap items-center gap-2.5">
            <button
              type="button"
              onClick={() => navigate('/teacher/assessments')}
              className="inline-flex items-center gap-1.5 rounded-xl border border-[#E5E7EB] bg-white px-3.5 py-2.5 text-xs font-bold text-[#252525] hover:border-[#86198F]/40"
            >
              <ArrowLeft className="h-3.5 w-3.5" /> Back
            </button>
            <button
              type="button"
              onClick={() => setPreviewOpen(true)}
              className="inline-flex items-center gap-1.5 rounded-xl border border-[#E5E7EB] bg-white px-3.5 py-2.5 text-xs font-bold text-[#252525] hover:border-[#86198F]/40"
            >
              <Eye className="h-3.5 w-3.5" /> Preview ({questions.length})
            </button>
            <button
              type="button"
              disabled={saving}
              onClick={() => handleSave('DRAFT')}
              className="inline-flex items-center gap-1.5 rounded-xl border border-[#86198F]/30 bg-[#86198F]/10 px-4 py-2.5 text-xs font-bold text-[#86198F] hover:bg-[#86198F]/15 disabled:opacity-50"
            >
              <Save className="h-3.5 w-3.5" /> Save Draft
            </button>
            <button
              type="button"
              disabled={saving}
              onClick={() => handleSave('PUBLISHED')}
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#FF6B00] px-4 py-2.5 text-xs font-bold text-white shadow-sm hover:bg-[#E65D00] disabled:opacity-50"
            >
              <Send className="h-3.5 w-3.5" /> {saving ? 'Saving...' : 'Save & Publish'}
            </button>
          </div>
        }
      />

      {/* Quiz Settings Card */}
      <div className="rounded-2xl border border-[#E5E7EB] bg-white p-6 shadow-card space-y-5">
        <div className="flex items-center justify-between border-b border-[#E5E7EB] pb-3">
          <h2 className="text-base font-extrabold text-[#171717]">1. Quiz Configuration & Availability</h2>
          <span className="rounded-full bg-[#86198F]/10 px-3 py-1 text-xs font-bold text-[#86198F]">
            Total Marks: {computedTotalMarks}
          </span>
        </div>

        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          <div>
            <label className="block text-xs font-bold uppercase tracking-wider text-[#555555]">Quiz Title *</label>
            <input
              value={form.title}
              onChange={(e) => setForm({ ...form, title: e.target.value })}
              placeholder="e.g. Cloud Native & Kubernetes Final Assessment"
              className="mt-1.5 w-full rounded-xl border border-[#E5E7EB] px-3.5 py-2.5 text-sm text-[#171717] outline-none focus:border-[#86198F]"
            />
          </div>

          <div>
            <label className="block text-xs font-bold uppercase tracking-wider text-[#555555]">Course Selection</label>
            <select
              value={form.courseId || ''}
              onChange={(e) => {
                const cid = e.target.value;
                const found = courses?.find((c) => String(c.id) === cid);
                setForm({
                  ...form,
                  courseId: cid,
                  course: found ? found.title : form.course,
                });
              }}
              className="mt-1.5 w-full rounded-xl border border-[#E5E7EB] bg-white px-3.5 py-2.5 text-sm text-[#171717] outline-none focus:border-[#86198F]"
            >
              <option value="">Custom / General Course</option>
              {(courses || []).map((c) => (
                <option key={c.id} value={c.id}>
                  {c.title}
                </option>
              ))}
            </select>
            {!form.courseId && (
              <input
                value={form.course}
                onChange={(e) => setForm({ ...form, course: e.target.value })}
                placeholder="Or enter course title..."
                className="mt-2 w-full rounded-xl border border-[#E5E7EB] px-3.5 py-2 text-xs text-[#171717]"
              />
            )}
          </div>

          <div>
            <label className="block text-xs font-bold uppercase tracking-wider text-[#555555]">Description</label>
            <textarea
              rows={2}
              value={form.description}
              onChange={(e) => setForm({ ...form, description: e.target.value })}
              placeholder="Overview of topics assessed..."
              className="mt-1.5 w-full rounded-xl border border-[#E5E7EB] px-3.5 py-2 text-sm text-[#171717] outline-none focus:border-[#86198F]"
            />
          </div>

          <div>
            <label className="block text-xs font-bold uppercase tracking-wider text-[#555555]">Student Instructions</label>
            <textarea
              rows={2}
              value={form.instructions}
              onChange={(e) => setForm({ ...form, instructions: e.target.value })}
              className="mt-1.5 w-full rounded-xl border border-[#E5E7EB] px-3.5 py-2 text-sm text-[#171717] outline-none focus:border-[#86198F]"
            />
          </div>
        </div>

        <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-6">
          <div>
            <label className="block text-xs font-bold text-[#555555]">Duration (min)</label>
            <input
              type="number"
              min={1}
              value={form.durationMinutes}
              onChange={(e) => setForm({ ...form, durationMinutes: e.target.value })}
              className="mt-1 w-full rounded-xl border border-[#E5E7EB] px-3 py-2 text-sm font-semibold"
            />
          </div>
          <div>
            <label className="block text-xs font-bold text-[#555555]">Passing %</label>
            <input
              type="number"
              min={1}
              max={100}
              value={form.passingPercent}
              onChange={(e) => setForm({ ...form, passingPercent: e.target.value })}
              className="mt-1 w-full rounded-xl border border-[#E5E7EB] px-3 py-2 text-sm font-semibold"
            />
          </div>
          <div>
            <label className="block text-xs font-bold text-[#555555]">Passing Marks</label>
            <input
              type="number"
              min={1}
              placeholder={String(Math.ceil((computedTotalMarks * (Number(form.passingPercent) || 60)) / 100))}
              value={form.passingMarks}
              onChange={(e) => setForm({ ...form, passingMarks: e.target.value })}
              className="mt-1 w-full rounded-xl border border-[#E5E7EB] px-3 py-2 text-sm font-semibold"
            />
          </div>
          <div>
            <label className="block text-xs font-bold text-[#555555]">Max Attempts</label>
            <input
              type="number"
              min={1}
              value={form.maxAttempts}
              onChange={(e) => setForm({ ...form, maxAttempts: e.target.value })}
              className="mt-1 w-full rounded-xl border border-[#E5E7EB] px-3 py-2 text-sm font-semibold"
            />
          </div>
          <div>
            <label className="block text-xs font-bold text-[#555555]">Start Date</label>
            <input
              type="datetime-local"
              value={form.startDate}
              onChange={(e) => setForm({ ...form, startDate: e.target.value })}
              className="mt-1 w-full rounded-xl border border-[#E5E7EB] px-2.5 py-2 text-xs"
            />
          </div>
          <div>
            <label className="block text-xs font-bold text-[#555555]">Due Date</label>
            <input
              type="datetime-local"
              value={form.dueDateTs}
              onChange={(e) => setForm({ ...form, dueDateTs: e.target.value })}
              className="mt-1 w-full rounded-xl border border-[#E5E7EB] px-2.5 py-2 text-xs"
            />
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-6 pt-1 text-xs font-semibold text-[#171717]">
          <label className="flex cursor-pointer items-center gap-2">
            <input
              type="checkbox"
              checked={form.certificateEnabled}
              onChange={(e) => setForm({ ...form, certificateEnabled: e.target.checked })}
              className="h-4 w-4 accent-[#86198F]"
            />
            <Award className="h-4 w-4 text-[#FF6B00]" />
            <span>Issue Verified PDF Certificate upon Passing & Result Publication</span>
          </label>
          <label className="flex cursor-pointer items-center gap-2">
            <input
              type="checkbox"
              checked={form.showExplanations}
              onChange={(e) => setForm({ ...form, showExplanations: e.target.checked })}
              className="h-4 w-4 accent-[#86198F]"
            />
            <span>Reveal Answer Explanations After Result Publication</span>
          </label>
        </div>
      </div>

      {/* Question Builder */}
      <div className="space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="text-base font-extrabold text-[#171717]">
            2. Question Builder ({questions.length} Questions · {computedTotalMarks} Total Marks)
          </h2>
          <div className="flex flex-wrap gap-2">
            {QUESTION_TYPES.map((qt) => (
              <button
                key={qt.value}
                type="button"
                onClick={() => setQuestions((prev) => [...prev, createBlankQuestion(qt.value)])}
                className="inline-flex items-center gap-1 rounded-xl border border-[#E5E7EB] bg-white px-3 py-1.5 text-xs font-bold text-[#171717] hover:border-[#86198F] hover:text-[#86198F]"
              >
                <Plus className="h-3.5 w-3.5" /> {qt.label}
              </button>
            ))}
          </div>
        </div>

        {questions.map((q, idx) => {
          const isObjective = q.questionType === 'MCQ' || q.questionType === 'MULTI_SELECT' || q.questionType === 'TRUE_FALSE';
          return (
            <div key={idx} className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-xs space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#E5E7EB] pb-3">
                <div className="flex items-center gap-3">
                  <span className="flex h-7 w-7 items-center justify-center rounded-lg bg-[#86198F]/10 text-xs font-extrabold text-[#86198F]">
                    Q{idx + 1}
                  </span>
                  <select
                    value={q.questionType}
                    onChange={(e) => handleQuestionTypeChange(idx, e.target.value)}
                    className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-1.5 text-xs font-bold text-[#171717]"
                  >
                    {QUESTION_TYPES.map((qt) => (
                      <option key={qt.value} value={qt.value}>
                        {qt.label}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="flex items-center gap-2">
                  <label className="text-xs font-bold text-[#555555]">Marks:</label>
                  <input
                    type="number"
                    min={1}
                    value={q.marks}
                    onChange={(e) =>
                      setQuestions((prev) => prev.map((item, i) => (i === idx ? { ...item, marks: e.target.value } : item)))
                    }
                    className="w-16 rounded-lg border border-[#E5E7EB] px-2 py-1 text-xs font-bold"
                  />
                  <button
                    type="button"
                    onClick={() => handleMoveQuestion(idx, -1)}
                    disabled={idx === 0}
                    className="rounded-lg border border-[#E5E7EB] p-1.5 text-[#555555] disabled:opacity-30"
                  >
                    <ArrowUp className="h-3.5 w-3.5" />
                  </button>
                  <button
                    type="button"
                    onClick={() => handleMoveQuestion(idx, 1)}
                    disabled={idx === questions.length - 1}
                    className="rounded-lg border border-[#E5E7EB] p-1.5 text-[#555555] disabled:opacity-30"
                  >
                    <ArrowDown className="h-3.5 w-3.5" />
                  </button>
                  <button
                    type="button"
                    disabled={questions.length <= 1}
                    onClick={() => setQuestions((prev) => prev.filter((_, i) => i !== idx))}
                    className="rounded-lg border border-[#E5E7EB] p-1.5 text-red-600 hover:bg-red-50 disabled:opacity-30"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
              </div>

              <div className="space-y-3">
                <textarea
                  rows={2}
                  value={q.question}
                  onChange={(e) =>
                    setQuestions((prev) => prev.map((item, i) => (i === idx ? { ...item, question: e.target.value } : item)))
                  }
                  placeholder="Enter question prompt..."
                  className="w-full rounded-xl border border-[#E5E7EB] px-3.5 py-2.5 text-sm text-[#171717] outline-none focus:border-[#86198F]"
                />

                <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
                  <input
                    value={q.instructions}
                    onChange={(e) =>
                      setQuestions((prev) =>
                        prev.map((item, i) => (i === idx ? { ...item, instructions: e.target.value } : item))
                      )
                    }
                    placeholder="Optional question instructions..."
                    className="rounded-xl border border-[#E5E7EB] px-3.5 py-2 text-xs text-[#171717]"
                  />

                  <div className="flex items-center gap-2">
                    <input
                      value={q.attachmentUrl}
                      onChange={(e) =>
                        setQuestions((prev) =>
                          prev.map((item, i) => (i === idx ? { ...item, attachmentUrl: e.target.value } : item))
                        )
                      }
                      placeholder="Optional attachment URL..."
                      className="flex-1 rounded-xl border border-[#E5E7EB] px-3.5 py-2 text-xs text-[#171717]"
                    />
                    <label className="inline-flex cursor-pointer items-center gap-1 rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 text-xs font-bold text-[#171717] hover:border-[#86198F]">
                      <Paperclip className="h-3.5 w-3.5" />
                      <span>Upload</span>
                      <input
                        type="file"
                        className="hidden"
                        onChange={(e) => handleUploadAttachment(idx, e.target.files?.[0])}
                      />
                    </label>
                  </div>
                </div>

                {isObjective ? (
                  <div className="space-y-2 rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3.5">
                    <div className="flex items-center justify-between">
                      <span className="text-xs font-bold uppercase tracking-wider text-[#555555]">
                        Answer Options ({q.questionType === 'MULTI_SELECT' ? 'Check all correct options' : 'Select single correct option'})
                      </span>
                      {q.questionType !== 'TRUE_FALSE' && (
                        <button
                          type="button"
                          onClick={() =>
                            setQuestions((prev) =>
                              prev.map((item, i) =>
                                i === idx
                                  ? { ...item, options: [...(item.options || []), { optionText: '', isCorrect: false }] }
                                  : item
                              )
                            )
                          }
                          className="text-xs font-bold text-[#86198F] hover:text-[#FF6B00]"
                        >
                          + Add Option
                        </button>
                      )}
                    </div>

                    {(q.options || []).map((opt, optIdx) => (
                      <div key={optIdx} className="flex items-center gap-2.5">
                        <input
                          type={q.questionType === 'MULTI_SELECT' ? 'checkbox' : 'radio'}
                          name={`correct-q-${idx}`}
                          checked={Boolean(opt.isCorrect)}
                          onChange={() =>
                            setQuestions((prev) =>
                              prev.map((item, i) => {
                                if (i !== idx) return item;
                                return {
                                  ...item,
                                  options: item.options.map((o, oi) =>
                                    item.questionType === 'MULTI_SELECT'
                                      ? oi === optIdx
                                        ? { ...o, isCorrect: !o.isCorrect }
                                        : o
                                      : { ...o, isCorrect: oi === optIdx }
                                  ),
                                };
                              })
                            )
                          }
                          className="h-4 w-4 accent-[#86198F]"
                        />
                        <span className="w-6 text-xs font-extrabold text-[#555555]">
                          {String.fromCharCode(65 + optIdx)}
                        </span>
                        <input
                          readOnly={q.questionType === 'TRUE_FALSE'}
                          value={opt.optionText}
                          onChange={(e) =>
                            setQuestions((prev) =>
                              prev.map((item, i) =>
                                i === idx
                                  ? {
                                      ...item,
                                      options: item.options.map((o, oi) =>
                                        oi === optIdx ? { ...o, optionText: e.target.value } : o
                                      ),
                                    }
                                  : item
                              )
                            )
                          }
                          placeholder={`Option ${String.fromCharCode(65 + optIdx)}`}
                          className="flex-1 rounded-lg border border-[#E5E7EB] bg-white px-3 py-1.5 text-xs text-[#171717]"
                        />
                        {q.questionType !== 'TRUE_FALSE' && (q.options?.length || 0) > 2 && (
                          <button
                            type="button"
                            onClick={() =>
                              setQuestions((prev) =>
                                prev.map((item, i) =>
                                  i === idx
                                    ? { ...item, options: item.options.filter((_, oi) => oi !== optIdx) }
                                    : item
                                )
                              )
                            }
                            className="text-xs text-red-500 hover:text-red-700"
                          >
                            <X className="h-4 w-4" />
                          </button>
                        )}
                      </div>
                    ))}
                  </div>
                ) : (
                  <div className="rounded-xl border border-dashed border-[#86198F]/35 bg-[#86198F]/[0.04] px-4 py-3 text-xs font-medium text-[#555555]">
                    <Sparkles className="mr-1.5 inline h-3.5 w-3.5 text-[#86198F]" />
                    <strong>{q.questionType.replace('_', ' ')}</strong> questions are submitted by students and graded manually inside the Teacher Evaluation Center.
                  </div>
                )}

                <input
                  value={q.explanation}
                  onChange={(e) =>
                    setQuestions((prev) =>
                      prev.map((item, i) => (i === idx ? { ...item, explanation: e.target.value } : item))
                    )
                  }
                  placeholder="Optional answer explanation (shown only after results are published)..."
                  className="w-full rounded-xl border border-[#E5E7EB] px-3.5 py-2 text-xs text-[#555555]"
                />
              </div>
            </div>
          );
        })}
      </div>

      {/* Preview Modal */}
      {previewOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4 backdrop-blur-xs">
          <div className="max-h-[85vh] w-full max-w-2xl overflow-y-auto rounded-2xl border border-[#E5E7EB] bg-white p-6 shadow-2xl">
            <div className="flex items-center justify-between border-b border-[#E5E7EB] pb-4">
              <div>
                <h3 className="text-lg font-extrabold text-[#171717]">{form.title || 'Untitled Quiz Preview'}</h3>
                <p className="text-xs text-[#555555]">
                  {form.durationMinutes} min · {computedTotalMarks} marks · Pass {form.passingPercent}%
                </p>
              </div>
              <button type="button" onClick={() => setPreviewOpen(false)} className="rounded-lg p-1 text-[#555555]">
                <X className="h-5 w-5" />
              </button>
            </div>
            <div className="mt-5 space-y-4">
              {questions.map((q, i) => (
                <div key={i} className="rounded-xl border border-[#E5E7EB] p-4">
                  <div className="flex justify-between text-xs font-bold text-[#86198F]">
                    <span>Question {i + 1} · {q.questionType}</span>
                    <span>{q.marks} Marks</span>
                  </div>
                  <p className="mt-2 text-sm font-semibold text-[#171717]">{q.question || '(Empty prompt)'}</p>
                  {q.options?.length > 0 && (
                    <ul className="mt-2 space-y-1 text-xs text-[#555555]">
                      {q.options.map((o, oi) => (
                        <li key={oi} className="flex items-center gap-2">
                          <CheckCircle2 className={`h-3.5 w-3.5 ${o.isCorrect ? 'text-emerald-600' : 'text-slate-300'}`} />
                          <span>{o.optionText || '(Blank option)'}</span>
                        </li>
                      ))}
                    </ul>
                  )}
                </div>
              ))}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
