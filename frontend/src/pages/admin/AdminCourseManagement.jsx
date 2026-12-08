import React, { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  BookOpen, CheckCircle2, XCircle, Archive, ShieldCheck, Users, Tag,
  BarChart3, Search, Power, Eye, Trash2, Plus, Youtube
} from 'lucide-react';
import { coursePlatformService } from '@/services/coursePlatformService';
import { useToast } from '@/hooks/useToast';
import Button from '@/components/ui/Button';
import QuickAddCourseModal from '@/components/course/QuickAddCourseModal';

export default function AdminCourseManagement() {
  const [overview, setOverview] = useState(null);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [instructorFilter, setInstructorFilter] = useState('ALL');
  const [rejectTarget, setRejectTarget] = useState(null);
  const [rejectReason, setRejectReason] = useState('');
  const [enrollmentCourse, setEnrollmentCourse] = useState(null);
  const [enrollments, setEnrollments] = useState([]);
  const [quickAddOpen, setQuickAddOpen] = useState(false);
  const { showToast } = useToast();

  const load = async () => {
    setLoading(true);
    try {
      const data = await coursePlatformService.getAdminCourseOverview();
      setOverview(data);
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to load course governance overview', 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const courses = overview?.allCourses || [];
  const instructors = useMemo(() => {
    const set = new Set();
    courses.forEach((c) => { if (c.instructorName) set.add(c.instructorName); });
    return Array.from(set).sort();
  }, [courses]);

  const filteredCourses = useMemo(() => {
    const q = search.trim().toLowerCase();
    return courses.filter((c) => {
      const matchSearch =
        !q ||
        c.title?.toLowerCase().includes(q) ||
        c.instructorName?.toLowerCase().includes(q) ||
        c.categoryName?.toLowerCase().includes(q);
      const matchStatus = statusFilter === 'ALL' || c.courseStatus === statusFilter;
      const matchInst = instructorFilter === 'ALL' || c.instructorName === instructorFilter;
      return matchSearch && matchStatus && matchInst;
    });
  }, [courses, search, statusFilter, instructorFilter]);

  const handleToggleApprovalPolicy = async () => {
    const next = !overview?.requireAdminApprovalForCourse;
    try {
      await coursePlatformService.updateCourseApprovalPolicy(next);
      showToast(`Course approval policy ${next ? 'enabled' : 'disabled'}`, 'success');
      load();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to update policy', 'error');
    }
  };

  const handleApprove = async (courseId) => {
    try {
      await coursePlatformService.approveCourse(courseId);
      showToast('Course approved and published', 'success');
      load();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Approve failed', 'error');
    }
  };

  const handleReject = async () => {
    if (!rejectTarget || !rejectReason.trim()) return;
    try {
      await coursePlatformService.rejectCourse(rejectTarget.id, rejectReason.trim());
      setRejectTarget(null);
      setRejectReason('');
      showToast('Course rejected with feedback', 'success');
      load();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Reject failed', 'error');
    }
  };

  const handleToggleActive = async (course) => {
    try {
      if (course.isActive) await coursePlatformService.deactivateCourse(course.id);
      else await coursePlatformService.activateCourse(course.id);
      showToast(`Course ${course.isActive ? 'deactivated' : 'activated'}`, 'success');
      load();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to update active state', 'error');
    }
  };

  const handleArchive = async (courseId) => {
    try {
      await coursePlatformService.archiveAdminCourse(courseId);
      showToast('Course archived', 'success');
      load();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Archive failed', 'error');
    }
  };

  const openEnrollmentsModal = async (course) => {
    setEnrollmentCourse(course);
    try {
      const list = await coursePlatformService.getAdminCourseEnrollments(course.id);
      setEnrollments(Array.isArray(list) ? list : []);
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to load enrollments', 'error');
    }
  };

  const handleRemoveEnrollment = async (enrollmentId) => {
    if (!enrollmentCourse) return;
    try {
      await coursePlatformService.removeAdminEnrollment(enrollmentCourse.id, enrollmentId);
      const list = await coursePlatformService.getAdminCourseEnrollments(enrollmentCourse.id);
      setEnrollments(list);
      showToast('Enrollment removed', 'success');
      load();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Remove failed', 'error');
    }
  };

  const summary = overview?.summary;

  return (
    <div className="min-h-screen bg-[#F8F9FC] p-6 lg:p-8 text-[#171717] dark:bg-slate-950 dark:text-slate-100">
      <div className="flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
        <div>
          <span className="inline-flex items-center gap-1.5 rounded-full bg-[#86198F]/10 px-3 py-1 text-[11px] font-bold uppercase tracking-wider text-[#86198F] dark:bg-purple-900/40 dark:text-purple-300">
            <ShieldCheck className="h-3.5 w-3.5 text-[#FF6B00]" />
            Admin Course Governance
          </span>
          <h1 className="mt-2 font-display text-2xl font-extrabold text-[#171717] dark:text-white">
            Course Administration & Approvals
          </h1>
          <p className="mt-1 text-sm text-[#555555] dark:text-slate-400">
            Govern course approvals, instructors, categories, visibility, enrollments, and analytics across the platform.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          <Link to="/admin/categories">
            <Button variant="secondary" className="gap-1.5 text-xs">
              <Tag className="h-3.5 w-3.5 text-[#86198F]" />
              Manage Categories
            </Button>
          </Link>
          <Button
            variant="outline"
            onClick={() => setQuickAddOpen(true)}
            className="gap-1.5 border-[#FF6B00] text-[#FF6B00] hover:bg-orange-50 text-xs"
          >
            <Youtube className="h-3.5 w-3.5" />
            Quick Add Course (YT)
          </Button>
          <Link to="/admin/courses/new">
            <Button className="gap-1.5 bg-[#86198F] text-white hover:bg-[#701478] text-xs">
              <Plus className="h-3.5 w-3.5" />
              Create Course
            </Button>
          </Link>
        </div>
      </div>

      <QuickAddCourseModal
        open={quickAddOpen}
        onClose={() => setQuickAddOpen(false)}
        onCreated={load}
      />

      {/* Analytics KPIs */}
      <div className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
        {[
          { label: 'Total Courses', value: summary?.totalCourses ?? 0 },
          { label: 'Published', value: summary?.publishedCourses ?? 0 },
          { label: 'Pending Approval', value: summary?.pendingApprovalCourses ?? 0 },
          { label: 'Enrolled Learners', value: summary?.totalEnrolledStudents ?? 0 },
          { label: 'Avg Completion', value: `${summary?.overallCompletionRatePercent ?? 0}%` },
        ].map((k) => (
          <div key={k.label} className="rounded-2xl border border-[#E5E7EB] bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900">
            <p className="text-[11px] font-bold uppercase text-[#555555] dark:text-slate-400">{k.label}</p>
            <p className="mt-2 font-display text-2xl font-extrabold text-[#171717] dark:text-white">{k.value}</p>
          </div>
        ))}
      </div>

      {/* Policy Toggle Banner */}
      <div className="mt-5 flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-[#E5E7EB] bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <div>
          <p className="text-sm font-extrabold">Require Admin Approval Before Teacher Courses Publish</p>
          <p className="text-xs text-[#555555] dark:text-slate-400">
            When enabled, teacher-submitted courses enter Pending Approval until an Administrator approves them.
          </p>
        </div>
        <button
          type="button"
          onClick={handleToggleApprovalPolicy}
          className={`rounded-xl px-4 py-2 text-xs font-extrabold transition-colors cursor-pointer ${
            overview?.requireAdminApprovalForCourse
              ? 'bg-[#86198F] text-white'
              : 'bg-slate-200 text-slate-700 dark:bg-slate-800 dark:text-slate-300'
          }`}
        >
          {overview?.requireAdminApprovalForCourse ? 'Enabled (Approval Required)' : 'Disabled (Direct Publish)'}
        </button>
      </div>

      {/* Filters */}
      <div className="mt-5 flex flex-wrap items-center gap-3 rounded-2xl border border-[#E5E7EB] bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <div className="relative flex-1 min-w-[220px]">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#555555]" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search courses, categories, or instructors..."
            className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] py-2 pl-9 pr-3 text-xs font-semibold outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
          />
        </div>
        <select
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
          className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 text-xs font-bold dark:border-slate-700 dark:bg-slate-800 dark:text-white"
        >
          <option value="ALL">All Statuses</option>
          <option value="PENDING_APPROVAL">Pending Approval</option>
          <option value="PUBLISHED">Published</option>
          <option value="DRAFT">Draft</option>
          <option value="ARCHIVED">Archived</option>
          <option value="REJECTED">Rejected</option>
        </select>
        <select
          value={instructorFilter}
          onChange={(e) => setInstructorFilter(e.target.value)}
          className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 text-xs font-bold dark:border-slate-700 dark:bg-slate-800 dark:text-white"
        >
          <option value="ALL">All Instructors ({instructors.length})</option>
          {instructors.map((inst) => (
            <option key={inst} value={inst}>{inst}</option>
          ))}
        </select>
      </div>

      {/* Courses Table */}
      <div className="mt-5 overflow-hidden rounded-2xl border border-[#E5E7EB] bg-white shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-[#F8F9FC] text-[11px] font-extrabold uppercase tracking-wider text-[#555555] dark:bg-slate-800 dark:text-slate-300">
              <tr>
                <th className="px-6 py-3.5">Course</th>
                <th className="px-4 py-3.5">Instructor</th>
                <th className="px-4 py-3.5">Status</th>
                <th className="px-4 py-3.5">Active</th>
                <th className="px-4 py-3.5">Enrolled</th>
                <th className="px-4 py-3.5">Avg Progress</th>
                <th className="px-4 py-3.5 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E5E7EB] dark:divide-slate-800">
              {loading ? (
                <tr><td colSpan={7} className="px-6 py-10 text-center">Loading platform courses...</td></tr>
              ) : filteredCourses.length === 0 ? (
                <tr><td colSpan={7} className="px-6 py-10 text-center text-[#555555]">No courses match filters.</td></tr>
              ) : (
                filteredCourses.map((c) => (
                  <tr key={c.id} className="hover:bg-[#F8F9FC]/70 dark:hover:bg-slate-800/40">
                    <td className="px-6 py-4">
                      <p className="font-extrabold text-[#171717] dark:text-white">{c.title}</p>
                      <p className="text-[11px] text-[#555555] dark:text-slate-400">
                        {c.categoryName} · {c.moduleCount} modules · {c.lessonCount} lessons · v{c.versionNumber || 1}
                      </p>
                    </td>
                    <td className="px-4 py-4 font-semibold">{c.instructorName}</td>
                    <td className="px-4 py-4">
                      <span className={`rounded-full px-2.5 py-0.5 text-[10px] font-extrabold uppercase ${
                        c.courseStatus === 'PUBLISHED' ? 'bg-emerald-100 text-emerald-700' :
                        c.courseStatus === 'PENDING_APPROVAL' ? 'bg-amber-100 text-amber-700' :
                        c.courseStatus === 'REJECTED' ? 'bg-red-100 text-red-700' :
                        'bg-slate-100 text-slate-700'
                      }`}>
                        {c.courseStatus}
                      </span>
                    </td>
                    <td className="px-4 py-4 font-bold">{c.isActive ? 'Active' : 'Inactive'}</td>
                    <td className="px-4 py-4 font-bold text-[#86198F]">{c.enrolledCount ?? 0}</td>
                    <td className="px-4 py-4 font-bold">{c.averageProgressPercent ?? 0}%</td>
                    <td className="px-4 py-4">
                      <div className="flex flex-wrap items-center justify-end gap-1.5">
                        {c.courseStatus === 'PENDING_APPROVAL' && (
                          <>
                            <button
                              type="button"
                              onClick={() => handleApprove(c.id)}
                              className="inline-flex items-center gap-1 rounded-lg bg-emerald-600 px-2.5 py-1 font-bold text-white hover:bg-emerald-700"
                            >
                              <CheckCircle2 className="h-3.5 w-3.5" /> Approve
                            </button>
                            <button
                              type="button"
                              onClick={() => { setRejectTarget(c); setRejectReason(''); }}
                              className="inline-flex items-center gap-1 rounded-lg bg-red-600 px-2.5 py-1 font-bold text-white hover:bg-red-700"
                            >
                              <XCircle className="h-3.5 w-3.5" /> Reject
                            </button>
                          </>
                        )}
                        <button
                          type="button"
                          onClick={() => openEnrollmentsModal(c)}
                          className="rounded-lg border border-[#E5E7EB] px-2.5 py-1 font-bold hover:bg-slate-100 dark:border-slate-700"
                        >
                          Enrollments
                        </button>
                        <button
                          type="button"
                          onClick={() => handleToggleActive(c)}
                          className="rounded-lg border border-[#E5E7EB] px-2.5 py-1 font-bold hover:bg-slate-100 dark:border-slate-700"
                        >
                          {c.isActive ? 'Deactivate' : 'Activate'}
                        </button>
                        {c.courseStatus !== 'ARCHIVED' && (
                          <button
                            type="button"
                            onClick={() => handleArchive(c.id)}
                            className="rounded-lg border border-[#E5E7EB] px-2.5 py-1 font-bold text-[#FF6B00] hover:bg-orange-50 dark:border-slate-700"
                          >
                            Archive
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Reject Reason Modal */}
      {rejectTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl dark:bg-slate-900">
            <h3 className="font-display text-base font-extrabold">Reject Course: {rejectTarget.title}</h3>
            <textarea
              rows={3}
              value={rejectReason}
              onChange={(e) => setRejectReason(e.target.value)}
              placeholder="Provide required changes for the instructor..."
              className="mt-3 w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3 text-xs font-medium dark:border-slate-700 dark:bg-slate-800 dark:text-white"
            />
            <div className="mt-4 flex justify-end gap-2">
              <Button variant="secondary" onClick={() => setRejectTarget(null)}>Cancel</Button>
              <Button onClick={handleReject} className="bg-red-600 text-white">Submit Rejection</Button>
            </div>
          </div>
        </div>
      )}

      {/* Enrollments Drawer/Modal */}
      {enrollmentCourse && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <div className="max-h-[85vh] w-full max-w-2xl overflow-y-auto rounded-2xl bg-white p-6 shadow-xl dark:bg-slate-900">
            <div className="flex items-center justify-between border-b border-[#E5E7EB] pb-3 dark:border-slate-800">
              <h3 className="font-display text-base font-extrabold">
                Enrollments — {enrollmentCourse.title} ({enrollments.length})
              </h3>
              <button type="button" onClick={() => setEnrollmentCourse(null)} className="text-xs font-bold text-[#86198F]">Close</button>
            </div>
            <div className="mt-4 space-y-2">
              {enrollments.length === 0 ? (
                <p className="text-xs text-[#555555]">No enrollments recorded.</p>
              ) : (
                enrollments.map((e) => (
                  <div key={e.id} className="flex items-center justify-between rounded-xl bg-[#F8F9FC] px-4 py-2.5 text-xs dark:bg-slate-800">
                    <div>
                      <span className="font-bold">{e.studentName}</span>
                      <span className="ml-2 text-[#555555]">({e.studentEmail})</span>
                      <span className="ml-2 rounded-full bg-purple-100 px-2 py-0.5 text-[10px] font-bold text-[#86198F]">{e.enrollmentStatus}</span>
                    </div>
                    <div className="flex items-center gap-3">
                      <span className="font-bold">{e.progressPercent ?? 0}%</span>
                      {e.enrollmentStatus !== 'REMOVED' && (
                        <button type="button" onClick={() => handleRemoveEnrollment(e.id)} className="text-red-600 hover:underline">
                          Remove
                        </button>
                      )}
                    </div>
                  </div>
                ))
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
