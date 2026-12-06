import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import {
  ArrowLeft, ArrowRight, CheckCircle2, Circle, PlayCircle, FileText, Download,
  ExternalLink, Award, HelpCircle, BookOpen, Lock
} from 'lucide-react';
import { coursePlatformService } from '@/services/coursePlatformService';
import { resolveApiBaseUrl } from '@/services/api';
import { useToast } from '@/hooks/useToast';
import Button from '@/components/ui/Button';

function resolveMediaUrl(url) {
  if (!url) return '';
  if (url.startsWith('http://') || url.startsWith('https://') || url.startsWith('data:')) return url;
  if (url.startsWith('/uploads/')) {
    const apiBase = resolveApiBaseUrl().replace(/\/api$/, '');
    return `${apiBase}${url}`;
  }
  return url;
}

function getYoutubeEmbed(url) {
  if (!url) return null;
  const match = url.match(/(?:youtube\.com\/(?:[^/]+\/.+\/|(?:v|e(?:mbed)?)\/|.*[?&]v=)|youtu\.be\/)([^"&?/ ]{11})/);
  return match?.[1] ? `https://www.youtube.com/embed/${match[1]}` : null;
}

export default function StudentLearningPlayerPage() {
  const { courseId } = useParams();
  const navigate = useNavigate();
  const { showToast } = useToast();

  const [player, setPlayer] = useState(null);
  const [activeLessonId, setActiveLessonId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [accessError, setAccessError] = useState('');
  const [saving, setSaving] = useState(false);
  const lessonEnteredAtRef = useRef(Date.now());

  const loadPlayer = async (preferredCourseId = courseId) => {
    setLoading(true);
    setAccessError('');
    try {
      let targetCourseId = preferredCourseId;
      if (!targetCourseId) {
        const myCourses = await coursePlatformService.getMyEnrolledCourses();
        const enrolled = (myCourses || []).find(
          (c) => c.myEnrollmentStatus === 'ENROLLED' || c.myEnrollmentStatus === 'COMPLETED'
        );
        if (!enrolled) {
          setAccessError('Enroll in a course from the Course Catalog to start learning.');
          setLoading(false);
          return;
        }
        targetCourseId = enrolled.id;
      }

      const data = await coursePlatformService.getLearningPlayer(targetCourseId);
      setPlayer(data);

      const flatLessons = (data.modules || []).flatMap((m) => m.lessons || []);
      const resumeLesson =
        flatLessons.find((l) => l.id === data.lastAccessedLessonId) ||
        flatLessons.find((l) => !l.completed) ||
        flatLessons[0];
      if (resumeLesson) {
        setActiveLessonId(resumeLesson.id);
        lessonEnteredAtRef.current = Date.now();
      }
    } catch (err) {
      setAccessError(err?.response?.data?.message || 'You are not authorized to access this course.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadPlayer(courseId);
  }, [courseId]);

  const flatLessons = useMemo(
    () => (player?.modules || []).flatMap((m) => (m.lessons || []).map((l) => ({ ...l, moduleTitle: m.title }))),
    [player]
  );

  const currentIndex = flatLessons.findIndex((l) => l.id === activeLessonId);
  const activeLesson = currentIndex >= 0 ? flatLessons[currentIndex] : flatLessons[0] || null;
  const effectiveCourseId = player?.course?.id || courseId;

  const selectLesson = async (lesson) => {
    if (!lesson || !effectiveCourseId) return;
    const elapsedSec = Math.max(0, Math.round((Date.now() - lessonEnteredAtRef.current) / 1000));
    setActiveLessonId(lesson.id);
    lessonEnteredAtRef.current = Date.now();
    try {
      const updated = await coursePlatformService.updateLessonProgress(effectiveCourseId, lesson.id, {
        timeSpentDeltaSeconds: Math.min(elapsedSec, 600),
      });
      setPlayer(updated);
    } catch {
      // Non-blocking auto-save
    }
  };

  const handleToggleCompleted = async () => {
    if (!activeLesson || !effectiveCourseId) return;
    setSaving(true);
    const elapsedSec = Math.max(1, Math.round((Date.now() - lessonEnteredAtRef.current) / 1000));
    const nextCompleted = !activeLesson.completed;
    try {
      const updated = await coursePlatformService.updateLessonProgress(effectiveCourseId, activeLesson.id, {
        completed: nextCompleted,
        timeSpentDeltaSeconds: Math.min(elapsedSec, 600),
      });
      setPlayer(updated);
      lessonEnteredAtRef.current = Date.now();
      showToast(nextCompleted ? 'Lesson marked as completed!' : 'Lesson marked as incomplete', 'success');
      if (nextCompleted && currentIndex >= 0 && currentIndex < flatLessons.length - 1) {
        const nextLesson = flatLessons[currentIndex + 1];
        setActiveLessonId(nextLesson.id);
      }
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to save progress', 'error');
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return (
      <div className="min-h-screen bg-[#F8F9FC] p-8 text-center text-sm font-bold text-[#86198F] dark:bg-slate-950">
        Loading your learning workspace...
      </div>
    );
  }

  if (accessError || !player) {
    return (
      <div className="min-h-screen bg-[#F8F9FC] p-8 dark:bg-slate-950">
        <div className="mx-auto max-w-lg rounded-3xl border border-[#E5E7EB] bg-white p-10 text-center shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <Lock className="mx-auto h-10 w-10 text-[#86198F]" />
          <h2 className="mt-3 font-display text-xl font-extrabold text-[#171717] dark:text-white">
            Course Access Required
          </h2>
          <p className="mt-2 text-xs text-[#555555] dark:text-slate-400">{accessError}</p>
          <div className="mt-5 flex justify-center gap-3">
            <Link to="/student/catalog">
              <Button className="bg-[#86198F] text-white">Browse Course Catalog</Button>
            </Link>
            <Link to="/student/courses">
              <Button variant="secondary">My Courses</Button>
            </Link>
          </div>
        </div>
      </div>
    );
  }

  const pct = Math.round(player.progressPercent ?? 0);

  return (
    <div className="min-h-screen bg-[#F8F9FC] p-4 lg:p-6 text-[#171717] dark:bg-slate-950 dark:text-slate-100">
      {/* Top Progress Bar */}
      <div className="rounded-2xl border border-[#E5E7EB] bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <div className="flex flex-col gap-3 md:flex-row md:items-center md:justify-between">
          <div className="flex items-center gap-3">
            <Link
              to="/student/courses"
              className="flex h-9 w-9 items-center justify-center rounded-xl border border-[#E5E7EB] text-[#555555] hover:text-[#86198F] dark:border-slate-700"
            >
              <ArrowLeft className="h-4 w-4" />
            </Link>
            <div>
              <p className="text-[11px] font-bold uppercase text-[#86198F]">{player.course?.categoryName}</p>
              <h1 className="font-display text-lg font-extrabold text-[#171717] dark:text-white">
                {player.course?.title}
              </h1>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-4">
            <div className="min-w-[200px]">
              <div className="mb-1 flex justify-between text-xs font-bold">
                <span>{player.completedLessonsCount}/{player.totalLessonsCount} Lessons · {player.completedModulesCount}/{player.totalModulesCount} Modules</span>
                <span className="text-[#86198F]">{pct}%</span>
              </div>
              <div className="h-2.5 w-full overflow-hidden rounded-full bg-slate-200 dark:bg-slate-800">
                <div
                  className="h-full rounded-full transition-all duration-500"
                  style={{ width: `${Math.min(100, pct)}%`, background: 'linear-gradient(90deg, #86198F, #FF6B00)' }}
                />
              </div>
            </div>

            {player.certificateId && (
              <Link
                to="/student/certificates"
                className="inline-flex items-center gap-1.5 rounded-xl bg-emerald-600 px-3.5 py-2 text-xs font-bold text-white hover:bg-emerald-700"
              >
                <Award className="h-4 w-4" />
                View Certificate
              </Link>
            )}
          </div>
        </div>
      </div>

      {/* Main Split Workspace */}
      <div className="mt-5 grid gap-5 xl:grid-cols-[320px_1fr]">
        {/* Left Module & Lesson Navigation */}
        <aside className="h-fit rounded-2xl border border-[#E5E7EB] bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <h2 className="text-xs font-extrabold uppercase tracking-wider text-[#555555]">Course Modules</h2>
          <div className="mt-3 space-y-3">
            {(player.modules || []).map((mod, mIdx) => (
              <div key={mod.id} className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3 dark:border-slate-800 dark:bg-slate-800/50">
                <div className="flex items-center justify-between text-xs font-extrabold">
                  <span className="truncate">{mIdx + 1}. {mod.title}</span>
                  {mod.completed && <CheckCircle2 className="h-4 w-4 shrink-0 text-emerald-600" />}
                </div>
                <div className="mt-2 space-y-1">
                  {(mod.lessons || []).map((lesson) => {
                    const active = activeLesson?.id === lesson.id;
                    return (
                      <button
                        key={lesson.id}
                        type="button"
                        onClick={() => selectLesson(lesson)}
                        className={`flex w-full items-center justify-between rounded-lg px-2.5 py-2 text-left text-xs font-semibold transition-all cursor-pointer ${
                          active
                            ? 'bg-[#86198F] text-white shadow-sm'
                            : 'bg-white text-[#171717] hover:bg-slate-100 dark:bg-slate-900 dark:text-slate-200'
                        }`}
                      >
                        <span className="flex items-center gap-2 truncate">
                          {lesson.completed ? (
                            <CheckCircle2 className={`h-3.5 w-3.5 shrink-0 ${active ? 'text-white' : 'text-emerald-600'}`} />
                          ) : (
                            <Circle className="h-3.5 w-3.5 shrink-0 opacity-60" />
                          )}
                          <span className="truncate">{lesson.title}</span>
                        </span>
                        <span className="ml-2 text-[10px] opacity-75">{lesson.durationMinutes || 10}m</span>
                      </button>
                    );
                  })}
                </div>
              </div>
            ))}
          </div>

          {/* Course Quizzes */}
          {(player.assessments || []).length > 0 && (
            <div className="mt-5 border-t border-[#E5E7EB] pt-4 dark:border-slate-800">
              <h2 className="flex items-center gap-1.5 text-xs font-extrabold uppercase tracking-wider text-[#FF6B00]">
                <HelpCircle className="h-3.5 w-3.5" />
                Course Assessments
              </h2>
              <div className="mt-2.5 space-y-2">
                {player.assessments.map((a) => (
                  <div key={a.id} className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3 text-xs dark:border-slate-700 dark:bg-slate-800">
                    <div className="font-extrabold">{a.title}</div>
                    <div className="mt-0.5 text-[11px] text-[#555555] dark:text-slate-400">
                      Pass {a.passingPercent}% · {a.studentPassed === true ? 'Passed' : a.studentPassed === false ? 'Retry Needed' : 'Pending'}
                    </div>
                    <Button
                      onClick={() => navigate(`/student/quiz/${a.quizId}`)}
                      className="mt-2 w-full bg-[#FF6B00] py-1.5 text-xs text-white hover:bg-[#e55f00]"
                    >
                      Open Assessment
                    </Button>
                  </div>
                ))}
              </div>
            </div>
          )}
        </aside>

        {/* Right Lesson Viewer */}
        <section className="space-y-5">
          {!activeLesson ? (
            <div className="rounded-2xl border border-dashed border-[#E5E7EB] bg-white p-12 text-center dark:border-slate-800 dark:bg-slate-900">
              <BookOpen className="mx-auto h-10 w-10 text-[#86198F]" />
              <p className="mt-2 text-sm font-bold">This course does not have any lessons yet.</p>
            </div>
          ) : (
            <div className="rounded-2xl border border-[#E5E7EB] bg-white p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900 space-y-5">
              <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#E5E7EB] pb-4 dark:border-slate-800">
                <div>
                  <p className="text-xs font-bold uppercase text-[#FF6B00]">{activeLesson.moduleTitle}</p>
                  <h2 className="font-display text-xl font-extrabold text-[#171717] dark:text-white">
                    {activeLesson.title}
                  </h2>
                </div>
                <Button
                  onClick={handleToggleCompleted}
                  disabled={saving}
                  className={
                    activeLesson.completed
                      ? 'gap-1.5 bg-emerald-600 text-white hover:bg-emerald-700'
                      : 'gap-1.5 bg-[#86198F] text-white hover:bg-[#701478]'
                  }
                >
                  <CheckCircle2 className="h-4 w-4" />
                  {activeLesson.completed ? 'Completed' : 'Mark as Completed'}
                </Button>
              </div>

              {/* Media Content Player */}
              {activeLesson.lessonType === 'YOUTUBE' && getYoutubeEmbed(activeLesson.contentUrl) && (
                <div className="aspect-video w-full overflow-hidden rounded-2xl bg-black">
                  <iframe
                    src={getYoutubeEmbed(activeLesson.contentUrl)}
                    title={activeLesson.title}
                    className="h-full w-full"
                    allowFullScreen
                  />
                </div>
              )}

              {activeLesson.lessonType === 'VIDEO_MP4' && activeLesson.contentUrl && (
                <div className="aspect-video w-full overflow-hidden rounded-2xl bg-black">
                  <video controls className="h-full w-full object-contain">
                    <source src={resolveMediaUrl(activeLesson.contentUrl)} />
                  </video>
                </div>
              )}

              {activeLesson.lessonType === 'PDF' && activeLesson.contentUrl && (
                <div className="space-y-2">
                  <iframe
                    src={resolveMediaUrl(activeLesson.contentUrl)}
                    title={activeLesson.title}
                    className="h-[520px] w-full rounded-2xl border border-[#E5E7EB]"
                  />
                  <a
                    href={resolveMediaUrl(activeLesson.contentUrl)}
                    target="_blank"
                    rel="noreferrer"
                    className="inline-flex items-center gap-1.5 text-xs font-bold text-[#86198F] hover:underline"
                  >
                    <Download className="h-3.5 w-3.5" /> Open / Download PDF
                  </a>
                </div>
              )}

              {(activeLesson.lessonType === 'PPT' || activeLesson.lessonType === 'DOC') && activeLesson.contentUrl && (
                <div className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-[#E5E7EB] bg-[#F8F9FC] p-5 dark:border-slate-700 dark:bg-slate-800">
                  <div className="flex items-center gap-3">
                    <FileText className="h-8 w-8 text-[#86198F]" />
                    <div>
                      <p className="text-sm font-extrabold">{activeLesson.fileName || activeLesson.title}</p>
                      <p className="text-xs text-[#555555] dark:text-slate-400">Course Document ({activeLesson.lessonType})</p>
                    </div>
                  </div>
                  <a
                    href={resolveMediaUrl(activeLesson.contentUrl)}
                    target="_blank"
                    rel="noreferrer"
                    className="inline-flex items-center gap-2 rounded-xl bg-[#86198F] px-4 py-2 text-xs font-bold text-white"
                  >
                    <Download className="h-4 w-4" />
                    Download Material
                  </a>
                </div>
              )}

              {activeLesson.lessonType === 'IMAGE' && activeLesson.contentUrl && (
                <img
                  src={resolveMediaUrl(activeLesson.contentUrl)}
                  alt={activeLesson.title}
                  className="max-h-[480px] w-full rounded-2xl border border-[#E5E7EB] object-contain"
                />
              )}

              {activeLesson.lessonType === 'EXTERNAL_LINK' && activeLesson.externalUrl && (
                <a
                  href={activeLesson.externalUrl}
                  target="_blank"
                  rel="noreferrer"
                  className="inline-flex items-center gap-2 rounded-xl border border-[#86198F]/30 bg-[#86198F]/5 px-4 py-3 text-sm font-bold text-[#86198F]"
                >
                  <ExternalLink className="h-4 w-4" />
                  Open External Resource
                </a>
              )}

              {activeLesson.textContent && (
                <div className="rounded-2xl border border-[#E5E7EB] bg-[#F8F9FC] p-5 text-sm leading-relaxed whitespace-pre-line dark:border-slate-700 dark:bg-slate-800/60">
                  {activeLesson.textContent}
                </div>
              )}

              {activeLesson.description && (
                <p className="text-sm text-[#555555] dark:text-slate-300">{activeLesson.description}</p>
              )}

              {/* Downloadable Lesson Resources */}
              {(activeLesson.resources || []).length > 0 && (
                <div className="rounded-2xl border border-[#E5E7EB] p-4 dark:border-slate-800">
                  <h3 className="text-xs font-extrabold uppercase text-[#555555]">Downloadable Resources</h3>
                  <div className="mt-2.5 flex flex-wrap gap-2">
                    {activeLesson.resources.map((r) => (
                      <a
                        key={r.id}
                        href={resolveMediaUrl(r.fileUrl)}
                        target="_blank"
                        rel="noreferrer"
                        className="inline-flex items-center gap-2 rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3.5 py-2 text-xs font-bold text-[#86198F] hover:border-[#86198F]/40 dark:border-slate-700 dark:bg-slate-800"
                      >
                        <Download className="h-3.5 w-3.5 text-[#FF6B00]" />
                        {r.title || r.fileName}
                      </a>
                    ))}
                  </div>
                </div>
              )}

              {/* Previous / Next Controls */}
              <div className="flex items-center justify-between border-t border-[#E5E7EB] pt-4 dark:border-slate-800">
                <Button
                  variant="secondary"
                  disabled={currentIndex <= 0}
                  onClick={() => selectLesson(flatLessons[currentIndex - 1])}
                  className="gap-1.5"
                >
                  <ArrowLeft className="h-4 w-4" />
                  Previous Lesson
                </Button>
                <Button
                  disabled={currentIndex < 0 || currentIndex >= flatLessons.length - 1}
                  onClick={() => selectLesson(flatLessons[currentIndex + 1])}
                  className="gap-1.5 bg-[#FF6B00] text-white hover:bg-[#e55f00]"
                >
                  Next Lesson
                  <ArrowRight className="h-4 w-4" />
                </Button>
              </div>
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
