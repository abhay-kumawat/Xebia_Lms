import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import {
  ArrowLeft, BookOpen, Clock, Layers, PlayCircle, User, Award, HelpCircle, Lock, Youtube
} from 'lucide-react';
import { getYoutubeEmbed } from '@/components/course/QuickAddCourseModal';
import { coursePlatformService } from '@/services/coursePlatformService';
import { useToast } from '@/hooks/useToast';
import Button from '@/components/ui/Button';

export default function StudentCourseDetailsPage() {
  const { courseId } = useParams();
  const navigate = useNavigate();
  const { showToast } = useToast();

  const [detail, setDetail] = useState(null);
  const [loading, setLoading] = useState(true);
  const [enrolling, setEnrolling] = useState(false);

  const load = async () => {
    setLoading(true);
    try {
      const data = await coursePlatformService.getStudentCourseDetails(courseId);
      setDetail(data);
    } catch (err) {
      showToast(err?.response?.data?.message || 'Unable to load course details', 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, [courseId]);

  const handleEnroll = async () => {
    setEnrolling(true);
    try {
      const res = await coursePlatformService.enrollInCourse(courseId, '');
      showToast(
        res?.enrollmentStatus === 'PENDING' ? 'Enrollment request submitted' : 'Enrolled successfully!',
        'success'
      );
      await load();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Enrollment failed', 'error');
    } finally {
      setEnrolling(false);
    }
  };

  if (loading) {
    return <div className="min-h-screen bg-[#F8F9FC] p-8 text-center text-sm font-bold text-[#86198F] dark:bg-slate-950">Loading course details...</div>;
  }

  if (!detail?.summary) {
    return (
      <div className="min-h-screen bg-[#F8F9FC] p-8 text-center dark:bg-slate-950">
        <h2 className="text-lg font-extrabold">Course not accessible</h2>
        <Link to="/student/catalog" className="mt-3 inline-block text-xs font-bold text-[#86198F] underline">
          Return to Course Catalog
        </Link>
      </div>
    );
  }

  const s = detail.summary;
  const isEnrolled = s.myEnrollmentStatus === 'ENROLLED' || s.myEnrollmentStatus === 'COMPLETED';
  const isPending = s.myEnrollmentStatus === 'PENDING';

  return (
    <div className="min-h-screen bg-[#F8F9FC] p-6 lg:p-8 text-[#171717] dark:bg-slate-950 dark:text-slate-100">
      <Link to="/student/catalog" className="inline-flex items-center gap-1.5 text-xs font-bold text-[#86198F] hover:underline">
        <ArrowLeft className="h-3.5 w-3.5" />
        Back to Course Catalog
      </Link>

      {/* Hero Header */}
      <div className="mt-4 grid gap-6 rounded-3xl border border-[#E5E7EB] bg-white p-6 shadow-sm lg:grid-cols-[1fr_320px] dark:border-slate-800 dark:bg-slate-900">
        <div className="space-y-4">
          <div className="flex flex-wrap items-center gap-2">
            <span className="rounded-full bg-[#86198F]/10 px-3 py-1 text-[11px] font-extrabold uppercase text-[#86198F]">
              {s.categoryName || 'General'}
            </span>
            <span className="rounded-full bg-[#FF6B00]/10 px-3 py-1 text-[11px] font-extrabold text-[#FF6B00]">
              {s.level || 'Intermediate'}
            </span>
            {s.certificateEnabled && (
              <span className="inline-flex items-center gap-1 rounded-full bg-emerald-50 px-3 py-1 text-[11px] font-bold text-emerald-700">
                <Award className="h-3.5 w-3.5" /> Certificate Included
              </span>
            )}
          </div>

          <h1 className="font-display text-2xl lg:text-3xl font-extrabold text-[#171717] dark:text-white">
            {s.title}
          </h1>
          <p className="text-sm text-[#555555] dark:text-slate-300 leading-relaxed">
            {s.description || s.shortDescription}
          </p>

          <div className="flex flex-wrap gap-5 pt-2 text-xs font-bold text-[#555555] dark:text-slate-400">
            <span className="inline-flex items-center gap-1.5">
              <User className="h-4 w-4 text-[#86198F]" /> Instructor: {s.instructorName}
            </span>
            <span className="inline-flex items-center gap-1.5">
              <Layers className="h-4 w-4 text-[#FF6B00]" /> {s.moduleCount} Modules · {s.lessonCount} Lessons
            </span>
            <span className="inline-flex items-center gap-1.5">
              <Clock className="h-4 w-4 text-[#86198F]" /> {s.duration || 'Self-paced'} · {s.language || 'English'}
            </span>
          </div>
        </div>

        <div className="flex flex-col justify-between rounded-2xl border border-[#E5E7EB] bg-[#F8F9FC] p-4 dark:border-slate-700 dark:bg-slate-800/70">
          <img
            src={
              s.thumbnail ||
              'https://images.unsplash.com/photo-1516321318423-f06f85e504b3?w=800&auto=format&fit=crop&q=80'
            }
            alt={s.title}
            className="h-40 w-full rounded-xl object-cover"
          />
          <div className="mt-4 space-y-2.5">
            {isEnrolled ? (
              <Button
                onClick={() => navigate(`/student/courses/${s.id}/learn`)}
                className="w-full gap-2 bg-[#86198F] text-white hover:bg-[#701478]"
              >
                <PlayCircle className="h-4 w-4" />
                {(s.myProgressPercent ?? 0) > 0 ? 'Continue Learning' : 'Start Learning'}
              </Button>
            ) : isPending ? (
              <Button disabled variant="secondary" className="w-full opacity-75">
                Enrollment Pending Approval
              </Button>
            ) : (
              <Button
                onClick={handleEnroll}
                disabled={enrolling}
                className="w-full bg-[#FF6B00] text-white hover:bg-[#e55f00]"
              >
                {enrolling ? 'Processing...' : s.enrollmentMode === 'INVITE_ONLY' ? 'Request Enrollment' : 'Enroll Now'}
              </Button>
            )}
          </div>
        </div>
      </div>

      {/* Course Intro YouTube Video */}
      {s.youtubeVideoUrl && getYoutubeEmbed(s.youtubeVideoUrl) && (
        <div className="mt-6 rounded-2xl border border-[#E5E7EB] bg-white p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <div className="flex items-center gap-2 mb-3">
            <Youtube className="h-5 w-5 text-red-600" />
            <h2 className="font-display text-base font-extrabold text-[#171717] dark:text-white">
              Course Introduction &amp; Video Lecture Preview
            </h2>
          </div>
          <div className="aspect-video max-h-[420px] w-full overflow-hidden rounded-2xl bg-black">
            <iframe
              src={getYoutubeEmbed(s.youtubeVideoUrl)}
              title={`${s.title} YouTube Preview`}
              className="h-full w-full"
              allowFullScreen
            />
          </div>
        </div>
      )}

      {/* Outcomes, Prerequisites, Target Audience */}
      {(detail.learningOutcomes || detail.prerequisites || detail.targetAudience) && (
        <div className="mt-6 grid gap-6 md:grid-cols-3">
          {detail.learningOutcomes && (
            <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 dark:border-slate-800 dark:bg-slate-900">
              <h3 className="text-xs font-extrabold uppercase text-[#86198F]">Learning Objectives</h3>
              <p className="mt-2 whitespace-pre-line text-xs text-[#555555] dark:text-slate-300">{detail.learningOutcomes}</p>
            </div>
          )}
          {detail.prerequisites && (
            <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 dark:border-slate-800 dark:bg-slate-900">
              <h3 className="text-xs font-extrabold uppercase text-[#FF6B00]">Prerequisites</h3>
              <p className="mt-2 whitespace-pre-line text-xs text-[#555555] dark:text-slate-300">{detail.prerequisites}</p>
            </div>
          )}
          {detail.targetAudience && (
            <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 dark:border-slate-800 dark:bg-slate-900">
              <h3 className="text-xs font-extrabold uppercase text-[#171717] dark:text-white">Target Audience</h3>
              <p className="mt-2 text-xs text-[#555555] dark:text-slate-300">{detail.targetAudience}</p>
            </div>
          )}
        </div>
      )}

      {/* Syllabus & Assessments */}
      <div className="mt-6 grid gap-6 lg:grid-cols-[1fr_360px]">
        <div className="rounded-2xl border border-[#E5E7EB] bg-white p-6 dark:border-slate-800 dark:bg-slate-900">
          <h2 className="font-display text-lg font-extrabold">Course Curriculum</h2>
          <div className="mt-4 space-y-4">
            {(detail.modules || []).map((m, idx) => (
              <div key={m.id} className="rounded-2xl border border-[#E5E7EB] bg-[#F8F9FC] p-4 dark:border-slate-700 dark:bg-slate-800/50">
                <div className="flex items-center justify-between">
                  <h3 className="text-sm font-extrabold">Module {idx + 1}: {m.title}</h3>
                  <span className="text-xs font-bold text-[#555555]">{(m.lessons || []).length} lessons</span>
                </div>
                <div className="mt-3 space-y-1.5">
                  {(m.lessons || []).map((l) => (
                    <div key={l.id} className="flex items-center justify-between rounded-xl bg-white px-3 py-2 text-xs dark:bg-slate-900">
                      <span className="flex items-center gap-2 font-semibold">
                        {isEnrolled ? <PlayCircle className="h-3.5 w-3.5 text-[#86198F]" /> : <Lock className="h-3.5 w-3.5 text-[#555555]" />}
                        {l.title}
                      </span>
                      <span className="text-[11px] font-bold text-[#555555]">{l.lessonType} · {l.durationMinutes || 10}m</span>
                    </div>
                  ))}
                </div>
              </div>
            ))}
          </div>
        </div>

        <div className="rounded-2xl border border-[#E5E7EB] bg-white p-6 h-fit dark:border-slate-800 dark:bg-slate-900">
          <h2 className="flex items-center gap-2 font-display text-base font-extrabold">
            <HelpCircle className="h-4 w-4 text-[#FF6B00]" />
            Course Assessments ({(detail.assessments || []).length})
          </h2>
          <div className="mt-4 space-y-3">
            {(detail.assessments || []).length === 0 ? (
              <p className="text-xs text-[#555555]">No quizzes or assignments attached.</p>
            ) : (
              detail.assessments.map((a) => (
                <div key={a.id} className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3.5 text-xs dark:border-slate-700 dark:bg-slate-800">
                  <p className="font-extrabold">{a.title}</p>
                  <p className="mt-0.5 text-[11px] text-[#555555] dark:text-slate-400">
                    {a.assessmentRole} · {a.totalMarks} marks · Pass {a.passingPercent}%
                  </p>
                </div>
              ))
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
