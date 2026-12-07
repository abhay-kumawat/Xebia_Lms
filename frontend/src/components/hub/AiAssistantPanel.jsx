import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Send, Sparkles, BookOpen, HelpCircle, Lightbulb, MessageSquarePlus, ShieldCheck, ExternalLink
} from 'lucide-react';
import { hubService } from '@/services/hubService';
import { coursePlatformService } from '@/services/coursePlatformService';
import { useToast } from '@/hooks/useToast';
import Button from '@/components/ui/Button';

const MODES = [
  { key: 'DOUBT', label: 'Course Doubt' },
  { key: 'SIMPLE_EXPLANATION', label: 'Simple Explain' },
  { key: 'SUMMARY', label: 'Topic Summary' },
  { key: 'PRACTICE_QUESTIONS', label: 'Practice Quiz' },
  { key: 'STEP_HINTS', label: 'Step Hints' },
  { key: 'SOCRATIC', label: 'Socratic Mode' },
];

export default function AiAssistantPanel() {
  const [state, setState] = useState(null);
  const [courses, setCourses] = useState([]);
  const [activeConvId, setActiveConvId] = useState(null);
  const [selectedCourseId, setSelectedCourseId] = useState('');
  const [topicTitle, setTopicTitle] = useState('');
  const [mode, setMode] = useState('DOUBT');
  const [message, setMessage] = useState('');
  const [sending, setSending] = useState(false);
  const [revealedAnswers, setRevealedAnswers] = useState({});
  const { showToast } = useToast();

  useEffect(() => {
    Promise.all([
      hubService.getAssistantState(),
      coursePlatformService.getStudentCatalog().catch(() => []),
    ])
      .then(([st, cat]) => {
        setState(st);
        setCourses(cat || []);
        if (st?.conversations?.length > 0) {
          setActiveConvId(st.conversations[0].id);
        }
      })
      .catch((err) => showToast(err?.response?.data?.message || 'Failed to load AI Learning Assistant', 'error'));
  }, []);

  const activeConv = state?.conversations?.find((c) => c.id === activeConvId) || null;

  const handleSend = async (e) => {
    e?.preventDefault();
    if (!message.trim()) return;
    setSending(true);
    try {
      const updated = await hubService.sendAssistantMessage({
        conversationId: activeConvId,
        courseId: selectedCourseId ? Number(selectedCourseId) : null,
        topicTitle: topicTitle.trim() || null,
        mode,
        message: message.trim(),
      });
      setMessage('');
      setActiveConvId(updated.id);
      setState((prev) => {
        const others = (prev?.conversations || []).filter((c) => c.id !== updated.id);
        return {
          ...prev,
          remainingDailyQueries: Math.max(0, (prev?.remainingDailyQueries ?? 60) - 1),
          conversations: [updated, ...others],
        };
      });
    } catch (err) {
      showToast(err?.response?.data?.message || 'Unable to generate grounded response', 'error');
    } finally {
      setSending(false);
    }
  };

  if (!state) {
    return (
      <div className="rounded-2xl border border-[#E5E7EB] bg-white p-8 text-center text-xs font-bold text-[#86198F] dark:border-slate-800 dark:bg-slate-900">
        Initializing LMS-grounded AI Learning Assistant...
      </div>
    );
  }

  if (!state.assistantEnabled) {
    return (
      <div className="rounded-2xl border border-amber-200 bg-amber-50 p-8 text-center text-sm font-bold text-amber-800">
        The AI Learning Assistant is currently disabled by your Platform Administrator.
      </div>
    );
  }

  return (
    <div className="grid gap-5 lg:grid-cols-4">
      {/* Left: Conversation History */}
      <div className="rounded-2xl border border-[#E5E7EB] bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <div className="flex items-center justify-between">
          <h3 className="text-xs font-extrabold uppercase tracking-wider text-[#555555]">Study Sessions</h3>
          <button
            type="button"
            onClick={() => setActiveConvId(null)}
            className="inline-flex items-center gap-1 rounded-lg bg-[#86198F] px-2.5 py-1 text-[11px] font-bold text-white hover:bg-[#701478] cursor-pointer"
          >
            <MessageSquarePlus className="h-3.5 w-3.5" /> New
          </button>
        </div>

        <div className="mt-3 space-y-2 max-h-[420px] overflow-y-auto">
          {(state.conversations || []).length === 0 ? (
            <p className="text-xs text-[#555555] py-6 text-center">No study conversations yet.</p>
          ) : (
            state.conversations.map((c) => (
              <button
                key={c.id}
                type="button"
                onClick={() => setActiveConvId(c.id)}
                className={`w-full rounded-xl border p-2.5 text-left transition-colors cursor-pointer ${
                  activeConvId === c.id
                    ? 'border-[#86198F] bg-purple-50 dark:bg-purple-950/40'
                    : 'border-[#E5E7EB] bg-[#F8F9FC] hover:bg-slate-100 dark:border-slate-800 dark:bg-slate-800/50'
                }`}
              >
                <p className="truncate text-xs font-extrabold text-[#171717] dark:text-white">{c.title}</p>
                <p className="mt-0.5 text-[10px] font-semibold text-[#555555]">
                  {c.mode.replace('_', ' ')} {c.courseTitle ? `· ${c.courseTitle}` : ''}
                </p>
              </button>
            ))
          )}
        </div>

        <div className="mt-4 rounded-xl bg-[#F8F9FC] p-3 text-[11px] text-[#555555] dark:bg-slate-800 dark:text-slate-400">
          <div className="flex items-center gap-1.5 font-bold text-[#86198F] dark:text-purple-300">
            <ShieldCheck className="h-3.5 w-3.5" />
            {state.strictLmsGrounding ? 'Approved LMS Grounding Active' : 'Flexible Mode'}
          </div>
          <p className="mt-1">Daily quota remaining: {state.remainingDailyQueries}</p>
        </div>
      </div>

      {/* Right: Grounded Chat & Study Workspace */}
      <div className="flex flex-col rounded-2xl border border-[#E5E7EB] bg-white shadow-sm dark:border-slate-800 dark:bg-slate-900 lg:col-span-3">
        {/* Controls Header */}
        <div className="border-b border-[#E5E7EB] p-4 dark:border-slate-800">
          <div className="flex flex-wrap items-center gap-2">
            {MODES.map((m) => {
              const disabled = m.key === 'SOCRATIC' && !state.socraticModeEnabled;
              return (
                <button
                  key={m.key}
                  type="button"
                  disabled={disabled}
                  onClick={() => setMode(m.key)}
                  className={`rounded-xl px-3 py-1.5 text-xs font-extrabold transition-all cursor-pointer disabled:opacity-40 ${
                    mode === m.key
                      ? 'bg-[#86198F] text-white'
                      : 'bg-[#F8F9FC] text-[#555555] hover:bg-slate-200 dark:bg-slate-800 dark:text-slate-300'
                  }`}
                >
                  {m.label}
                </button>
              );
            })}
          </div>

          <div className="mt-3 grid gap-2 sm:grid-cols-2">
            <select
              value={selectedCourseId}
              onChange={(e) => setSelectedCourseId(e.target.value)}
              className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 text-xs font-semibold text-[#171717] outline-none dark:border-slate-700 dark:bg-slate-800 dark:text-white"
            >
              <option value="">All Accessible LMS Courses</option>
              {courses.map((c) => (
                <option key={c.id} value={c.id}>{c.title}</option>
              ))}
            </select>

            <input
              type="text"
              value={topicTitle}
              onChange={(e) => setTopicTitle(e.target.value)}
              placeholder="Optional concept focus (e.g., OAuth2, Kubernetes Pods)..."
              className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 text-xs text-[#171717] outline-none dark:border-slate-700 dark:bg-slate-800 dark:text-white"
            />
          </div>
        </div>

        {/* Messages Thread */}
        <div className="flex-1 space-y-4 overflow-y-auto p-5 max-h-[430px] min-h-[280px]">
          {!activeConv ? (
            <div className="flex flex-col items-center justify-center py-12 text-center">
              <Sparkles className="h-10 w-10 text-[#FF6B00]" />
              <h4 className="mt-3 font-display text-base font-extrabold text-[#171717] dark:text-white">
                Ask Your Approved LMS Course Companion
              </h4>
              <p className="mt-1 max-w-md text-xs text-[#555555] dark:text-slate-400">
                Responses prioritize verified LMS lessons, modules, resources, and Knowledge Graph concepts — never inventing unverified course facts.
              </p>
              <div className="mt-4 flex flex-wrap justify-center gap-2">
                {[
                  'Summarize the key concepts in my course',
                  'Generate practice questions for revision',
                  'Give me step-by-step hints on this topic',
                ].map((q) => (
                  <button
                    key={q}
                    type="button"
                    onClick={() => setMessage(q)}
                    className="rounded-xl border border-purple-200 bg-purple-50 px-3 py-1.5 text-[11px] font-bold text-[#86198F] hover:bg-purple-100 cursor-pointer"
                  >
                    {q}
                  </button>
                ))}
              </div>
            </div>
          ) : (
            activeConv.messages.map((msg) => (
              <div
                key={msg.id}
                className={`flex flex-col ${msg.sender === 'USER' ? 'items-end' : 'items-start'}`}
              >
                <div
                  className={`max-w-[88%] rounded-2xl px-4 py-3 text-xs leading-relaxed whitespace-pre-line ${
                    msg.sender === 'USER'
                      ? 'bg-[#86198F] text-white font-semibold'
                      : 'border border-[#E5E7EB] bg-[#F8F9FC] text-[#171717] dark:border-slate-700 dark:bg-slate-800 dark:text-slate-100'
                  }`}
                >
                  {msg.content}

                  {/* Citations */}
                  {msg.citations?.length > 0 && (
                    <div className="mt-3 border-t border-slate-200 pt-2 dark:border-slate-700">
                      <p className="text-[10px] font-extrabold uppercase tracking-wider text-[#86198F] dark:text-purple-300">
                        Approved LMS Citations
                      </p>
                      <div className="mt-1.5 flex flex-wrap gap-1.5">
                        {msg.citations.map((cit, i) => (
                          <Link
                            key={i}
                            to={cit.route || '/student/courses'}
                            className="inline-flex items-center gap-1 rounded-lg border border-purple-200 bg-white px-2 py-1 text-[10px] font-bold text-[#86198F] hover:bg-purple-50 dark:border-purple-800 dark:bg-slate-900"
                          >
                            <BookOpen className="h-3 w-3" />
                            {cit.title}
                            <ExternalLink className="h-2.5 w-2.5" />
                          </Link>
                        ))}
                      </div>
                    </div>
                  )}

                  {/* Practice Questions */}
                  {msg.practiceQuestions?.length > 0 && (
                    <div className="mt-3 space-y-2.5">
                      {msg.practiceQuestions.map((pq, qIdx) => {
                        const key = `${msg.id}-${qIdx}`;
                        const shown = revealedAnswers[key];
                        return (
                          <div key={qIdx} className="rounded-xl border border-[#E5E7EB] bg-white p-3 dark:border-slate-700 dark:bg-slate-900">
                            <p className="flex items-start gap-1.5 font-extrabold text-[#171717] dark:text-white">
                              <HelpCircle className="mt-0.5 h-3.5 w-3.5 shrink-0 text-[#FF6B00]" />
                              {pq.question}
                            </p>
                            <ul className="mt-2 space-y-1 pl-5 text-[11px] text-[#555555] dark:text-slate-300 list-disc">
                              {pq.options?.map((opt, oIdx) => <li key={oIdx}>{opt}</li>)}
                            </ul>
                            <div className="mt-2 flex items-center gap-2">
                              <button
                                type="button"
                                onClick={() => setRevealedAnswers((p) => ({ ...p, [key]: !p[key] }))}
                                className="inline-flex items-center gap-1 rounded-lg bg-orange-50 px-2.5 py-1 text-[10px] font-bold text-[#FF6B00] hover:bg-orange-100 cursor-pointer"
                              >
                                <Lightbulb className="h-3 w-3" />
                                {shown ? 'Hide Hint & Answer' : 'Reveal Hint & Answer'}
                              </button>
                            </div>
                            {shown && (
                              <div className="mt-2 rounded-lg bg-emerald-50 p-2 text-[11px] text-emerald-800 dark:bg-emerald-950/40 dark:text-emerald-300">
                                <p><strong>Answer:</strong> {pq.correctOption}</p>
                                <p className="mt-0.5"><strong>Why:</strong> {pq.explanation}</p>
                              </div>
                            )}
                          </div>
                        );
                      })}
                    </div>
                  )}
                </div>
              </div>
            ))
          )}
        </div>

        {/* Input Form */}
        <form onSubmit={handleSend} className="flex items-center gap-2 border-t border-[#E5E7EB] p-3.5 dark:border-slate-800">
          <input
            type="text"
            value={message}
            onChange={(e) => setMessage(e.target.value)}
            placeholder={`Ask in ${MODES.find((m) => m.key === mode)?.label} mode...`}
            className="flex-1 rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3.5 py-2.5 text-xs text-[#171717] outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
          />
          <Button type="submit" disabled={sending || !message.trim()} className="gap-1.5 bg-[#86198F] text-white hover:bg-[#701478]">
            <Send className="h-3.5 w-3.5" />
            {sending ? 'Thinking...' : 'Ask AI'}
          </Button>
        </form>
      </div>
    </div>
  );
}
