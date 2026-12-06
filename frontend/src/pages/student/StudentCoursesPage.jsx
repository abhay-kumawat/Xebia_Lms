import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { BookOpen, PlayCircle, Award, Clock, Layers, Compass, CheckCircle2 } from 'lucide-react';
import { coursePlatformService } from '@/services/coursePlatformService';
import { useToast } from '@/hooks/useToast';
import Button from '@/components/ui/Button';

export default function StudentCoursesPage() {
  const [courses, setCourses] = useState([]);
  const [loading, setLoading] = useState(true);
  const { showToast } = useToast();
  const navigate = useNavigate();

  useEffect(() => {
    coursePlatformService
      .getMyEnrolledCourses()
      .then((res) => setCourses(Array.isArray(res) ? res : []))
      .catch((err) => showToast(err?.response?.data?.message || 'Failed to load enrolled courses', 'error'))
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="min-h-screen bg-[#F8F9FC] p-6 lg:p-8 text-[#171717] dark:bg-slate-950 dark:text-slate-100">
      <div className="flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
        <div>
          <h1 className="font-display text-2xl font-extrabold text-[#171717] dark:text-white">
            My Enrolled Courses
          </h1>
          <p className="mt-1 text-sm text-[#555555] dark:text-slate-400">
            Resume your lessons right where you left off and track your completion progress.
          </p>
        </div>
        <Link to="/student/catalog">
          <Button className="gap-2 bg-[#86198F] text-white hover:bg-[#701478]">
            <Compass className="h-4 w-4" />
            Browse Course Catalog
          </Button>
        </Link>
      </div>

      {loading ? (
        <div className="mt-6 grid gap-6 md:grid-cols-2 xl:grid-cols-3">
          {[1, 2, 3].map((i) => (
            <div key={i} className="h-72 animate-pulse rounded-2xl border border-[#E5E7EB] bg-white dark:border-slate-800 dark:bg-slate-900" />
          ))}
        </div>
      ) : courses.length === 0 ? (
        <div className="mt-12 mx-auto max-w-lg rounded-3xl border border-dashed border-[#E5E7EB] bg-white p-12 text-center dark:border-slate-800 dark:bg-slate-900">
          <BookOpen className="mx-auto h-12 w-12 text-[#86198F]" />
          <h3 className="mt-3 font-display text-lg font-extrabold text-[#171717] dark:text-white">
            You haven't enrolled in any courses yet
          </h3>
          <p className="mt-1 text-xs text-[#555555] dark:text-slate-400">
            Explore the Xebia Academy Course Catalog to enroll in open courses or request access.
          </p>
          <Button
            onClick={() => navigate('/student/catalog')}
            className="mt-5 gap-2 bg-[#FF6B00] text-white hover:bg-[#e55f00]"
          >
            <Compass className="h-4 w-4" />
            Explore Catalog
          </Button>
        </div>
      ) : (
        <div className="mt-6 grid gap-6 md:grid-cols-2 xl:grid-cols-3">
          {courses.map((c) => {
            const pct = Math.round(c.myProgressPercent ?? 0);
            const isPending = c.myEnrollmentStatus === 'PENDING';
            return (
              <div
                key={c.id}
                className="flex flex-col justify-between overflow-hidden rounded-2xl border border-[#E5E7EB] bg-white shadow-sm dark:border-slate-800 dark:bg-slate-900"
              >
                <div>
                  <div className="relative h-40 w-full bg-slate-900">
                    <img
                      src={
                        c.thumbnail ||
                        'https://images.unsplash.com/photo-1516321318423-f06f85e504b3?w=800&auto=format&fit=crop&q=80'
                      }
                      alt={c.title}
                      className="h-full w-full object-cover"
                    />
                    <span className="absolute top-3 left-3 rounded-full bg-white/95 px-2.5 py-0.5 text-[10px] font-extrabold uppercase text-[#86198F]">
                      {c.categoryName || 'General'}
                    </span>
                    <span className={`absolute top-3 right-3 rounded-full px-2.5 py-0.5 text-[10px] font-extrabold uppercase ${
                      c.myCourseCompleted ? 'bg-emerald-600 text-white' :
                      isPending ? 'bg-amber-500 text-white' : 'bg-[#86198F] text-white'
                    }`}>
                      {c.myCourseCompleted ? 'Completed' : c.myEnrollmentStatus}
                    </span>
                  </div>

                  <div className="p-5 space-y-3">
                    <h3 className="line-clamp-1 font-display text-base font-extrabold text-[#171717] dark:text-white">
                      {c.title}
                    </h3>
                    <p className="text-xs font-semibold text-[#555555] dark:text-slate-400">
                      Instructor: {c.instructorName} · {c.moduleCount ?? 0} Modules · {c.lessonCount ?? 0} Lessons
                    </p>

                    {!isPending && (
                      <div>
                        <div className="mb-1 flex items-center justify-between text-xs font-bold">
                          <span className="text-[#555555] dark:text-slate-400">Learning Progress</span>
                          <span className="text-[#86198F] dark:text-purple-300">{pct}%</span>
                        </div>
                        <div className="h-2.5 w-full overflow-hidden rounded-full bg-slate-200 dark:bg-slate-800">
                          <div
                            className="h-full rounded-full transition-all duration-500"
                            style={{
                              width: `${Math.min(100, pct)}%`,
                              background: 'linear-gradient(90deg, #86198F, #FF6B00)',
                            }}
                          />
                        </div>
                      </div>
                    )}

                    {c.myCertificateId && (
                      <Link
                        to="/student/certificates"
                        className="inline-flex items-center gap-1.5 rounded-xl bg-emerald-50 px-3 py-1.5 text-xs font-bold text-emerald-700"
                      >
                        <Award className="h-3.5 w-3.5" />
                        Certificate Earned ({c.myCertificateId})
                      </Link>
                    )}
                  </div>
                </div>

                <div className="flex items-center gap-2 border-t border-[#E5E7EB] p-4 dark:border-slate-800">
                  <Link
                    to={`/student/courses/${c.id}`}
                    className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3.5 py-2 text-xs font-bold text-[#171717] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                  >
                    Syllabus
                  </Link>
                  {isPending ? (
                    <Button disabled variant="secondary" className="flex-1 text-xs opacity-70">
                      Awaiting Approval
                    </Button>
                  ) : (
                    <Button
                      onClick={() => navigate(`/student/courses/${c.id}/learn`)}
                      className="flex-1 gap-1.5 bg-[#86198F] text-white hover:bg-[#701478] text-xs"
                    >
                      <PlayCircle className="h-4 w-4" />
                      {pct > 0 ? 'Continue Learning' : 'Start Learning'}
                    </Button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
