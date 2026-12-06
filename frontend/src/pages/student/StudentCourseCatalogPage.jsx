import React, { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  Search, Filter, BookOpen, Clock, Layers, User, ArrowRight, CheckCircle2, PlayCircle, Lock, Sparkles
} from 'lucide-react';
import { coursePlatformService } from '@/services/coursePlatformService';
import { useToast } from '@/hooks/useToast';
import Button from '@/components/ui/Button';

export default function StudentCourseCatalogPage() {
  const [courses, setCourses] = useState([]);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [level, setLevel] = useState('ALL');
  const [enrollingId, setEnrollingId] = useState(null);
  const { showToast } = useToast();
  const navigate = useNavigate();

  const loadCatalog = async () => {
    setLoading(true);
    try {
      const [catalogData, catData] = await Promise.all([
        coursePlatformService.getStudentCatalog(),
        coursePlatformService.listCategories(),
      ]);
      setCourses(Array.isArray(catalogData) ? catalogData : []);
      setCategories(Array.isArray(catData) ? catData : []);
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to load course catalog', 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadCatalog();
  }, []);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return courses.filter((c) => {
      const matchSearch =
        !q ||
        c.title?.toLowerCase().includes(q) ||
        c.shortDescription?.toLowerCase().includes(q) ||
        c.description?.toLowerCase().includes(q) ||
        c.instructorName?.toLowerCase().includes(q) ||
        c.categoryName?.toLowerCase().includes(q);
      const matchCat = !categoryId || String(c.categoryId) === String(categoryId);
      const matchLevel = level === 'ALL' || (c.level && c.level.toLowerCase() === level.toLowerCase());
      return matchSearch && matchCat && matchLevel;
    });
  }, [courses, search, categoryId, level]);

  const handleEnroll = async (course) => {
    setEnrollingId(course.id);
    try {
      const result = await coursePlatformService.enrollInCourse(
        course.id,
        course.enrollmentMode === 'INVITE_ONLY' ? 'Requesting access to enroll' : ''
      );
      if (result?.enrollmentStatus === 'PENDING') {
        showToast('Enrollment request submitted for instructor approval.', 'success');
      } else {
        showToast(`Enrolled in "${course.title}"!`, 'success');
      }
      await loadCatalog();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Enrollment failed', 'error');
    } finally {
      setEnrollingId(null);
    }
  };

  return (
    <div className="min-h-screen bg-[#F8F9FC] p-6 lg:p-8 text-[#171717] dark:bg-slate-950 dark:text-slate-100">
      <div className="flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
        <div>
          <span className="inline-flex items-center gap-1.5 rounded-full bg-[#86198F]/10 px-3 py-1 text-[11px] font-bold uppercase tracking-wider text-[#86198F] dark:bg-purple-900/40 dark:text-purple-300">
            <Sparkles className="h-3.5 w-3.5 text-[#FF6B00]" />
            Xebia Academy Catalog
          </span>
          <h1 className="mt-2 font-display text-2xl font-extrabold text-[#171717] dark:text-white">
            Explore Courses
          </h1>
          <p className="mt-1 text-sm text-[#555555] dark:text-slate-400">
            Browse published instructor-led and self-paced courses, enroll in one click, and earn verified certificates.
          </p>
        </div>
        <Link to="/student/courses">
          <Button variant="secondary" className="gap-2">
            <BookOpen className="h-4 w-4 text-[#86198F]" />
            Go to My Courses
          </Button>
        </Link>
      </div>

      {/* Filters */}
      <div className="mt-6 flex flex-col gap-3 rounded-2xl border border-[#E5E7EB] bg-white p-4 shadow-sm lg:flex-row lg:items-center lg:justify-between dark:border-slate-800 dark:bg-slate-900">
        <div className="relative flex-1 max-w-md">
          <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#555555]" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search courses, skills, or instructors..."
            className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] py-2.5 pl-10 pr-4 text-xs font-semibold outline-none focus:border-[#86198F] focus:bg-white dark:border-slate-700 dark:bg-slate-800 dark:text-white"
          />
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <label className="flex items-center gap-2 rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 text-xs font-bold dark:border-slate-700 dark:bg-slate-800">
            <Filter className="h-3.5 w-3.5 text-[#86198F]" />
            <select
              value={categoryId}
              onChange={(e) => setCategoryId(e.target.value)}
              className="bg-transparent outline-none cursor-pointer dark:text-white"
            >
              <option value="">All Categories</option>
              {categories.map((cat) => (
                <option key={cat.id} value={cat.id}>{cat.name}</option>
              ))}
            </select>
          </label>

          <select
            value={level}
            onChange={(e) => setLevel(e.target.value)}
            className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3.5 py-2 text-xs font-bold outline-none cursor-pointer dark:border-slate-700 dark:bg-slate-800 dark:text-white"
          >
            <option value="ALL">All Levels</option>
            <option value="Beginner">Beginner</option>
            <option value="Intermediate">Intermediate</option>
            <option value="Advanced">Advanced</option>
          </select>
        </div>
      </div>

      {/* Catalog Grid */}
      {loading ? (
        <div className="mt-6 grid gap-6 md:grid-cols-2 xl:grid-cols-3">
          {[1, 2, 3].map((i) => (
            <div key={i} className="h-80 animate-pulse rounded-2xl border border-[#E5E7EB] bg-white dark:border-slate-800 dark:bg-slate-900" />
          ))}
        </div>
      ) : filtered.length === 0 ? (
        <div className="mt-10 rounded-3xl border border-dashed border-[#E5E7EB] bg-white p-12 text-center dark:border-slate-800 dark:bg-slate-900">
          <BookOpen className="mx-auto h-10 w-10 text-[#86198F]" />
          <h3 className="mt-3 text-base font-extrabold">No matching courses available</h3>
          <p className="mt-1 text-xs text-[#555555] dark:text-slate-400">
            Try clearing your search or category filter.
          </p>
        </div>
      ) : (
        <div className="mt-6 grid gap-6 md:grid-cols-2 xl:grid-cols-3">
          {filtered.map((course) => {
            const isEnrolled = course.myEnrollmentStatus === 'ENROLLED' || course.myEnrollmentStatus === 'COMPLETED';
            const isPending = course.myEnrollmentStatus === 'PENDING';
            return (
              <article
                key={course.id}
                className="flex flex-col justify-between overflow-hidden rounded-2xl border border-[#E5E7EB] bg-white shadow-sm transition-all hover:border-[#86198F]/40 hover:shadow-md dark:border-slate-800 dark:bg-slate-900"
              >
                <div>
                  <div className="relative h-44 w-full bg-slate-900">
                    <img
                      src={
                        course.thumbnail ||
                        'https://images.unsplash.com/photo-1516321318423-f06f85e504b3?w=800&auto=format&fit=crop&q=80'
                      }
                      alt={course.title}
                      className="h-full w-full object-cover"
                    />
                    <span className="absolute top-3 left-3 rounded-full bg-white/95 px-3 py-0.5 text-[10px] font-extrabold uppercase text-[#86198F] shadow-sm">
                      {course.categoryName || 'General'}
                    </span>
                    {course.myEnrollmentStatus && (
                      <span className={`absolute top-3 right-3 rounded-full px-2.5 py-0.5 text-[10px] font-extrabold uppercase ${
                        course.myEnrollmentStatus === 'COMPLETED' ? 'bg-emerald-600 text-white' :
                        course.myEnrollmentStatus === 'ENROLLED' ? 'bg-[#86198F] text-white' :
                        'bg-amber-500 text-white'
                      }`}>
                        {course.myEnrollmentStatus}
                      </span>
                    )}
                  </div>

                  <div className="p-5 space-y-3">
                    <h3 className="line-clamp-1 font-display text-base font-extrabold text-[#171717] dark:text-white">
                      {course.title}
                    </h3>
                    <p className="line-clamp-2 text-xs text-[#555555] dark:text-slate-400">
                      {course.shortDescription || course.description || 'Structured LMS curriculum with assessments and certificate.'}
                    </p>

                    <div className="flex flex-wrap items-center gap-3 text-[11px] font-semibold text-[#555555] dark:text-slate-400">
                      <span className="inline-flex items-center gap-1">
                        <User className="h-3.5 w-3.5 text-[#86198F]" />
                        {course.instructorName}
                      </span>
                      <span className="inline-flex items-center gap-1">
                        <Layers className="h-3.5 w-3.5 text-[#FF6B00]" />
                        {course.moduleCount ?? 0} Modules
                      </span>
                      <span className="inline-flex items-center gap-1">
                        <Clock className="h-3.5 w-3.5 text-[#86198F]" />
                        {course.duration || 'Self-paced'}
                      </span>
                    </div>

                    <div className="flex items-center justify-between pt-1">
                      <span className="rounded-lg bg-[#F8F9FC] px-2.5 py-1 text-[11px] font-bold text-[#171717] dark:bg-slate-800 dark:text-slate-200">
                        {course.level || 'Intermediate'}
                      </span>
                      <span className="text-[11px] font-bold text-[#555555] dark:text-slate-400">
                        {course.enrollmentMode === 'INVITE_ONLY' ? 'Approval Required' : 'Open Enrollment'}
                      </span>
                    </div>
                  </div>
                </div>

                <div className="flex items-center gap-2 border-t border-[#E5E7EB] p-4 dark:border-slate-800">
                  <Link
                    to={`/student/courses/${course.id}`}
                    className="flex-1 rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] py-2 text-center text-xs font-bold text-[#171717] hover:border-[#86198F]/40 dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                  >
                    Course Details
                  </Link>
                  {isEnrolled ? (
                    <Button
                      onClick={() => navigate(`/student/courses/${course.id}/learn`)}
                      className="flex-1 gap-1.5 bg-[#86198F] text-white hover:bg-[#701478] text-xs"
                    >
                      <PlayCircle className="h-3.5 w-3.5" />
                      Continue
                    </Button>
                  ) : isPending ? (
                    <Button disabled variant="secondary" className="flex-1 text-xs opacity-70">
                      Requested
                    </Button>
                  ) : (
                    <Button
                      onClick={() => handleEnroll(course)}
                      disabled={enrollingId === course.id}
                      className="flex-1 gap-1.5 bg-[#FF6B00] text-white hover:bg-[#e55f00] text-xs"
                    >
                      {enrollingId === course.id
                        ? 'Enrolling...'
                        : course.enrollmentMode === 'INVITE_ONLY'
                          ? 'Request Access'
                          : 'Enroll Now'}
                    </Button>
                  )}
                </div>
              </article>
            );
          })}
        </div>
      )}
    </div>
  );
}
