import React, { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import {
  Plus, Search, BookOpen, Layers, Users, BarChart3, Edit3, Archive, Trash2,
  Eye, CheckCircle2, Clock, FileText, Globe, Lock, Sparkles, Youtube
} from 'lucide-react';
import { coursePlatformService } from '@/services/coursePlatformService';
import { useToast } from '@/hooks/useToast';
import Button from '@/components/ui/Button';
import QuickAddCourseModal from '@/components/course/QuickAddCourseModal';

const STATUS_BADGE = {
  DRAFT: 'bg-slate-100 text-slate-700 border-slate-200 dark:bg-slate-800 dark:text-slate-300 dark:border-slate-700',
  PENDING_APPROVAL: 'bg-amber-50 text-amber-700 border-amber-200 dark:bg-amber-900/30 dark:text-amber-300',
  PUBLISHED: 'bg-emerald-50 text-emerald-700 border-emerald-200 dark:bg-emerald-900/30 dark:text-emerald-300',
  SCHEDULED: 'bg-blue-50 text-blue-700 border-blue-200 dark:bg-blue-900/30 dark:text-blue-300',
  ARCHIVED: 'bg-zinc-100 text-zinc-600 border-zinc-200 dark:bg-zinc-800 dark:text-zinc-300',
  REJECTED: 'bg-red-50 text-red-700 border-red-200 dark:bg-red-900/30 dark:text-red-300',
};

const TABS = [
  { key: 'ALL', label: 'All Courses' },
  { key: 'DRAFT', label: 'Drafts' },
  { key: 'PENDING_APPROVAL', label: 'Pending Approval' },
  { key: 'PUBLISHED', label: 'Published' },
  { key: 'ARCHIVED', label: 'Archived' },
];

export default function TeacherCoursesPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const statusFromUrl = (searchParams.get('status') || 'ALL').toUpperCase();
  const [courses, setCourses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [quickAddOpen, setQuickAddOpen] = useState(false);
  const { showToast } = useToast();
  const navigate = useNavigate();

  const loadCourses = async () => {
    setLoading(true);
    try {
      const data = await coursePlatformService.listTeacherCourses('ALL');
      setCourses(Array.isArray(data) ? data : []);
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to load courses', 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadCourses();
  }, []);

  const counts = useMemo(() => {
    const map = { ALL: courses.length, DRAFT: 0, PENDING_APPROVAL: 0, PUBLISHED: 0, ARCHIVED: 0 };
    courses.forEach((c) => {
      if (map[c.courseStatus] !== undefined) map[c.courseStatus] += 1;
    });
    return map;
  }, [courses]);

  const filtered = useMemo(() => {
    return courses.filter((c) => {
      const matchStatus = statusFromUrl === 'ALL' || c.courseStatus === statusFromUrl;
      const q = search.trim().toLowerCase();
      const matchSearch =
        !q ||
        c.title?.toLowerCase().includes(q) ||
        c.categoryName?.toLowerCase().includes(q) ||
        c.instructorName?.toLowerCase().includes(q);
      return matchStatus && matchSearch;
    });
  }, [courses, statusFromUrl, search]);

  const handleArchive = async (course) => {
    try {
      await coursePlatformService.archiveCourse(course.id);
      showToast(`"${course.title}" archived`, 'success');
      loadCourses();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to archive course', 'error');
    }
  };

  const handleDelete = async (course) => {
    if (!window.confirm(`Delete "${course.title}" permanently?`)) return;
    try {
      await coursePlatformService.deleteTeacherCourse(course.id);
      showToast(`"${course.title}" deleted`, 'success');
      loadCourses();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Unable to delete course', 'error');
    }
  };

  return (
    <div className="min-h-screen bg-[#F8F9FC] p-6 lg:p-8 text-[#171717] dark:bg-slate-950 dark:text-slate-100">
      {/* Header */}
      <div className="flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
        <div>
          <span className="inline-flex items-center gap-1.5 rounded-full bg-[#86198F]/10 px-3 py-1 text-[11px] font-bold uppercase tracking-wider text-[#86198F] dark:bg-purple-900/40 dark:text-purple-300">
            <Sparkles className="h-3.5 w-3.5 text-[#FF6B00]" />
            Course Management Studio
          </span>
          <h1 className="mt-2 font-display text-2xl font-extrabold tracking-tight text-[#171717] dark:text-white">
            My Courses
          </h1>
          <p className="mt-1 text-sm text-[#555555] dark:text-slate-400">
            Build structured multi-module courses, upload materials, attach quizzes, and track student enrollments.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <Link to="/teacher/courses/analytics">
            <Button variant="secondary" className="gap-2">
              <BarChart3 className="h-4 w-4 text-[#86198F]" />
              Course Analytics
            </Button>
          </Link>
          <Button
            variant="outline"
            onClick={() => setQuickAddOpen(true)}
            className="gap-2 border-[#FF6B00] text-[#FF6B00] hover:bg-orange-50"
          >
            <Youtube className="h-4 w-4" />
            Quick Add Course (YT)
          </Button>
          <Button
            onClick={() => navigate('/teacher/courses/new')}
            className="gap-2 bg-[#86198F] text-white hover:bg-[#701478] shadow-md"
          >
            <Plus className="h-4 w-4" />
            Create New Course
          </Button>
        </div>
      </div>

      <QuickAddCourseModal
        open={quickAddOpen}
        onClose={() => setQuickAddOpen(false)}
        onCreated={loadCourses}
      />

      {/* Filter & Search Bar */}
      <div className="mt-6 flex flex-col gap-4 rounded-2xl border border-[#E5E7EB] bg-white p-4 shadow-sm lg:flex-row lg:items-center lg:justify-between dark:border-slate-800 dark:bg-slate-900">
        <div className="flex flex-wrap gap-2">
          {TABS.map((t) => {
            const active = statusFromUrl === t.key;
            return (
              <button
                key={t.key}
                type="button"
                onClick={() => setSearchParams(t.key === 'ALL' ? {} : { status: t.key })}
                className={`rounded-xl px-3.5 py-2 text-xs font-bold transition-all cursor-pointer ${
                  active
                    ? 'bg-[#86198F] text-white shadow-sm'
                    : 'bg-[#F8F9FC] text-[#555555] hover:bg-slate-100 dark:bg-slate-800 dark:text-slate-300'
                }`}
              >
                {t.label} ({counts[t.key] ?? 0})
              </button>
            );
          })}
        </div>

        <div className="relative w-full lg:w-72">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#555555]" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search courses or categories..."
            className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] py-2 pl-9 pr-3 text-xs font-semibold text-[#171717] outline-none focus:border-[#86198F] focus:bg-white dark:border-slate-700 dark:bg-slate-800 dark:text-white"
          />
        </div>
      </div>

      {/* Course Grid */}
      {loading ? (
        <div className="mt-8 grid gap-6 md:grid-cols-2 xl:grid-cols-3">
          {[1, 2, 3].map((i) => (
            <div key={i} className="h-72 animate-pulse rounded-2xl border border-[#E5E7EB] bg-white dark:border-slate-800 dark:bg-slate-900" />
          ))}
        </div>
      ) : filtered.length === 0 ? (
        <div className="mt-10 rounded-3xl border border-dashed border-[#E5E7EB] bg-white p-12 text-center dark:border-slate-800 dark:bg-slate-900">
          <BookOpen className="mx-auto h-12 w-12 text-[#86198F]" />
          <h3 className="mt-3 text-lg font-extrabold text-[#171717] dark:text-white">No courses found</h3>
          <p className="mt-1 text-sm text-[#555555] dark:text-slate-400">
            Launch the 6-step Course Builder Wizard to publish your next course.
          </p>
          <Button
            onClick={() => navigate('/teacher/courses/new')}
            className="mt-5 gap-2 bg-[#86198F] text-white hover:bg-[#701478]"
          >
            <Plus className="h-4 w-4" />
            Create New Course
          </Button>
        </div>
      ) : (
        <div className="mt-6 grid gap-6 md:grid-cols-2 xl:grid-cols-3">
          {filtered.map((course) => (
            <div
              key={course.id}
              className="flex flex-col justify-between overflow-hidden rounded-2xl border border-[#E5E7EB] bg-white shadow-sm transition-all hover:border-[#86198F]/40 hover:shadow-md dark:border-slate-800 dark:bg-slate-900"
            >
              <div>
                <div className="relative h-40 w-full bg-slate-900">
                  <img
                    src={
                      course.thumbnail ||
                      'https://images.unsplash.com/photo-1516321318423-f06f85e504b3?w=800&auto=format&fit=crop&q=80'
                    }
                    alt={course.title}
                    className="h-full w-full object-cover"
                  />
                  <div className="absolute inset-0 bg-gradient-to-t from-black/70 via-transparent to-transparent" />
                  <div className="absolute top-3 left-3 flex flex-wrap items-center gap-1.5">
                    <span className={`rounded-full border px-2.5 py-0.5 text-[10px] font-extrabold uppercase ${STATUS_BADGE[course.courseStatus] || STATUS_BADGE.DRAFT}`}>
                      {course.courseStatus?.replace('_', ' ')}
                    </span>
                    <span className="inline-flex items-center gap-1 rounded-full bg-black/60 px-2.5 py-0.5 text-[10px] font-bold text-white backdrop-blur-sm">
                      {course.visibility === 'PRIVATE' ? <Lock className="h-3 w-3" /> : <Globe className="h-3 w-3" />}
                      {course.visibility || 'PUBLIC'}
                    </span>
                  </div>
                  <span className="absolute bottom-3 left-3 rounded-lg bg-white/95 px-2.5 py-0.5 text-[10px] font-extrabold uppercase text-[#86198F]">
                    {course.categoryName || 'General'}
                  </span>
                  <span className="absolute bottom-3 right-3 rounded-lg bg-[#FF6B00] px-2 py-0.5 text-[10px] font-bold text-white">
                    v{course.versionNumber || 1}
                  </span>
                </div>

                <div className="p-5">
                  <h3 className="line-clamp-1 font-display text-base font-extrabold text-[#171717] dark:text-white">
                    {course.title}
                  </h3>
                  <p className="mt-1 line-clamp-2 text-xs text-[#555555] dark:text-slate-400">
                    {course.shortDescription || course.description || 'No description provided yet.'}
                  </p>

                  {course.courseStatus === 'REJECTED' && course.rejectionReason && (
                    <div className="mt-3 rounded-xl border border-red-200 bg-red-50 px-3 py-2 text-[11px] font-medium text-red-700">
                      Rejected: {course.rejectionReason}
                    </div>
                  )}

                  <div className="mt-4 grid grid-cols-3 gap-2 rounded-xl bg-[#F8F9FC] p-2.5 text-center dark:bg-slate-800/80">
                    <div>
                      <p className="text-[10px] font-bold uppercase text-[#555555] dark:text-slate-400">Modules</p>
                      <p className="text-sm font-extrabold text-[#171717] dark:text-white">{course.moduleCount ?? 0}</p>
                    </div>
                    <div>
                      <p className="text-[10px] font-bold uppercase text-[#555555] dark:text-slate-400">Lessons</p>
                      <p className="text-sm font-extrabold text-[#171717] dark:text-white">{course.lessonCount ?? 0}</p>
                    </div>
                    <div>
                      <p className="text-[10px] font-bold uppercase text-[#555555] dark:text-slate-400">Enrolled</p>
                      <p className="text-sm font-extrabold text-[#86198F] dark:text-purple-300">{course.enrolledCount ?? 0}</p>
                    </div>
                  </div>
                </div>
              </div>

              <div className="flex flex-wrap items-center justify-between gap-2 border-t border-[#E5E7EB] px-5 py-3 dark:border-slate-800">
                <div className="flex items-center gap-2">
                  <Link
                    to={`/teacher/courses/${course.id}/builder`}
                    className="inline-flex items-center gap-1.5 rounded-xl bg-[#86198F] px-3 py-1.5 text-xs font-bold text-white hover:bg-[#701478]"
                  >
                    <Edit3 className="h-3.5 w-3.5" />
                    Course Builder
                  </Link>
                  <Link
                    to={`/teacher/courses/${course.id}/enrollments`}
                    className="inline-flex items-center gap-1.5 rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-1.5 text-xs font-bold text-[#171717] hover:border-[#86198F]/40 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-200"
                  >
                    <Users className="h-3.5 w-3.5 text-[#FF6B00]" />
                    Enrollments
                    {(course.pendingRequestCount ?? 0) > 0 && (
                      <span className="rounded-full bg-[#FF6B00] px-1.5 py-0.2 text-[10px] text-white">
                        {course.pendingRequestCount}
                      </span>
                    )}
                  </Link>
                </div>

                <div className="flex items-center gap-1">
                  {course.courseStatus !== 'ARCHIVED' && (
                    <button
                      type="button"
                      onClick={() => handleArchive(course)}
                      title="Archive course"
                      className="rounded-lg p-1.5 text-[#555555] hover:bg-slate-100 hover:text-[#171717] dark:text-slate-400 dark:hover:bg-slate-800"
                    >
                      <Archive className="h-4 w-4" />
                    </button>
                  )}
                  <button
                    type="button"
                    onClick={() => handleDelete(course)}
                    title="Delete course"
                    className="rounded-lg p-1.5 text-red-500 hover:bg-red-50 dark:hover:bg-red-900/30"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
