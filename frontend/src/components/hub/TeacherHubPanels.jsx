import React, { useEffect, useState } from 'react';
import {
  Network, Sparkles, Upload, Plus, Link2, Trophy, CheckCircle2, Github, ExternalLink
} from 'lucide-react';
import { hubService } from '@/services/hubService';
import { coursePlatformService } from '@/services/coursePlatformService';
import { useToast } from '@/hooks/useToast';
import Button from '@/components/ui/Button';
import KnowledgeGraphMap from '@/components/hub/KnowledgeGraphMap';

export function TeacherKnowledgeAndAiPanel() {
  const [courses, setCourses] = useState([]);
  const [courseId, setCourseId] = useState('');
  const [graph, setGraph] = useState(null);
  const [notesText, setNotesText] = useState('');
  const [file, setFile] = useState(null);
  const [draftResult, setDraftResult] = useState(null);
  const [generating, setGenerating] = useState(false);

  const [newTopic, setNewTopic] = useState({ title: '', skillTag: '', summary: '', prerequisiteTopicId: '' });
  const [edgeForm, setEdgeForm] = useState({ prerequisiteTopicId: '', targetTopicId: '' });
  const { showToast } = useToast();

  useEffect(() => {
    coursePlatformService.listTeacherCourses('ALL')
      .then((list) => {
        setCourses(list || []);
        if (list?.length > 0) setCourseId(String(list[0].id));
      })
      .catch(() => {});
  }, []);

  const loadGraph = (cid) => {
    if (!cid) return;
    hubService.getTeacherCourseKnowledgeGraph(cid)
      .then(setGraph)
      .catch((err) => showToast(err?.response?.data?.message || 'Unable to load course Knowledge Graph', 'error'));
  };

  useEffect(() => {
    if (courseId) loadGraph(courseId);
  }, [courseId]);

  const handleGenerate = async (e) => {
    e.preventDefault();
    if (!courseId) return;
    setGenerating(true);
    try {
      const res = await hubService.generateTeacherContentDrafts({
        courseId: Number(courseId),
        file,
        notesText,
        saveTopicsToGraph: true,
      });
      setDraftResult(res);
      showToast(`Generated ${res.suggestedLessonOutlines?.length || 0} lesson outlines & synced ${res.savedTopicsCount} Knowledge Graph topics!`, 'success');
      loadGraph(courseId);
    } catch (err) {
      showToast(err?.response?.data?.message || 'AI Content generation failed', 'error');
    } finally {
      setGenerating(false);
    }
  };

  const handleCreateTopic = async (e) => {
    e.preventDefault();
    if (!courseId || !newTopic.title.trim()) return;
    try {
      await hubService.createKnowledgeTopic({
        courseId: Number(courseId),
        title: newTopic.title.trim(),
        skillTag: newTopic.skillTag.trim() || null,
        summary: newTopic.summary.trim() || null,
        prerequisiteTopicId: newTopic.prerequisiteTopicId ? Number(newTopic.prerequisiteTopicId) : null,
      });
      setNewTopic({ title: '', skillTag: '', summary: '', prerequisiteTopicId: '' });
      showToast('Knowledge topic node added!', 'success');
      loadGraph(courseId);
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to add topic', 'error');
    }
  };

  const handleLinkEdge = async (e) => {
    e.preventDefault();
    if (!edgeForm.prerequisiteTopicId || !edgeForm.targetTopicId) return;
    try {
      await hubService.createKnowledgeEdge({
        prerequisiteTopicId: Number(edgeForm.prerequisiteTopicId),
        targetTopicId: Number(edgeForm.targetTopicId),
        relationType: 'PREREQUISITE',
      });
      setEdgeForm({ prerequisiteTopicId: '', targetTopicId: '' });
      showToast('Prerequisite relationship linked!', 'success');
      loadGraph(courseId);
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to link topics', 'error');
    }
  };

  return (
    <div className="space-y-6">
      {/* Course Selector */}
      <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[#E5E7EB] bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <div className="flex items-center gap-2">
          <Network className="h-4 w-4 text-[#86198F]" />
          <h2 className="font-display text-base font-extrabold text-[#171717] dark:text-white">
            Course Knowledge Graph &amp; AI Material Studio
          </h2>
        </div>

        <select
          value={courseId}
          onChange={(e) => setCourseId(e.target.value)}
          className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3.5 py-2 text-xs font-bold outline-none dark:border-slate-700 dark:bg-slate-800"
        >
          {courses.length === 0 ? (
            <option value="">No courses found — create a course first</option>
          ) : (
            courses.map((c) => <option key={c.id} value={c.id}>{c.title} ({c.courseStatus})</option>)
          )}
        </select>
      </div>

      {/* Upload Material for AI-Assisted Content Creation */}
      <div className="grid gap-6 lg:grid-cols-2">
        <form onSubmit={handleGenerate} className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900 space-y-3.5">
          <div className="flex items-center gap-2">
            <Sparkles className="h-4 w-4 text-[#FF6B00]" />
            <h3 className="font-display text-sm font-extrabold">Upload Course Material for AI Content Creation</h3>
          </div>
          <p className="text-xs text-[#555555] dark:text-slate-400">
            Upload PDF, DOCX, TXT, or Markdown lecture notes (max 15 MB) to extract lesson outlines, Knowledge Graph concepts, and draft practice MCQs.
          </p>

          <label className="flex items-center justify-between rounded-xl border border-dashed border-[#86198F]/40 bg-purple-50/40 px-4 py-3 text-xs font-bold text-[#86198F] cursor-pointer dark:bg-purple-950/20">
            <span className="inline-flex items-center gap-2">
              <Upload className="h-4 w-4" />
              {file ? file.name : 'Choose PDF / DOCX / TXT / MD File (optional)'}
            </span>
            <input type="file" accept=".pdf,.doc,.docx,.txt,.md,.csv" onChange={(e) => setFile(e.target.files?.[0] || null)} className="hidden" />
          </label>

          <textarea
            rows={4}
            value={notesText}
            onChange={(e) => setNotesText(e.target.value)}
            placeholder="Or paste syllabus bullets / key architectural notes here..."
            className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 text-xs outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800"
          />

          <Button type="submit" disabled={generating || !courseId} className="gap-1.5 bg-[#86198F] text-white hover:bg-[#701478]">
            <Sparkles className="h-3.5 w-3.5" />
            {generating ? 'Analyzing Material...' : 'Generate Outlines, Topics & Practice Drafts'}
          </Button>
        </form>

        {/* Add Custom Topic + Link Prerequisite Edge */}
        <div className="space-y-4">
          <form onSubmit={handleCreateTopic} className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900 space-y-2.5 text-xs">
            <h3 className="font-display text-sm font-extrabold flex items-center gap-1.5">
              <Plus className="h-4 w-4 text-[#86198F]" /> Add Knowledge Graph Node
            </h3>
            <div className="grid gap-2 sm:grid-cols-2">
              <input
                type="text"
                required
                value={newTopic.title}
                onChange={(e) => setNewTopic({ ...newTopic, title: e.target.value })}
                placeholder="Concept title (e.g., JWT Validation)"
                className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none dark:border-slate-700 dark:bg-slate-800"
              />
              <input
                type="text"
                value={newTopic.skillTag}
                onChange={(e) => setNewTopic({ ...newTopic, skillTag: e.target.value })}
                placeholder="Skill tag (e.g., OAuth2)"
                className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none dark:border-slate-700 dark:bg-slate-800"
              />
            </div>
            <select
              value={newTopic.prerequisiteTopicId}
              onChange={(e) => setNewTopic({ ...newTopic, prerequisiteTopicId: e.target.value })}
              className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none dark:border-slate-700 dark:bg-slate-800"
            >
              <option value="">Optional Prerequisite Topic...</option>
              {(graph?.nodes || []).map((n) => <option key={n.id} value={n.id}>{n.title}</option>)}
            </select>
            <Button type="submit" size="sm" className="bg-[#FF6B00] text-white hover:bg-[#e55f00]">Add Topic Node</Button>
          </form>

          <form onSubmit={handleLinkEdge} className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900 space-y-2.5 text-xs">
            <h3 className="font-display text-sm font-extrabold flex items-center gap-1.5">
              <Link2 className="h-4 w-4 text-[#86198F]" /> Link Prerequisite Dependency
            </h3>
            <div className="grid gap-2 sm:grid-cols-2">
              <select
                value={edgeForm.prerequisiteTopicId}
                onChange={(e) => setEdgeForm({ ...edgeForm, prerequisiteTopicId: e.target.value })}
                className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none dark:border-slate-700 dark:bg-slate-800"
              >
                <option value="">Prerequisite Topic...</option>
                {(graph?.nodes || []).map((n) => <option key={n.id} value={n.id}>{n.title}</option>)}
              </select>
              <select
                value={edgeForm.targetTopicId}
                onChange={(e) => setEdgeForm({ ...edgeForm, targetTopicId: e.target.value })}
                className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none dark:border-slate-700 dark:bg-slate-800"
              >
                <option value="">Unlocks Target Topic...</option>
                {(graph?.nodes || []).map((n) => <option key={n.id} value={n.id}>{n.title}</option>)}
              </select>
            </div>
            <Button type="submit" size="sm" variant="outline" className="border-[#86198F] text-[#86198F]">Link Dependency Edge</Button>
          </form>
        </div>
      </div>

      {/* Generated Draft Output */}
      {draftResult && (
        <div className="rounded-2xl border border-purple-200 bg-white p-5 shadow-sm dark:border-purple-900 dark:bg-slate-900 space-y-3 text-xs">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h3 className="font-display text-sm font-extrabold text-[#86198F]">
              AI Draft Results from {draftResult.sourceFileName} ({draftResult.extractedWordCount} words analyzed)
            </h3>
            <span className="rounded-full bg-emerald-100 px-2.5 py-0.5 text-[10px] font-extrabold text-emerald-700">
              {draftResult.savedTopicsCount} Topics Added to Knowledge Graph
            </span>
          </div>
          <div className="grid gap-4 md:grid-cols-2">
            <div className="rounded-xl bg-[#F8F9FC] p-3.5 dark:bg-slate-800">
              <p className="font-extrabold">Suggested Lesson Outlines</p>
              <ul className="mt-2 space-y-1 text-[11px] text-[#555555] dark:text-slate-300">
                {draftResult.suggestedLessonOutlines.map((l, i) => <li key={i}>• {l}</li>)}
              </ul>
            </div>
            <div className="rounded-xl bg-[#F8F9FC] p-3.5 dark:bg-slate-800">
              <p className="font-extrabold">Draft Practice Questions</p>
              <ul className="mt-2 space-y-2 text-[11px] text-[#555555] dark:text-slate-300">
                {draftResult.suggestedPracticeQuestions.map((q, i) => (
                  <li key={i}>
                    <strong>Q{i + 1}:</strong> {q.question}
                    <br /><span className="text-emerald-700">Answer: {q.correctOption}</span>
                  </li>
                ))}
              </ul>
            </div>
          </div>
        </div>
      )}

      {/* Course Knowledge Map Preview */}
      {graph && <KnowledgeGraphMap graph={graph} readOnly />}
    </div>
  );
}

export function TeacherChallengeManagerPanel() {
  const [challenges, setChallenges] = useState([]);
  const [submissions, setSubmissions] = useState([]);
  const [courses, setCourses] = useState([]);
  const [form, setForm] = useState({
    title: '',
    category: 'Backend Architecture',
    difficulty: 'INTERMEDIATE',
    description: '',
    instructions: '',
    courseId: '',
    skillTags: 'Java,Spring Boot,REST API',
    maxScore: 100,
    deadline: '',
  });
  const [evalModal, setEvalModal] = useState(null);
  const [evalForm, setEvalForm] = useState({ score: 90, status: 'GRADED', teacherFeedback: '' });
  const { showToast } = useToast();

  const load = async () => {
    try {
      const [ch, subs, cs] = await Promise.all([
        hubService.listTeacherChallenges(),
        hubService.listTeacherChallengeSubmissions(),
        coursePlatformService.listTeacherCourses('ALL').catch(() => []),
      ]);
      setChallenges(ch);
      setSubmissions(subs);
      setCourses(cs || []);
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to load challenges', 'error');
    }
  };

  useEffect(() => { load(); }, []);

  const handleCreateChallenge = async (e) => {
    e.preventDefault();
    try {
      await hubService.createChallenge({
        ...form,
        courseId: form.courseId ? Number(form.courseId) : null,
        maxScore: Number(form.maxScore) || 100,
        deadline: form.deadline ? `${form.deadline}T23:59:00` : null,
        status: 'OPEN',
      });
      showToast('Project Challenge published to Student Challenge Arena!', 'success');
      setForm({
        title: '',
        category: 'Backend Architecture',
        difficulty: 'INTERMEDIATE',
        description: '',
        instructions: '',
        courseId: '',
        skillTags: 'Java,Spring Boot,REST API',
        maxScore: 100,
        deadline: '',
      });
      load();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Challenge creation failed', 'error');
    }
  };

  const handleEvaluate = async (e) => {
    e.preventDefault();
    if (!evalModal) return;
    try {
      await hubService.evaluateChallengeSubmission(evalModal.id, {
        score: Number(evalForm.score),
        status: evalForm.status,
        teacherFeedback: evalForm.teacherFeedback,
      });
      showToast('Submission evaluated and student notified!', 'success');
      setEvalModal(null);
      load();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Evaluation failed', 'error');
    }
  };

  return (
    <div className="space-y-6">
      <div className="grid gap-6 lg:grid-cols-2">
        {/* Create Challenge */}
        <form onSubmit={handleCreateChallenge} className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900 space-y-3 text-xs">
          <div className="flex items-center gap-2">
            <Trophy className="h-4 w-4 text-[#FF6B00]" />
            <h3 className="font-display text-base font-extrabold">Publish Real-World Project Challenge</h3>
          </div>

          <input
            type="text"
            required
            value={form.title}
            onChange={(e) => setForm({ ...form, title: e.target.value })}
            placeholder="Challenge Title (e.g., Resilient Event-Driven Order API)"
            className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none dark:border-slate-700 dark:bg-slate-800"
          />

          <div className="grid gap-2 sm:grid-cols-3">
            <input
              type="text"
              required
              value={form.category}
              onChange={(e) => setForm({ ...form, category: e.target.value })}
              placeholder="Category"
              className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none dark:border-slate-700 dark:bg-slate-800"
            />
            <select
              value={form.difficulty}
              onChange={(e) => setForm({ ...form, difficulty: e.target.value })}
              className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none dark:border-slate-700 dark:bg-slate-800"
            >
              <option value="BEGINNER">Beginner</option>
              <option value="INTERMEDIATE">Intermediate</option>
              <option value="ADVANCED">Advanced</option>
              <option value="EXPERT">Expert</option>
            </select>
            <input
              type="number"
              min="10"
              max="500"
              value={form.maxScore}
              onChange={(e) => setForm({ ...form, maxScore: e.target.value })}
              placeholder="Max Score"
              className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none dark:border-slate-700 dark:bg-slate-800"
            />
          </div>

          <div className="grid gap-2 sm:grid-cols-2">
            <input
              type="text"
              value={form.skillTags}
              onChange={(e) => setForm({ ...form, skillTags: e.target.value })}
              placeholder="Skills comma-separated (Java, Docker...)"
              className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none dark:border-slate-700 dark:bg-slate-800"
            />
            <input
              type="date"
              value={form.deadline}
              onChange={(e) => setForm({ ...form, deadline: e.target.value })}
              className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none dark:border-slate-700 dark:bg-slate-800"
            />
          </div>

          <select
            value={form.courseId}
            onChange={(e) => setForm({ ...form, courseId: e.target.value })}
            className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none dark:border-slate-700 dark:bg-slate-800"
          >
            <option value="">Optional Linked Course...</option>
            {courses.map((c) => <option key={c.id} value={c.id}>{c.title}</option>)}
          </select>

          <textarea
            rows={2}
            required
            value={form.description}
            onChange={(e) => setForm({ ...form, description: e.target.value })}
            placeholder="Challenge scenario & real-world engineering problem..."
            className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none dark:border-slate-700 dark:bg-slate-800"
          />

          <textarea
            rows={2}
            value={form.instructions}
            onChange={(e) => setForm({ ...form, instructions: e.target.value })}
            placeholder="Deliverables checklist (GitHub repo, README, automated tests)..."
            className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none dark:border-slate-700 dark:bg-slate-800"
          />

          <Button type="submit" className="bg-[#86198F] text-white hover:bg-[#701478]">
            Create &amp; Publish Challenge
          </Button>
        </form>

        {/* Active Challenges List */}
        <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <h3 className="font-display text-base font-extrabold">Your Published Challenges ({challenges.length})</h3>
          <div className="mt-4 space-y-2.5 max-h-[420px] overflow-y-auto">
            {challenges.length === 0 ? (
              <p className="text-xs text-[#555555]">No challenges created yet.</p>
            ) : (
              challenges.map((ch) => (
                <div key={ch.id} className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3.5 text-xs dark:border-slate-800 dark:bg-slate-800/40">
                  <div className="flex justify-between font-extrabold">
                    <span>{ch.title}</span>
                    <span className="text-[#86198F]">{ch.status} · {ch.maxScore} pts</span>
                  </div>
                  <p className="mt-0.5 text-[11px] text-[#555555]">
                    {ch.category} · {ch.difficulty} · {ch.registrationsCount} registered · {ch.submissionsCount} submitted
                  </p>
                </div>
              ))
            )}
          </div>
        </div>
      </div>

      {/* Submissions Evaluation Table */}
      <div className="overflow-hidden rounded-2xl border border-[#E5E7EB] bg-white shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <div className="border-b border-[#E5E7EB] px-6 py-4 dark:border-slate-800">
          <h3 className="font-display text-base font-extrabold">Student Project Submissions Queue ({submissions.length})</h3>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-[#F8F9FC] text-[11px] font-extrabold uppercase text-[#555555] dark:bg-slate-800">
              <tr>
                <th className="px-6 py-3">Student</th>
                <th className="px-4 py-3">Challenge</th>
                <th className="px-4 py-3">Repository &amp; Docs</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">Score</th>
                <th className="px-4 py-3 text-right">Evaluate</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E5E7EB] dark:divide-slate-800">
              {submissions.length === 0 ? (
                <tr><td colSpan={6} className="px-6 py-8 text-center text-[#555555]">No project submissions received yet.</td></tr>
              ) : (
                submissions.map((sub) => (
                  <tr key={sub.id} className="hover:bg-[#F8F9FC]/60 dark:hover:bg-slate-800/40">
                    <td className="px-6 py-3.5">
                      <p className="font-extrabold">{sub.studentName}</p>
                      <p className="text-[11px] text-[#555555]">{sub.studentEmail}</p>
                    </td>
                    <td className="px-4 py-3.5 font-bold">{sub.challengeTitle}</td>
                    <td className="px-4 py-3.5">
                      <a href={sub.githubRepoUrl} target="_blank" rel="noreferrer" className="inline-flex items-center gap-1 font-bold text-[#86198F] hover:underline">
                        <Github className="h-3.5 w-3.5" /> Repo <ExternalLink className="h-2.5 w-2.5" />
                      </a>
                      {sub.documentationFileName && (
                        <p className="text-[10px] text-[#555555]">Doc: {sub.documentationFileName}</p>
                      )}
                    </td>
                    <td className="px-4 py-3.5 font-bold">{sub.status}</td>
                    <td className="px-4 py-3.5 font-extrabold text-[#86198F]">
                      {sub.score != null ? `${sub.score} / ${sub.maxScore}` : 'Pending'}
                    </td>
                    <td className="px-4 py-3.5 text-right">
                      <Button
                        size="sm"
                        onClick={() => {
                          setEvalModal(sub);
                          setEvalForm({
                            score: sub.score ?? Math.round((sub.maxScore || 100) * 0.85),
                            status: 'GRADED',
                            teacherFeedback: sub.teacherFeedback || '',
                          });
                        }}
                        className="bg-[#86198F] text-white"
                      >
                        <CheckCircle2 className="mr-1 h-3.5 w-3.5" /> Grade
                      </Button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {evalModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-sm">
          <form onSubmit={handleEvaluate} className="w-full max-w-md rounded-2xl border border-[#E5E7EB] bg-white p-6 shadow-2xl dark:border-slate-800 dark:bg-slate-900 space-y-3 text-xs">
            <h3 className="font-display text-base font-extrabold">
              Grade {evalModal.studentName} — {evalModal.challengeTitle}
            </h3>
            <div>
              <label className="font-bold">Score (max {evalModal.maxScore})</label>
              <input
                type="number"
                min="0"
                max={evalModal.maxScore}
                required
                value={evalForm.score}
                onChange={(e) => setEvalForm({ ...evalForm, score: e.target.value })}
                className="mt-1 w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none dark:border-slate-700 dark:bg-slate-800"
              />
            </div>
            <div>
              <label className="font-bold">Evaluation Status</label>
              <select
                value={evalForm.status}
                onChange={(e) => setEvalForm({ ...evalForm, status: e.target.value })}
                className="mt-1 w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none dark:border-slate-700 dark:bg-slate-800"
              >
                <option value="GRADED">Graded (Approved &amp; Awarded)</option>
                <option value="CHANGES_REQUESTED">Changes Requested</option>
                <option value="UNDER_REVIEW">Under Review</option>
              </select>
            </div>
            <div>
              <label className="font-bold">Instructor Feedback</label>
              <textarea
                rows={3}
                value={evalForm.teacherFeedback}
                onChange={(e) => setEvalForm({ ...evalForm, teacherFeedback: e.target.value })}
                placeholder="Code quality, tests, architecture highlights..."
                className="mt-1 w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none dark:border-slate-700 dark:bg-slate-800"
              />
            </div>
            <div className="flex justify-end gap-2 pt-2">
              <Button type="button" variant="outline" onClick={() => setEvalModal(null)}>Cancel</Button>
              <Button type="submit" className="bg-[#86198F] text-white">Save Evaluation</Button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
