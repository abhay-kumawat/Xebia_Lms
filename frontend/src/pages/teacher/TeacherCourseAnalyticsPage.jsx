import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  BookOpen, CheckCircle2, FileText, Users, Award, TrendingUp, BarChart3, ArrowLeft
} from 'lucide-react';
import { coursePlatformService } from '@/services/coursePlatformService';
import { useToast } from '@/hooks/useToast';

export default function TeacherCourseAnalyticsPage() {
  const [analytics, setAnalytics] = useState(null);
  const [loading, setLoading] = useState(true);
  const { showToast } = useToast();

  useEffect(() => {
    coursePlatformService
      .getTeacherCourseAnalytics()
      .then((res) => setAnalytics(res))
      .catch((err) => showToast(err?.response?.data?.message || 'Failed to load course analytics', 'error'))
      .finally(() => setLoading(false));
  }, []);

  const stats = [
    { label: 'Total Courses', value: analytics?.totalCourses ?? 0, icon: BookOpen, color: 'text-[#86198F] bg-[#86198F]/10' },
    { label: 'Published Courses', value: analytics?.publishedCourses ?? 0, icon: CheckCircle2, color: 'text-emerald-600 bg-emerald-50' },
    { label: 'Draft Courses', value: analytics?.draftCourses ?? 0, icon: FileText, color: 'text-amber-600 bg-amber-50' },
    { label: 'Enrolled Students', value: analytics?.totalEnrolledStudents ?? 0, icon: Users, color: 'text-[#FF6B00] bg-[#FF6B00]/10' },
    { label: 'Completion Rate', value: `${analytics?.overallCompletionRatePercent ?? 0}%`, icon: Award, color: 'text-purple-700 bg-purple-50' },
    { label: 'Avg Student Progress', value: `${analytics?.averageStudentProgressPercent ?? 0}%`, icon: TrendingUp, color: 'text-blue-600 bg-blue-50' },
    { label: 'Assessment Performance', value: `${analytics?.averageAssessmentPerformancePercent ?? 0}%`, icon: BarChart3, color: 'text-rose-600 bg-rose-50' },
  ];

  return (
    <div className="min-h-screen bg-[#F8F9FC] p-6 lg:p-8 text-[#171717] dark:bg-slate-950 dark:text-slate-100">
      <div className="flex items-center justify-between gap-4">
        <div>
          <Link to="/teacher/courses" className="inline-flex items-center gap-1.5 text-xs font-bold text-[#86198F] hover:underline">
            <ArrowLeft className="h-3.5 w-3.5" />
            Back to My Courses
          </Link>
          <h1 className="mt-2 font-display text-2xl font-extrabold text-[#171717] dark:text-white">
            Course Analytics
          </h1>
          <p className="mt-1 text-sm text-[#555555] dark:text-slate-400">
            Track enrollments, completion rates, student learning velocity, and assessment scores per course.
          </p>
        </div>
      </div>

      {loading ? (
        <div className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {[1, 2, 3, 4].map((i) => (
            <div key={i} className="h-28 animate-pulse rounded-2xl border border-[#E5E7EB] bg-white dark:border-slate-800 dark:bg-slate-900" />
          ))}
        </div>
      ) : (
        <>
          <div className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            {stats.map((s) => {
              const Icon = s.icon;
              return (
                <div
                  key={s.label}
                  className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900"
                >
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold uppercase tracking-wider text-[#555555] dark:text-slate-400">
                      {s.label}
                    </span>
                    <span className={`rounded-xl p-2 ${s.color}`}>
                      <Icon className="h-4 w-4" />
                    </span>
                  </div>
                  <div className="mt-3 font-display text-2xl font-extrabold text-[#171717] dark:text-white">
                    {s.value}
                  </div>
                </div>
              );
            })}
          </div>

          <div className="mt-8 overflow-hidden rounded-2xl border border-[#E5E7EB] bg-white shadow-sm dark:border-slate-800 dark:bg-slate-900">
            <div className="border-b border-[#E5E7EB] px-6 py-4 dark:border-slate-800">
              <h2 className="font-display text-base font-extrabold text-[#171717] dark:text-white">
                Course-wise Performance Breakdown
              </h2>
            </div>
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="bg-[#F8F9FC] text-[11px] font-extrabold uppercase tracking-wider text-[#555555] dark:bg-slate-800 dark:text-slate-300">
                  <tr>
                    <th className="px-6 py-3.5">Course</th>
                    <th className="px-4 py-3.5">Status</th>
                    <th className="px-4 py-3.5">Enrolled</th>
                    <th className="px-4 py-3.5">Completed</th>
                    <th className="px-4 py-3.5">Completion Rate</th>
                    <th className="px-4 py-3.5">Avg Progress</th>
                    <th className="px-4 py-3.5">Avg Quiz Score</th>
                    <th className="px-4 py-3.5">Certificates</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#E5E7EB] dark:divide-slate-800">
                  {(analytics?.courses || []).length === 0 ? (
                    <tr>
                      <td colSpan={8} className="px-6 py-10 text-center text-sm text-[#555555]">
                        No courses available yet.
                      </td>
                    </tr>
                  ) : (
                    analytics.courses.map((c) => (
                      <tr key={c.courseId} className="hover:bg-[#F8F9FC]/70 dark:hover:bg-slate-800/50">
                        <td className="px-6 py-4">
                          <Link to={`/teacher/courses/${c.courseId}/builder`} className="font-bold text-[#86198F] hover:underline">
                            {c.title}
                          </Link>
                          <div className="text-[11px] text-[#555555] dark:text-slate-400">{c.categoryName}</div>
                        </td>
                        <td className="px-4 py-4 font-bold">{c.status}</td>
                        <td className="px-4 py-4 font-bold">{c.enrolledStudents}</td>
                        <td className="px-4 py-4 font-bold">{c.completedStudents}</td>
                        <td className="px-4 py-4">
                          <div className="flex items-center gap-2">
                            <div className="h-2 w-20 overflow-hidden rounded-full bg-slate-200 dark:bg-slate-700">
                              <div className="h-full rounded-full bg-[#86198F]" style={{ width: `${Math.min(100, c.completionRatePercent)}%` }} />
                            </div>
                            <span className="font-bold">{c.completionRatePercent}%</span>
                          </div>
                        </td>
                        <td className="px-4 py-4 font-bold">{c.averageProgressPercent}%</td>
                        <td className="px-4 py-4 font-bold text-[#FF6B00]">{c.averageQuizScorePercent}%</td>
                        <td className="px-4 py-4 font-bold">{c.certificatesIssued}</td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}
    </div>
  );
}
