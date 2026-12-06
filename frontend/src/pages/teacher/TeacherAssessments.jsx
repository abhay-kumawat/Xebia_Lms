import React, { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Plus,
  Search,
  Edit3,
  Copy,
  Trash2,
  Send,
  Users,
  ClipboardCheck,
  Clock,
  Award,
  FileSpreadsheet,
  RefreshCw,
  CheckCircle2,
  X,
} from 'lucide-react';
import PageHeader from '@/components/layout/PageHeader';
import { assessmentPlatformService } from '@/services/assessmentPlatformService';
import { useToast } from '@/hooks/useToast';
import { useCatalog } from '@/hooks/useCatalog';

const QUIZ_STATUS_BADGE = {
  DRAFT: 'bg-slate-100 text-slate-700 border-slate-200',
  PUBLISHED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  ACTIVE: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  SCHEDULED: 'bg-amber-50 text-amber-700 border-amber-200',
  CLOSED: 'bg-red-50 text-red-700 border-red-200',
  COMPLETED: 'bg-purple-50 text-[#86198F] border-[#86198F]/20',
};

export default function TeacherAssessments() {
  const navigate = useNavigate();
  const { showToast } = useToast();
  const { courses } = useCatalog();

  const [tab, setTab] = useState('quizzes'); // 'quizzes' | 'assignments' | 'groups'
  const [loading, setLoading] = useState(true);
  const [quizzes, setQuizzes] = useState([]);
  const [assignments, setAssignments] = useState([]);
  const [groups, setGroups] = useState([]);
  const [students, setStudents] = useState([]);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('');

  // Assign Modal
  const [assignQuiz, setAssignQuiz] = useState(null);
  const [assignForm, setAssignForm] = useState({
    assignmentType: 'COURSE',
    courseId: '',
    studentIds: [],
    groupId: '',
    dueDate: '',
    notes: '',
  });
  const [assigning, setAssigning] = useState(false);

  // Create Group Modal
  const [groupModalOpen, setGroupModalOpen] = useState(false);
  const [groupForm, setGroupForm] = useState({ name: '', description: '', studentIds: [] });
  const [creatingGroup, setCreatingGroup] = useState(false);

  const loadAll = useCallback(async () => {
    setLoading(true);
    try {
      const [qList, aList, gList, sList] = await Promise.all([
        assessmentPlatformService.teacherListQuizzes(),
        assessmentPlatformService.teacherListAssignments(),
        assessmentPlatformService.teacherListGroups(),
        assessmentPlatformService.teacherListStudents(),
      ]);
      setQuizzes(qList || []);
      setAssignments(aList || []);
      setGroups(gList || []);
      setStudents(sList || []);
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to load teacher assessments', 'error');
    } finally {
      setLoading(false);
    }
  }, [showToast]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const filteredQuizzes = quizzes.filter((q) => {
    const qText = `${q.title || ''} ${q.course || ''}`.toLowerCase();
    const matchesSearch = !search.trim() || qText.includes(search.trim().toLowerCase());
    const eff = q.effectiveStatus || q.status;
    const matchesStatus = !statusFilter || eff === statusFilter || q.status === statusFilter;
    return matchesSearch && matchesStatus;
  });

  const handlePublish = async (quiz) => {
    try {
      await assessmentPlatformService.teacherPublishQuiz(quiz.id);
      showToast(`"${quiz.title}" published successfully`, 'success');
      await loadAll();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to publish quiz', 'error');
    }
  };

  const handleDuplicate = async (quiz) => {
    try {
      await assessmentPlatformService.teacherDuplicateQuiz(quiz.id);
      showToast(`Duplicated "${quiz.title}" as draft`, 'success');
      await loadAll();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to duplicate quiz', 'error');
    }
  };

  const handleDelete = async (quiz) => {
    try {
      await assessmentPlatformService.teacherDeleteQuiz(quiz.id);
      showToast(`Deleted "${quiz.title}"`, 'info');
      await loadAll();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Only unpublished draft quizzes can be deleted', 'error');
    }
  };

  const handleOpenAssign = (quiz) => {
    setAssignQuiz(quiz);
    setAssignForm({
      assignmentType: 'COURSE',
      courseId: quiz.courseId ? String(quiz.courseId) : '',
      studentIds: [],
      groupId: groups[0]?.id ? String(groups[0].id) : '',
      dueDate: quiz.dueDateTs ? quiz.dueDateTs.slice(0, 16) : '',
      notes: '',
    });
  };

  const handleAssignSubmit = async (e) => {
    e.preventDefault();
    if (!assignQuiz) return;
    setAssigning(true);
    try {
      const payload = {
        assignmentType: assignForm.assignmentType,
        courseId: assignForm.courseId ? Number(assignForm.courseId) : null,
        studentIds: assignForm.studentIds,
        groupId: assignForm.groupId ? Number(assignForm.groupId) : null,
        dueDate: assignForm.dueDate ? `${assignForm.dueDate}:00` : null,
        notes: assignForm.notes,
      };
      const res = await assessmentPlatformService.teacherAssignQuiz(assignQuiz.id, payload);
      showToast(`Assigned to ${res.totalTargetedStudents} student(s) and sent notifications!`, 'success');
      setAssignQuiz(null);
      await loadAll();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to assign quiz', 'error');
    } finally {
      setAssigning(false);
    }
  };

  const handleCreateGroup = async (e) => {
    e.preventDefault();
    if (!groupForm.name.trim()) return;
    setCreatingGroup(true);
    try {
      await assessmentPlatformService.teacherCreateGroup(groupForm);
      showToast(`Group "${groupForm.name}" created`, 'success');
      setGroupModalOpen(false);
      setGroupForm({ name: '', description: '', studentIds: [] });
      await loadAll();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to create group', 'error');
    } finally {
      setCreatingGroup(false);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Quiz Management & Assignments"
        description="Author multi-format quizzes, assign to courses or student cohorts, monitor submissions, and launch evaluations."
        action={
          <div className="flex flex-wrap items-center gap-2.5">
            <button
              type="button"
              onClick={() => navigate('/teacher/evaluations')}
              className="inline-flex items-center gap-1.5 rounded-xl border border-[#86198F]/30 bg-[#86198F]/10 px-4 py-2.5 text-xs font-bold text-[#86198F] hover:bg-[#86198F]/15"
            >
              <ClipboardCheck className="h-4 w-4" /> Evaluation Center
            </button>
            <button
              type="button"
              onClick={() => navigate('/teacher/import-quiz')}
              className="inline-flex items-center gap-1.5 rounded-xl border border-[#E5E7EB] bg-white px-3.5 py-2.5 text-xs font-bold text-[#171717] hover:border-[#86198F]/40"
            >
              <FileSpreadsheet className="h-4 w-4 text-[#01AC9F]" /> Import Excel
            </button>
            <button
              type="button"
              onClick={() => navigate('/teacher/create-quiz')}
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#FF6B00] px-4 py-2.5 text-xs font-bold text-white shadow-sm hover:bg-[#E65D00]"
            >
              <Plus className="h-4 w-4" /> Create New Quiz
            </button>
          </div>
        }
      />

      {/* Tabs */}
      <div className="rounded-2xl border border-[#E5E7EB] bg-white shadow-card">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#E5E7EB] px-6 py-4">
          <div className="flex flex-wrap gap-2">
            {[
              { id: 'quizzes', label: `Quizzes (${quizzes.length})` },
              { id: 'assignments', label: `Assigned Cohorts (${assignments.length})` },
              { id: 'groups', label: `Student Groups (${groups.length})` },
            ].map((t) => (
              <button
                key={t.id}
                type="button"
                onClick={() => setTab(t.id)}
                className={`rounded-xl px-4 py-2 text-xs font-bold transition-all ${
                  tab === t.id ? 'bg-[#86198F] text-white shadow-xs' : 'bg-[#F8F9FC] text-[#555555] hover:text-[#171717]'
                }`}
              >
                {t.label}
              </button>
            ))}
          </div>

          <button
            type="button"
            onClick={loadAll}
            className="inline-flex items-center gap-1.5 rounded-xl border border-[#E5E7EB] px-3 py-1.5 text-xs font-bold text-[#555555] hover:text-[#171717]"
          >
            <RefreshCw className="h-3.5 w-3.5" /> Refresh
          </button>
        </div>

        {tab === 'quizzes' && (
          <div className="p-6 space-y-5">
            <div className="flex flex-col gap-3 sm:flex-row">
              <div className="relative flex-1">
                <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#555555]" />
                <input
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                  placeholder="Search quizzes by title or course..."
                  className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] py-2.5 pl-10 pr-4 text-sm outline-none focus:border-[#86198F] focus:bg-white"
                />
              </div>
              <select
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value)}
                className="rounded-xl border border-[#E5E7EB] bg-white px-3.5 py-2.5 text-sm font-semibold text-[#171717]"
              >
                <option value="">All Statuses</option>
                <option value="DRAFT">Draft</option>
                <option value="PUBLISHED">Published</option>
                <option value="ACTIVE">Active</option>
                <option value="SCHEDULED">Scheduled</option>
                <option value="CLOSED">Closed</option>
              </select>
            </div>

            {loading ? (
              <div className="py-12 text-center text-sm text-[#555555]">Loading quizzes...</div>
            ) : filteredQuizzes.length === 0 ? (
              <div className="rounded-2xl border border-dashed border-[#E5E7EB] py-12 text-center">
                <p className="text-sm font-semibold text-[#555555]">No quizzes found. Create your first assessment to get started.</p>
              </div>
            ) : (
              <div className="grid grid-cols-1 gap-4 md:grid-cols-2 xl:grid-cols-3">
                {filteredQuizzes.map((q) => {
                  const effStatus = q.effectiveStatus || q.status || 'PUBLISHED';
                  const isDraft = q.status === 'DRAFT';
                  return (
                    <div
                      key={q.id}
                      className="flex flex-col justify-between rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-xs transition-all hover:border-[#86198F]/35 hover:shadow-md"
                    >
                      <div className="space-y-3">
                        <div className="flex items-start justify-between gap-2">
                          <span className={`rounded-lg border px-2.5 py-0.5 text-[11px] font-bold ${QUIZ_STATUS_BADGE[effStatus] || QUIZ_STATUS_BADGE.PUBLISHED}`}>
                            {effStatus}
                          </span>
                          {q.certificateEnabled && (
                            <span className="inline-flex items-center gap-1 rounded-lg bg-[#FF6B00]/10 px-2 py-0.5 text-[10px] font-bold text-[#E65D00]">
                              <Award className="h-3 w-3" /> Certificate
                            </span>
                          )}
                        </div>

                        <div>
                          <h3 className="text-base font-extrabold text-[#171717] line-clamp-2">{q.title}</h3>
                          <p className="mt-0.5 text-xs font-medium text-[#555555]">{q.course || 'General Course'}</p>
                        </div>

                        <div className="grid grid-cols-2 gap-2 rounded-xl bg-[#F8F9FC] p-3 text-xs text-[#555555]">
                          <span><strong className="text-[#171717]">{q.questionsCount}</strong> Questions</span>
                          <span><strong className="text-[#171717]">{q.totalMarks}</strong> Marks</span>
                          <span className="flex items-center gap-1"><Clock className="h-3 w-3" /> {q.durationMinutes} min</span>
                          <span>Pass: <strong className="text-[#171717]">{q.passingMarks}</strong> ({q.passingPercent}%)</span>
                          <span>Assigned: <strong className="text-[#86198F]">{q.assignedStudentsCount ?? 0}</strong></span>
                          <span>Submissions: <strong className="text-[#01AC9F]">{q.submissionsCount ?? 0}</strong></span>
                        </div>
                      </div>

                      <div className="mt-4 flex flex-wrap items-center justify-between gap-2 border-t border-[#E5E7EB] pt-3">
                        <div className="flex items-center gap-1.5">
                          <button
                            type="button"
                            title="Edit Quiz"
                            onClick={() => navigate(`/teacher/quiz/${q.id}/edit`)}
                            className="rounded-lg border border-[#E5E7EB] p-1.5 text-[#555555] hover:border-[#86198F] hover:text-[#86198F]"
                          >
                            <Edit3 className="h-3.5 w-3.5" />
                          </button>
                          <button
                            type="button"
                            title="Duplicate Quiz"
                            onClick={() => handleDuplicate(q)}
                            className="rounded-lg border border-[#E5E7EB] p-1.5 text-[#555555] hover:border-[#86198F] hover:text-[#86198F]"
                          >
                            <Copy className="h-3.5 w-3.5" />
                          </button>
                          {isDraft && (
                            <button
                              type="button"
                              title="Delete Draft"
                              onClick={() => handleDelete(q)}
                              className="rounded-lg border border-[#E5E7EB] p-1.5 text-red-600 hover:bg-red-50"
                            >
                              <Trash2 className="h-3.5 w-3.5" />
                            </button>
                          )}
                        </div>

                        <div className="flex items-center gap-2">
                          {isDraft ? (
                            <button
                              type="button"
                              onClick={() => handlePublish(q)}
                              className="inline-flex items-center gap-1 rounded-xl bg-[#86198F] px-3 py-1.5 text-xs font-bold text-white hover:bg-[#701a75]"
                            >
                              <CheckCircle2 className="h-3.5 w-3.5" /> Publish
                            </button>
                          ) : (
                            <button
                              type="button"
                              onClick={() => handleOpenAssign(q)}
                              className="inline-flex items-center gap-1 rounded-xl bg-[#FF6B00] px-3 py-1.5 text-xs font-bold text-white hover:bg-[#E65D00]"
                            >
                              <Send className="h-3.5 w-3.5" /> Assign
                            </button>
                          )}
                        </div>
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        )}

        {tab === 'assignments' && (
          <div className="p-6 overflow-x-auto">
            <table className="w-full min-w-[780px] border-collapse text-left text-sm">
              <thead className="bg-[#F8F9FC] text-xs font-bold uppercase tracking-wider text-[#555555]">
                <tr>
                  <th className="px-4 py-3">Quiz</th>
                  <th className="px-4 py-3">Target Type</th>
                  <th className="px-4 py-3">Course / Group</th>
                  <th className="px-4 py-3">Students</th>
                  <th className="px-4 py-3">Assigned Date</th>
                  <th className="px-4 py-3">Deadline</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#E5E7EB]">
                {assignments.length === 0 ? (
                  <tr><td colSpan={6} className="px-4 py-10 text-center text-sm text-[#555555]">No quiz assignments recorded yet.</td></tr>
                ) : (
                  assignments.map((a) => (
                    <tr key={a.id} className="hover:bg-[#F8F9FC]/60">
                      <td className="px-4 py-3 font-bold text-[#171717]">{a.quizTitle}</td>
                      <td className="px-4 py-3 text-xs font-bold text-[#86198F]">{a.assignmentType}</td>
                      <td className="px-4 py-3 text-xs text-[#555555]">{a.targetGroupName || a.courseName || 'Selected Cohort'}</td>
                      <td className="px-4 py-3 text-xs font-bold">{a.studentsCount}</td>
                      <td className="px-4 py-3 text-xs text-[#555555]">{a.assignedAt ? new Date(a.assignedAt).toLocaleString() : '—'}</td>
                      <td className="px-4 py-3 text-xs text-[#555555]">{a.dueDate ? new Date(a.dueDate).toLocaleString() : 'No hard cutoff'}</td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        )}

        {tab === 'groups' && (
          <div className="p-6 space-y-4">
            <div className="flex items-center justify-between">
              <p className="text-sm text-[#555555]">Organize students into reusable cohorts for targeted quiz assignment.</p>
              <button
                type="button"
                onClick={() => setGroupModalOpen(true)}
                className="inline-flex items-center gap-1.5 rounded-xl bg-[#86198F] px-4 py-2 text-xs font-bold text-white hover:bg-[#701a75]"
              >
                <Users className="h-3.5 w-3.5" /> New Student Group
              </button>
            </div>
            <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
              {groups.map((g) => (
                <div key={g.id} className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-4">
                  <h4 className="font-bold text-[#171717]">{g.name}</h4>
                  <p className="mt-1 text-xs text-[#555555]">{g.description || 'Student cohort group'}</p>
                  <p className="mt-3 text-xs font-extrabold text-[#86198F]">{g.memberCount} Members</p>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>

      {/* Assign Quiz Modal */}
      {assignQuiz && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4 backdrop-blur-xs">
          <div className="w-full max-w-lg rounded-2xl border border-[#E5E7EB] bg-white p-6 shadow-2xl">
            <div className="flex items-center justify-between border-b border-[#E5E7EB] pb-4">
              <div>
                <h3 className="text-lg font-extrabold text-[#171717]">Assign Quiz</h3>
                <p className="text-xs text-[#555555]">{assignQuiz.title}</p>
              </div>
              <button type="button" onClick={() => setAssignQuiz(null)}><X className="h-5 w-5 text-[#555555]" /></button>
            </div>

            <form onSubmit={handleAssignSubmit} className="mt-5 space-y-4">
              <div>
                <label className="block text-xs font-bold uppercase text-[#555555]">Assign To</label>
                <select
                  value={assignForm.assignmentType}
                  onChange={(e) => setAssignForm({ ...assignForm, assignmentType: e.target.value })}
                  className="mt-1.5 w-full rounded-xl border border-[#E5E7EB] bg-white px-3.5 py-2.5 text-sm font-semibold text-[#171717]"
                >
                  <option value="COURSE">Entire Course (All Active Students)</option>
                  <option value="STUDENTS">Selected Students</option>
                  <option value="GROUP">Selected Student Group</option>
                </select>
              </div>

              {assignForm.assignmentType === 'COURSE' && (
                <div>
                  <label className="block text-xs font-bold uppercase text-[#555555]">Course</label>
                  <select
                    value={assignForm.courseId}
                    onChange={(e) => setAssignForm({ ...assignForm, courseId: e.target.value })}
                    className="mt-1.5 w-full rounded-xl border border-[#E5E7EB] bg-white px-3.5 py-2.5 text-sm font-medium text-[#171717]"
                  >
                    <option value="">All Enrolled Students</option>
                    {(courses || []).map((c) => <option key={c.id} value={c.id}>{c.title}</option>)}
                  </select>
                </div>
              )}

              {assignForm.assignmentType === 'STUDENTS' && (
                <div>
                  <label className="block text-xs font-bold uppercase text-[#555555]">Select Students ({assignForm.studentIds.length} chosen)</label>
                  <div className="mt-1.5 max-h-44 overflow-y-auto rounded-xl border border-[#E5E7EB] p-2 space-y-1">
                    {students.map((st) => (
                      <label key={st.id} className="flex cursor-pointer items-center gap-2 rounded-lg px-2 py-1.5 text-xs hover:bg-[#F8F9FC]">
                        <input
                          type="checkbox"
                          checked={assignForm.studentIds.includes(st.id)}
                          onChange={(e) =>
                            setAssignForm((prev) => ({
                              ...prev,
                              studentIds: e.target.checked
                                ? [...prev.studentIds, st.id]
                                : prev.studentIds.filter((id) => id !== st.id),
                            }))
                          }
                          className="accent-[#86198F]"
                        />
                        <span className="font-semibold text-[#171717]">{st.fullName}</span>
                        <span className="text-[#555555]">({st.email})</span>
                      </label>
                    ))}
                  </div>
                </div>
              )}

              {assignForm.assignmentType === 'GROUP' && (
                <div>
                  <label className="block text-xs font-bold uppercase text-[#555555]">Select Student Group</label>
                  <select
                    value={assignForm.groupId}
                    onChange={(e) => setAssignForm({ ...assignForm, groupId: e.target.value })}
                    className="mt-1.5 w-full rounded-xl border border-[#E5E7EB] bg-white px-3.5 py-2.5 text-sm font-medium text-[#171717]"
                  >
                    {groups.length === 0 && <option value="">No groups created yet</option>}
                    {groups.map((g) => <option key={g.id} value={g.id}>{g.name} ({g.memberCount} students)</option>)}
                  </select>
                </div>
              )}

              <div>
                <label className="block text-xs font-bold uppercase text-[#555555]">Submission Deadline</label>
                <input
                  type="datetime-local"
                  value={assignForm.dueDate}
                  onChange={(e) => setAssignForm({ ...assignForm, dueDate: e.target.value })}
                  className="mt-1.5 w-full rounded-xl border border-[#E5E7EB] bg-white px-3.5 py-2 text-sm text-[#171717]"
                />
              </div>

              <div className="flex justify-end gap-2.5 pt-2">
                <button type="button" onClick={() => setAssignQuiz(null)} className="rounded-xl border border-[#E5E7EB] px-4 py-2 text-xs font-bold text-[#555555]">Cancel</button>
                <button type="submit" disabled={assigning} className="rounded-xl bg-[#FF6B00] px-5 py-2 text-xs font-bold text-white hover:bg-[#E65D00] disabled:opacity-50">
                  {assigning ? 'Assigning...' : 'Assign & Notify Students'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Create Group Modal */}
      {groupModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4 backdrop-blur-xs">
          <div className="w-full max-w-md rounded-2xl border border-[#E5E7EB] bg-white p-6 shadow-2xl">
            <div className="flex items-center justify-between border-b border-[#E5E7EB] pb-4">
              <h3 className="text-lg font-extrabold text-[#171717]">Create Student Group</h3>
              <button type="button" onClick={() => setGroupModalOpen(false)}><X className="h-5 w-5 text-[#555555]" /></button>
            </div>
            <form onSubmit={handleCreateGroup} className="mt-4 space-y-4">
              <div>
                <label className="block text-xs font-bold uppercase text-[#555555]">Group Name</label>
                <input
                  required
                  value={groupForm.name}
                  onChange={(e) => setGroupForm({ ...groupForm, name: e.target.value })}
                  placeholder="e.g. Spring 2026 Java Cohort"
                  className="mt-1 w-full rounded-xl border border-[#E5E7EB] px-3.5 py-2 text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-bold uppercase text-[#555555]">Members ({groupForm.studentIds.length})</label>
                <div className="mt-1 max-h-40 overflow-y-auto rounded-xl border border-[#E5E7EB] p-2 space-y-1">
                  {students.map((st) => (
                    <label key={st.id} className="flex cursor-pointer items-center gap-2 px-2 py-1 text-xs">
                      <input
                        type="checkbox"
                        checked={groupForm.studentIds.includes(st.id)}
                        onChange={(e) =>
                          setGroupForm((prev) => ({
                            ...prev,
                            studentIds: e.target.checked
                              ? [...prev.studentIds, st.id]
                              : prev.studentIds.filter((id) => id !== st.id),
                          }))
                        }
                        className="accent-[#86198F]"
                      />
                      <span className="font-semibold">{st.fullName}</span>
                      <span className="text-[#555555]">({st.email})</span>
                    </label>
                  ))}
                </div>
              </div>
              <div className="flex justify-end gap-2 pt-2">
                <button type="button" onClick={() => setGroupModalOpen(false)} className="rounded-xl border border-[#E5E7EB] px-4 py-2 text-xs font-bold">Cancel</button>
                <button type="submit" disabled={creatingGroup} className="rounded-xl bg-[#86198F] px-5 py-2 text-xs font-bold text-white">
                  {creatingGroup ? 'Creating...' : 'Create Group'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
