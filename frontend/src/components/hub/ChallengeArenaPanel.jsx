import React, { useEffect, useMemo, useState } from 'react';
import {
  Trophy, Code2, Upload, ExternalLink, CheckCircle2, Clock, Github, Sparkles, Filter
} from 'lucide-react';
import { hubService } from '@/services/hubService';
import { useToast } from '@/hooks/useToast';
import Button from '@/components/ui/Button';

const DIFF_STYLE = {
  BEGINNER: 'bg-emerald-100 text-emerald-700 border-emerald-200',
  INTERMEDIATE: 'bg-blue-100 text-blue-700 border-blue-200',
  ADVANCED: 'bg-orange-100 text-[#FF6B00] border-orange-200',
  EXPERT: 'bg-purple-100 text-[#86198F] border-purple-200',
};

export default function ChallengeArenaPanel() {
  const [challenges, setChallenges] = useState([]);
  const [leaderboard, setLeaderboard] = useState([]);
  const [loading, setLoading] = useState(true);
  const [categoryFilter, setCategoryFilter] = useState('');
  const [difficultyFilter, setDifficultyFilter] = useState('');
  const [activeSubmitChallenge, setActiveSubmitChallenge] = useState(null);
  const [form, setForm] = useState({
    githubRepoUrl: '',
    liveDemoUrl: '',
    documentationUrl: '',
    documentationFileName: '',
    documentationStorageKey: '',
    summaryNotes: '',
  });
  const [uploadingDoc, setUploadingDoc] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const { showToast } = useToast();

  const load = async () => {
    setLoading(true);
    try {
      const [ch, lb] = await Promise.all([
        hubService.listStudentChallenges(),
        hubService.getStudentChallengeLeaderboard(),
      ]);
      setChallenges(ch || []);
      setLeaderboard(lb || []);
    } catch (err) {
      showToast(err?.response?.data?.message || 'Unable to load Challenge Arena', 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, []);

  const categories = useMemo(
    () => Array.from(new Set(challenges.map((c) => c.category).filter(Boolean))),
    [challenges]
  );

  const filtered = useMemo(() => {
    return challenges.filter(
      (c) =>
        (!categoryFilter || c.category === categoryFilter) &&
        (!difficultyFilter || c.difficulty === difficultyFilter)
    );
  }, [challenges, categoryFilter, difficultyFilter]);

  const handleRegister = async (challengeId) => {
    try {
      await hubService.registerChallenge(challengeId);
      showToast('Registered for challenge! Build & submit your project anytime before the deadline.', 'success');
      load();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Registration failed', 'error');
    }
  };

  const openSubmitModal = (ch) => {
    setActiveSubmitChallenge(ch);
    setForm({
      githubRepoUrl: ch.mySubmission?.githubRepoUrl || '',
      liveDemoUrl: ch.mySubmission?.liveDemoUrl || '',
      documentationUrl: ch.mySubmission?.documentationUrl || '',
      documentationFileName: ch.mySubmission?.documentationFileName || '',
      documentationStorageKey: '',
      summaryNotes: ch.mySubmission?.summaryNotes || '',
    });
  };

  const handleDocUpload = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploadingDoc(true);
    try {
      const uploaded = await hubService.uploadChallengeDoc(file);
      setForm((prev) => ({
        ...prev,
        documentationUrl: uploaded.url,
        documentationFileName: uploaded.name,
        documentationStorageKey: uploaded.storageKey || '',
      }));
      showToast(`Uploaded ${uploaded.name}`, 'success');
    } catch (err) {
      showToast(err?.response?.data?.message || 'Documentation upload failed', 'error');
    } finally {
      setUploadingDoc(false);
    }
  };

  const handleSubmitProject = async (e) => {
    e.preventDefault();
    if (!activeSubmitChallenge) return;
    setSubmitting(true);
    try {
      await hubService.submitChallenge(activeSubmitChallenge.id, form);
      showToast('Project submitted for teacher evaluation!', 'success');
      setActiveSubmitChallenge(null);
      load();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Submission failed', 'error');
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) {
    return (
      <div className="rounded-2xl border border-[#E5E7EB] bg-white p-8 text-center text-xs font-bold text-[#86198F]">
        Loading Real-World Project Challenges & Leaderboard...
      </div>
    );
  }

  return (
    <div className="space-y-6">
      {/* Filters */}
      <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[#E5E7EB] bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <div className="flex items-center gap-2">
          <Sparkles className="h-4 w-4 text-[#FF6B00]" />
          <span className="font-display text-sm font-extrabold text-[#171717] dark:text-white">
            Explore Project Challenges ({filtered.length})
          </span>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <Filter className="h-3.5 w-3.5 text-[#555555]" />
          <select
            value={categoryFilter}
            onChange={(e) => setCategoryFilter(e.target.value)}
            className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-1.5 text-xs font-bold outline-none dark:border-slate-700 dark:bg-slate-800 dark:text-white"
          >
            <option value="">All Categories</option>
            {categories.map((cat) => <option key={cat} value={cat}>{cat}</option>)}
          </select>
          <select
            value={difficultyFilter}
            onChange={(e) => setDifficultyFilter(e.target.value)}
            className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-1.5 text-xs font-bold outline-none dark:border-slate-700 dark:bg-slate-800 dark:text-white"
          >
            <option value="">All Difficulty Levels</option>
            <option value="BEGINNER">Beginner</option>
            <option value="INTERMEDIATE">Intermediate</option>
            <option value="ADVANCED">Advanced</option>
            <option value="EXPERT">Expert</option>
          </select>
        </div>
      </div>

      {/* Main Grid: Challenges + Leaderboard */}
      <div className="grid gap-6 lg:grid-cols-3">
        <div className="space-y-4 lg:col-span-2">
          {filtered.length === 0 ? (
            <div className="rounded-2xl border border-dashed border-[#E5E7EB] bg-white p-10 text-center dark:border-slate-800 dark:bg-slate-900">
              <Code2 className="mx-auto h-10 w-10 text-[#86198F]" />
              <p className="mt-3 text-sm font-extrabold text-[#171717] dark:text-white">
                No Challenges Matching Filters
              </p>
              <p className="mt-1 text-xs text-[#555555] dark:text-slate-400">
                Instructors can publish hands-on GitHub challenges inside the Teacher Intelligence Hub.
              </p>
            </div>
          ) : (
            filtered.map((ch) => (
              <div key={ch.id} className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
                <div className="flex flex-wrap items-start justify-between gap-2">
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <span className={`rounded-full border px-2.5 py-0.5 text-[10px] font-extrabold ${DIFF_STYLE[ch.difficulty] || DIFF_STYLE.INTERMEDIATE}`}>
                        {ch.difficulty}
                      </span>
                      <span className="rounded-full bg-[#F8F9FC] px-2.5 py-0.5 text-[10px] font-bold text-[#555555] dark:bg-slate-800 dark:text-slate-300">
                        {ch.category}
                      </span>
                      {ch.deadline && (
                        <span className="inline-flex items-center gap-1 text-[10px] font-semibold text-[#555555]">
                          <Clock className="h-3 w-3 text-[#FF6B00]" />
                          Due {new Date(ch.deadline).toLocaleDateString()}
                        </span>
                      )}
                    </div>
                    <h3 className="mt-2 font-display text-base font-extrabold text-[#171717] dark:text-white">
                      {ch.title}
                    </h3>
                  </div>

                  <span className="rounded-xl bg-purple-50 px-3 py-1 text-xs font-extrabold text-[#86198F] dark:bg-purple-950/40 dark:text-purple-300">
                    Max {ch.maxScore} pts
                  </span>
                </div>

                <p className="mt-2 text-xs text-[#555555] dark:text-slate-400">{ch.description}</p>
                <div className="mt-3 rounded-xl bg-[#F8F9FC] p-3 text-xs text-[#171717] dark:bg-slate-800 dark:text-slate-200">
                  <span className="font-extrabold text-[#86198F] dark:text-purple-300">Instructions: </span>
                  {ch.instructions}
                </div>

                <div className="mt-3 flex flex-wrap gap-1.5">
                  {(ch.skillTags || []).map((t) => (
                    <span key={t} className="rounded-lg border border-[#E5E7EB] px-2 py-0.5 text-[10px] font-bold text-[#555555] dark:border-slate-700 dark:text-slate-300">
                      {t}
                    </span>
                  ))}
                </div>

                {/* Submission status or feedback */}
                {ch.mySubmission && (
                  <div className="mt-4 rounded-xl border border-emerald-200 bg-emerald-50/70 p-3 text-xs dark:border-emerald-900 dark:bg-emerald-950/30">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <span className="inline-flex items-center gap-1.5 font-extrabold text-emerald-700 dark:text-emerald-300">
                        <CheckCircle2 className="h-3.5 w-3.5" />
                        Submission Status: {ch.mySubmission.status}
                      </span>
                      {ch.mySubmission.score != null && (
                        <span className="font-extrabold text-[#86198F]">
                          Score: {ch.mySubmission.score} / {ch.maxScore}
                        </span>
                      )}
                    </div>
                    <a
                      href={ch.mySubmission.githubRepoUrl}
                      target="_blank"
                      rel="noreferrer"
                      className="mt-1 inline-flex items-center gap-1 text-[11px] font-bold text-[#86198F] underline"
                    >
                      <Github className="h-3 w-3" />
                      {ch.mySubmission.githubRepoUrl}
                      <ExternalLink className="h-2.5 w-2.5" />
                    </a>
                    {ch.mySubmission.teacherFeedback && (
                      <p className="mt-1 text-[11px] text-[#171717] dark:text-slate-200">
                        <strong>Feedback:</strong> {ch.mySubmission.teacherFeedback}
                      </p>
                    )}
                  </div>
                )}

                <div className="mt-4 flex flex-wrap items-center justify-between gap-3 border-t border-[#E5E7EB] pt-3 dark:border-slate-800">
                  <span className="text-[11px] font-semibold text-[#555555]">
                    {ch.registrationsCount} registered · {ch.submissionsCount} submissions · By {ch.createdByName || 'Instructor'}
                  </span>

                  <div className="flex items-center gap-2">
                    {!ch.registeredByMe && ch.status === 'OPEN' && (
                      <Button
                        size="sm"
                        variant="outline"
                        onClick={() => handleRegister(ch.id)}
                        className="border-[#86198F] text-[#86198F]"
                      >
                        Register
                      </Button>
                    )}
                    <Button
                      size="sm"
                      onClick={() => openSubmitModal(ch)}
                      className="bg-[#86198F] text-white hover:bg-[#701478]"
                    >
                      {ch.mySubmission ? 'Update Submission' : 'Submit Project'}
                    </Button>
                  </div>
                </div>
              </div>
            ))
          )}
        </div>

        {/* Right: Challenge Leaderboard */}
        <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900 h-fit">
          <div className="flex items-center gap-2">
            <Trophy className="h-5 w-5 text-[#FF6B00]" />
            <h3 className="font-display text-base font-extrabold text-[#171717] dark:text-white">
              Challenge Leaderboard
            </h3>
          </div>
          <p className="mt-1 text-xs text-[#555555] dark:text-slate-400">
            Ranked strictly by verified instructor-graded challenge scores.
          </p>

          {leaderboard.length === 0 ? (
            <div className="py-10 text-center text-xs font-semibold text-[#555555]">
              No graded challenge submissions yet.
            </div>
          ) : (
            <div className="mt-4 space-y-2.5">
              {leaderboard.map((row) => (
                <div
                  key={row.studentId}
                  className="flex items-center justify-between rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3 dark:border-slate-800 dark:bg-slate-800/50"
                >
                  <div className="flex items-center gap-3 min-w-0">
                    <span className={`flex h-7 w-7 shrink-0 items-center justify-center rounded-full text-xs font-extrabold ${
                      row.rank === 1 ? 'bg-[#FF6B00] text-white' : row.rank === 2 ? 'bg-[#86198F] text-white' : 'bg-slate-200 text-[#171717]'
                    }`}>
                      #{row.rank}
                    </span>
                    <div className="min-w-0">
                      <p className="truncate text-xs font-extrabold text-[#171717] dark:text-white">{row.studentName}</p>
                      <p className="text-[10px] text-[#555555]">{row.challengesCompleted} project(s) · {row.averageScorePercent}% avg</p>
                    </div>
                  </div>
                  <span className="font-display text-sm font-extrabold text-[#86198F]">{row.totalScore} pts</span>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* Submit Project Modal */}
      {activeSubmitChallenge && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-sm">
          <div className="w-full max-w-lg rounded-2xl border border-[#E5E7EB] bg-white p-6 shadow-2xl dark:border-slate-800 dark:bg-slate-900">
            <h3 className="font-display text-lg font-extrabold text-[#171717] dark:text-white">
              Submit Project: {activeSubmitChallenge.title}
            </h3>
            <form onSubmit={handleSubmitProject} className="mt-4 space-y-3.5 text-xs">
              <div>
                <label className="font-bold text-[#171717] dark:text-slate-200">GitHub Repository URL *</label>
                <input
                  type="url"
                  required
                  value={form.githubRepoUrl}
                  onChange={(e) => setForm({ ...form, githubRepoUrl: e.target.value })}
                  placeholder="https://github.com/username/project-repo"
                  className="mt-1 w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800"
                />
              </div>

              <div>
                <label className="font-bold text-[#171717] dark:text-slate-200">Live Demo URL (optional)</label>
                <input
                  type="url"
                  value={form.liveDemoUrl}
                  onChange={(e) => setForm({ ...form, liveDemoUrl: e.target.value })}
                  placeholder="https://demo.vercel.app"
                  className="mt-1 w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800"
                />
              </div>

              <div>
                <label className="font-bold text-[#171717] dark:text-slate-200">Upload Project Documentation (PDF/DOCX/MD/ZIP)</label>
                <div className="mt-1 flex items-center gap-2">
                  <label className="inline-flex items-center gap-1.5 rounded-xl border border-[#86198F] px-3 py-2 font-bold text-[#86198F] cursor-pointer hover:bg-purple-50">
                    <Upload className="h-3.5 w-3.5" />
                    {uploadingDoc ? 'Uploading...' : 'Choose File'}
                    <input type="file" accept=".pdf,.doc,.docx,.txt,.md,.zip" onChange={handleDocUpload} className="hidden" />
                  </label>
                  {form.documentationFileName && (
                    <span className="truncate text-[11px] font-semibold text-emerald-700">
                      {form.documentationFileName}
                    </span>
                  )}
                </div>
              </div>

              <div>
                <label className="font-bold text-[#171717] dark:text-slate-200">Implementation Notes</label>
                <textarea
                  rows={3}
                  value={form.summaryNotes}
                  onChange={(e) => setForm({ ...form, summaryNotes: e.target.value })}
                  placeholder="Describe architecture choices, test results, and key learnings..."
                  className="mt-1 w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800"
                />
              </div>

              <div className="flex justify-end gap-2 pt-2">
                <Button type="button" variant="outline" onClick={() => setActiveSubmitChallenge(null)}>Cancel</Button>
                <Button type="submit" disabled={submitting} className="bg-[#86198F] text-white hover:bg-[#701478]">
                  {submitting ? 'Submitting...' : 'Submit Project'}
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
