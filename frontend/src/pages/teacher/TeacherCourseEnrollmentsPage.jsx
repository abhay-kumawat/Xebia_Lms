import React, { useEffect, useMemo, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  ArrowLeft, UserPlus, Mail, Check, X, Trash2, Users, Search, Award, CheckCircle2
} from 'lucide-react';
import { coursePlatformService } from '@/services/coursePlatformService';
import { useToast } from '@/hooks/useToast';
import Button from '@/components/ui/Button';

export default function TeacherCourseEnrollmentsPage() {
  const { courseId } = useParams();
  const { showToast } = useToast();

  const [course, setCourse] = useState(null);
  const [enrollments, setEnrollments] = useState([]);
  const [directory, setDirectory] = useState([]);
  const [selectedStudentIds, setSelectedStudentIds] = useState([]);
  const [inviteEmails, setInviteEmails] = useState('');
  const [inviteMsg, setInviteMsg] = useState('');
  const [studentSearch, setStudentSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);

  const loadAll = async () => {
    setLoading(true);
    try {
      const [detail, enr, students] = await Promise.all([
        coursePlatformService.getTeacherCourseDetail(courseId),
        coursePlatformService.listCourseEnrollments(courseId),
        coursePlatformService.listStudentDirectory(),
      ]);
      setCourse(detail?.summary || null);
      setEnrollments(Array.isArray(enr) ? enr : []);
      setDirectory(Array.isArray(students) ? students : []);
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to load enrollments', 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAll();
  }, [courseId]);

  const activeStudentIds = useMemo(() => {
    const s = new Set();
    enrollments.forEach((e) => {
      if (e.enrollmentStatus === 'ENROLLED' || e.enrollmentStatus === 'COMPLETED') {
        s.add(e.studentId);
      }
    });
    return s;
  }, [enrollments]);

  const filteredDirectory = useMemo(() => {
    const q = studentSearch.trim().toLowerCase();
    return directory.filter(
      (s) =>
        !activeStudentIds.has(s.id) &&
        (!q || s.fullName?.toLowerCase().includes(q) || s.email?.toLowerCase().includes(q))
    );
  }, [directory, activeStudentIds, studentSearch]);

  const handleEnrollSelected = async () => {
    if (selectedStudentIds.length === 0) return;
    setSubmitting(true);
    try {
      const updated = await coursePlatformService.enrollSelectedStudents(courseId, selectedStudentIds);
      setEnrollments(updated);
      setSelectedStudentIds([]);
      showToast('Selected students enrolled', 'success');
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to enroll students', 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handleInviteEmails = async (e) => {
    e.preventDefault();
    const list = inviteEmails
      .split(/[\s,;]+/)
      .map((s) => s.trim())
      .filter(Boolean);
    if (list.length === 0) {
      showToast('Enter at least one student email', 'error');
      return;
    }
    setSubmitting(true);
    try {
      const updated = await coursePlatformService.inviteStudentsByEmail(courseId, list, inviteMsg);
      setEnrollments(updated);
      setInviteEmails('');
      setInviteMsg('');
      showToast(`Enrolled / invited ${list.length} email(s)`, 'success');
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to invite students', 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDecision = async (enrollmentId, approve) => {
    try {
      await coursePlatformService.decideEnrollmentRequest(
        courseId,
        enrollmentId,
        approve,
        approve ? '' : 'Declined by instructor'
      );
      showToast(approve ? 'Enrollment approved' : 'Request rejected', 'success');
      loadAll();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to process request', 'error');
    }
  };

  const handleRemove = async (enrollmentId) => {
    if (!window.confirm('Remove this student from the course?')) return;
    try {
      await coursePlatformService.removeEnrollment(courseId, enrollmentId);
      showToast('Student enrollment removed', 'success');
      loadAll();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to remove enrollment', 'error');
    }
  };

  const pendingRequests = enrollments.filter((e) => e.enrollmentStatus === 'PENDING');

  return (
    <div className="min-h-screen bg-[#F8F9FC] p-6 lg:p-8 text-[#171717] dark:bg-slate-950 dark:text-slate-100">
      <div className="flex flex-col gap-3 md:flex-row md:items-center md:justify-between">
        <div>
          <Link to="/teacher/courses" className="inline-flex items-center gap-1.5 text-xs font-bold text-[#86198F] hover:underline">
            <ArrowLeft className="h-3.5 w-3.5" />
            Back to My Courses
          </Link>
          <h1 className="mt-2 font-display text-2xl font-extrabold text-[#171717] dark:text-white">
            Enrollment Management — {course?.title || 'Course'}
          </h1>
          <p className="mt-1 text-sm text-[#555555] dark:text-slate-400">
            Enroll registered students, invite learners by email, approve requests, and track progress.
          </p>
        </div>

        <Link to={`/teacher/courses/${courseId}/builder`}>
          <Button variant="secondary">Open Course Builder</Button>
        </Link>
      </div>

      {/* Add & Invite Cards */}
      <div className="mt-6 grid gap-6 lg:grid-cols-2">
        <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <h2 className="flex items-center gap-2 font-display text-base font-extrabold text-[#171717] dark:text-white">
            <UserPlus className="h-4 w-4 text-[#86198F]" />
            Enroll Selected Students
          </h2>
          <div className="relative mt-3">
            <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#555555]" />
            <input
              type="text"
              value={studentSearch}
              onChange={(e) => setStudentSearch(e.target.value)}
              placeholder="Search students by name or email..."
              className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] py-2 pl-9 pr-3 text-xs font-semibold outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
            />
          </div>
          <div className="mt-3 max-h-48 overflow-y-auto divide-y divide-[#E5E7EB] rounded-xl border border-[#E5E7EB] dark:divide-slate-800 dark:border-slate-700">
            {filteredDirectory.length === 0 ? (
              <p className="p-4 text-center text-xs text-[#555555]">No un-enrolled students match.</p>
            ) : (
              filteredDirectory.map((s) => {
                const checked = selectedStudentIds.includes(s.id);
                return (
                  <label
                    key={s.id}
                    className="flex cursor-pointer items-center justify-between px-3 py-2 text-xs hover:bg-[#F8F9FC] dark:hover:bg-slate-800"
                  >
                    <div>
                      <span className="font-bold text-[#171717] dark:text-white">{s.fullName}</span>
                      <span className="ml-2 text-[#555555] dark:text-slate-400">{s.email}</span>
                    </div>
                    <input
                      type="checkbox"
                      checked={checked}
                      onChange={() =>
                        setSelectedStudentIds((prev) =>
                          checked ? prev.filter((id) => id !== s.id) : [...prev, s.id]
                        )
                      }
                      className="h-4 w-4 accent-[#86198F]"
                    />
                  </label>
                );
              })
            )}
          </div>
          <Button
            onClick={handleEnrollSelected}
            disabled={submitting || selectedStudentIds.length === 0}
            className="mt-3 w-full bg-[#86198F] text-white hover:bg-[#701478]"
          >
            Enroll {selectedStudentIds.length} Selected Student(s)
          </Button>
        </div>

        <form
          onSubmit={handleInviteEmails}
          className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900"
        >
          <h2 className="flex items-center gap-2 font-display text-base font-extrabold text-[#171717] dark:text-white">
            <Mail className="h-4 w-4 text-[#FF6B00]" />
            Invite Students by Email
          </h2>
          <p className="mt-1 text-xs text-[#555555] dark:text-slate-400">
            Enter comma- or newline-separated emails to grant direct enrollment access.
          </p>
          <textarea
            rows={4}
            value={inviteEmails}
            onChange={(e) => setInviteEmails(e.target.value)}
            placeholder="student1@xebia.com, student2@gmail.com"
            className="mt-3 w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3 text-xs font-medium outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
          />
          <input
            type="text"
            value={inviteMsg}
            onChange={(e) => setInviteMsg(e.target.value)}
            placeholder="Optional welcome note..."
            className="mt-2.5 w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 text-xs font-medium outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
          />
          <Button
            type="submit"
            disabled={submitting}
            className="mt-3 w-full bg-[#FF6B00] text-white hover:bg-[#e55f00]"
          >
            Send Invites & Enroll
          </Button>
        </form>
      </div>

      {/* Pending Requests */}
      {pendingRequests.length > 0 && (
        <div className="mt-6 rounded-2xl border border-amber-200 bg-amber-50/60 p-5 dark:border-amber-900/40 dark:bg-amber-950/20">
          <h2 className="font-display text-base font-extrabold text-amber-900 dark:text-amber-300">
            Pending Enrollment Requests ({pendingRequests.length})
          </h2>
          <div className="mt-3 space-y-2.5">
            {pendingRequests.map((req) => (
              <div
                key={req.id}
                className="flex flex-col gap-3 rounded-xl border border-amber-200 bg-white p-3.5 sm:flex-row sm:items-center sm:justify-between dark:border-slate-800 dark:bg-slate-900"
              >
                <div>
                  <p className="text-sm font-bold text-[#171717] dark:text-white">
                    {req.studentName} <span className="text-xs font-normal text-[#555555]">({req.studentEmail})</span>
                  </p>
                  {req.requestMessage && (
                    <p className="mt-0.5 text-xs text-[#555555] dark:text-slate-400">"{req.requestMessage}"</p>
                  )}
                </div>
                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    onClick={() => handleDecision(req.id, true)}
                    className="inline-flex items-center gap-1 rounded-xl bg-emerald-600 px-3 py-1.5 text-xs font-bold text-white hover:bg-emerald-700"
                  >
                    <Check className="h-3.5 w-3.5" />
                    Approve
                  </button>
                  <button
                    type="button"
                    onClick={() => handleDecision(req.id, false)}
                    className="inline-flex items-center gap-1 rounded-xl bg-red-600 px-3 py-1.5 text-xs font-bold text-white hover:bg-red-700"
                  >
                    <X className="h-3.5 w-3.5" />
                    Reject
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Enrolled Roster Table */}
      <div className="mt-6 overflow-hidden rounded-2xl border border-[#E5E7EB] bg-white shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <div className="flex items-center justify-between border-b border-[#E5E7EB] px-6 py-4 dark:border-slate-800">
          <h2 className="flex items-center gap-2 font-display text-base font-extrabold text-[#171717] dark:text-white">
            <Users className="h-4 w-4 text-[#86198F]" />
            Course Roster ({enrollments.length})
          </h2>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-[#F8F9FC] text-[11px] font-extrabold uppercase tracking-wider text-[#555555] dark:bg-slate-800 dark:text-slate-300">
              <tr>
                <th className="px-6 py-3.5">Student</th>
                <th className="px-4 py-3.5">Status</th>
                <th className="px-4 py-3.5">Source</th>
                <th className="px-4 py-3.5">Progress</th>
                <th className="px-4 py-3.5">Certificate</th>
                <th className="px-4 py-3.5 text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E5E7EB] dark:divide-slate-800">
              {loading ? (
                <tr><td colSpan={6} className="px-6 py-8 text-center">Loading roster...</td></tr>
              ) : enrollments.length === 0 ? (
                <tr><td colSpan={6} className="px-6 py-8 text-center text-[#555555]">No students enrolled yet.</td></tr>
              ) : (
                enrollments.map((e) => (
                  <tr key={e.id} className="hover:bg-[#F8F9FC]/70 dark:hover:bg-slate-800/40">
                    <td className="px-6 py-4">
                      <p className="font-bold text-[#171717] dark:text-white">{e.studentName}</p>
                      <p className="text-[11px] text-[#555555] dark:text-slate-400">{e.studentEmail}</p>
                    </td>
                    <td className="px-4 py-4">
                      <span className={`rounded-full px-2.5 py-0.5 text-[10px] font-extrabold uppercase ${
                        e.enrollmentStatus === 'COMPLETED' ? 'bg-emerald-100 text-emerald-700' :
                        e.enrollmentStatus === 'ENROLLED' ? 'bg-purple-100 text-[#86198F]' :
                        e.enrollmentStatus === 'PENDING' ? 'bg-amber-100 text-amber-700' :
                        'bg-slate-100 text-slate-600'
                      }`}>
                        {e.enrollmentStatus}
                      </span>
                    </td>
                    <td className="px-4 py-4 font-semibold text-[#555555] dark:text-slate-300">{e.enrollmentSource}</td>
                    <td className="px-4 py-4">
                      <div className="flex items-center gap-2">
                        <div className="h-2 w-24 overflow-hidden rounded-full bg-slate-200 dark:bg-slate-700">
                          <div className="h-full rounded-full bg-[#86198F]" style={{ width: `${Math.min(100, e.progressPercent || 0)}%` }} />
                        </div>
                        <span className="font-bold">{e.progressPercent ?? 0}%</span>
                      </div>
                    </td>
                    <td className="px-4 py-4">
                      {e.certificateId ? (
                        <span className="inline-flex items-center gap-1 rounded-full bg-emerald-50 px-2.5 py-0.5 text-[10px] font-bold text-emerald-700">
                          <Award className="h-3 w-3" /> {e.certificateId}
                        </span>
                      ) : (
                        <span className="text-[#555555]">—</span>
                      )}
                    </td>
                    <td className="px-4 py-4 text-right">
                      {e.enrollmentStatus !== 'REMOVED' && (
                        <button
                          type="button"
                          onClick={() => handleRemove(e.id)}
                          className="inline-flex items-center gap-1 rounded-lg px-2.5 py-1 text-red-600 hover:bg-red-50 dark:hover:bg-red-900/30"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                          Remove
                        </button>
                      )}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
