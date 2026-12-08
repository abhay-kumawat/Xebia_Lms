import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import {
  ArrowLeft, ArrowRight, Check, CheckCircle2, Plus, Trash2, Edit3,
  GripVertical, Upload, Video, Youtube, FileText, FileSpreadsheet, Image as ImageIcon,
  Link2, BookOpen, HelpCircle, Settings, Eye, Send, Clock, History, Sparkles,
  ChevronUp, ChevronDown, Download, X, PlayCircle
} from 'lucide-react';
import { coursePlatformService } from '@/services/coursePlatformService';
import { assessmentPlatformService } from '@/services/assessmentPlatformService';
import { useToast } from '@/hooks/useToast';
import { useTeacherAuth } from '@/hooks/useTeacherAuth';
import { resolveApiBaseUrl } from '@/services/api';
import Button from '@/components/ui/Button';

const STEPS = [
  { id: 1, title: 'Basic Info', icon: BookOpen },
  { id: 2, title: 'Curriculum', icon: GripVertical },
  { id: 3, title: 'Content Upload', icon: Upload },
  { id: 4, title: 'Quizzes & Assign', icon: HelpCircle },
  { id: 5, title: 'Settings', icon: Settings },
  { id: 6, title: 'Preview & Publish', icon: Send },
];

const LESSON_TYPES = [
  { value: 'VIDEO_MP4', label: 'MP4 Video', icon: Video },
  { value: 'YOUTUBE', label: 'YouTube URL', icon: Youtube },
  { value: 'PDF', label: 'PDF Document', icon: FileText },
  { value: 'PPT', label: 'PPT / PPTX Slides', icon: FileSpreadsheet },
  { value: 'DOC', label: 'DOC / DOCX File', icon: FileText },
  { value: 'TEXT', label: 'Text Lesson', icon: FileText },
  { value: 'IMAGE', label: 'Image Asset', icon: ImageIcon },
  { value: 'EXTERNAL_LINK', label: 'External Link', icon: Link2 },
];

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

function toDatetimeLocalValue(val) {
  if (!val) return '';
  return String(val).slice(0, 16);
}

export default function TeacherCourseWizard() {
  const { courseId } = useParams();
  const navigate = useNavigate();
  const { showToast } = useToast();
  const { user: teacherUser } = useTeacherAuth();

  const [step, setStep] = useState(1);
  const [activeCourseId, setActiveCourseId] = useState(courseId ? Number(courseId) : null);
  const [categories, setCategories] = useState([]);
  const [teacherQuizzes, setTeacherQuizzes] = useState([]);
  const [templates, setTemplates] = useState([]);
  const [loading, setLoading] = useState(Boolean(courseId));
  const [saving, setSaving] = useState(false);

  // Step 1 + 5 Form
  const [form, setForm] = useState({
    title: '',
    shortDescription: '',
    description: '',
    categoryId: '',
    primaryKeyword: '',
    youtubeVideoUrl: '',
    thumbnail: '',
    level: 'Intermediate',
    language: 'English',
    duration: '6 Weeks',
    instructorName: teacherUser?.fullName || '',
    learningOutcomes: '',
    prerequisites: '',
    targetAudience: '',
    visibility: 'PUBLIC',
    enrollmentMode: 'OPEN',
    startDate: '',
    endDate: '',
    enrollmentLimit: '',
    certificateEnabled: true,
    certificateTemplateId: '',
    completionCriteria: 'ALL_LESSONS',
    minCompletionPercent: 100,
    changeSummary: '',
  });

  // Loaded course state
  const [courseSummary, setCourseSummary] = useState(null);
  const [modules, setModules] = useState([]);
  const [assessments, setAssessments] = useState([]);
  const [versionHistory, setVersionHistory] = useState([]);

  // Step 2 Curriculum modals/editors
  const [newModTitle, setNewModTitle] = useState('');
  const [newModDesc, setNewModDesc] = useState('');
  const [editingModuleId, setEditingModuleId] = useState(null);
  const [editingModuleTitle, setEditingModuleTitle] = useState('');
  const [addingLessonModuleId, setAddingLessonModuleId] = useState(null);
  const [newLessonTitle, setNewLessonTitle] = useState('');
  const [newLessonType, setNewLessonType] = useState('VIDEO_MP4');
  const [draggedModuleId, setDraggedModuleId] = useState(null);
  const [draggedLesson, setDraggedLesson] = useState(null);

  // Step 3 Content upload & selected lesson
  const [selectedLessonId, setSelectedLessonId] = useState(null);
  const [lessonForm, setLessonForm] = useState({
    title: '',
    description: '',
    lessonType: 'TEXT',
    durationMinutes: 15,
    contentUrl: '',
    storageKey: '',
    fileName: '',
    fileSize: null,
    mimeType: '',
    textContent: '',
    externalUrl: '',
    isPreview: false,
    isMandatory: true,
    resources: [],
  });
  const [uploadProgress, setUploadProgress] = useState(0);
  const [uploadingField, setUploadingField] = useState('');

  // Step 4 Assessments
  const [attachQuizId, setAttachQuizId] = useState('');
  const [attachRole, setAttachRole] = useState('QUIZ');
  const [attachRequired, setAttachRequired] = useState(true);
  const [attachDueDate, setAttachDueDate] = useState('');
  const [inlineQuiz, setInlineQuiz] = useState({
    title: '',
    description: '',
    assessmentRole: 'QUIZ',
    durationMinutes: 30,
    totalMarks: 100,
    passingPercent: 60,
    maxAttempts: 2,
    dueDate: '',
    requiredForCompletion: true,
  });

  // Step 6 Publish / Student Preview
  const [scheduleAt, setScheduleAt] = useState('');
  const [studentPreviewOpen, setStudentPreviewOpen] = useState(false);

  // Inline Quick Category Creation
  const [addingCategory, setAddingCategory] = useState(false);
  const [newCategoryName, setNewCategoryName] = useState('');
  const [creatingCategory, setCreatingCategory] = useState(false);

  const handleQuickCreateCategory = async () => {
    const trimmed = newCategoryName.trim();
    if (!trimmed) return;
    setCreatingCategory(true);
    try {
      const created = await coursePlatformService.createCategory({
        name: trimmed,
        color: '#86198F',
        description: `${trimmed} subject track`,
        isActive: true,
      });
      if (created?.id) {
        setCategories((prev) => [...prev, created]);
        setForm((prev) => ({ ...prev, categoryId: String(created.id) }));
      } else {
        const refreshed = await coursePlatformService.listCategories();
        setCategories(refreshed || []);
      }
      setNewCategoryName('');
      setAddingCategory(false);
      showToast(`Category "${trimmed}" added!`, 'success');
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to create category', 'error');
    } finally {
      setCreatingCategory(false);
    }
  };

  const hydrateCourseDetail = (detail) => {
    if (!detail) return;
    const s = detail.summary;
    setCourseSummary(s);
    setActiveCourseId(s.id);
    setModules(detail.modules || []);
    setAssessments(detail.assessments || []);
    setVersionHistory(detail.versionHistory || []);
    setForm((prev) => ({
      ...prev,
      title: s.title || '',
      shortDescription: s.shortDescription || '',
      description: s.description || '',
      categoryId: s.categoryId ? String(s.categoryId) : prev.categoryId,
      primaryKeyword: s.primaryKeyword || '',
      youtubeVideoUrl: s.youtubeVideoUrl || '',
      thumbnail: s.thumbnail || '',
      level: s.level || 'Intermediate',
      language: s.language || 'English',
      duration: s.duration || '6 Weeks',
      instructorName: s.instructorName || teacherUser?.fullName || '',
      learningOutcomes: detail.learningOutcomes || '',
      prerequisites: detail.prerequisites || '',
      targetAudience: detail.targetAudience || '',
      visibility: s.visibility || 'PUBLIC',
      enrollmentMode: s.enrollmentMode || 'OPEN',
      startDate: toDatetimeLocalValue(s.startDate),
      endDate: toDatetimeLocalValue(s.endDate),
      enrollmentLimit: s.enrollmentLimit != null ? String(s.enrollmentLimit) : '',
      certificateEnabled: s.certificateEnabled !== false,
      certificateTemplateId: detail.certificateTemplateId ? String(detail.certificateTemplateId) : '',
      completionCriteria: s.completionCriteria || 'ALL_LESSONS',
      minCompletionPercent: s.minCompletionPercent ?? 100,
    }));
    setScheduleAt(toDatetimeLocalValue(s.scheduledPublishAt));
    // Auto-select first lesson if none selected
    const flatLessons = (detail.modules || []).flatMap((m) => m.lessons || []);
    if (flatLessons.length > 0) {
      const current = flatLessons.find((l) => l.id === selectedLessonId) || flatLessons[0];
      selectLessonIntoForm(current);
    }
  };

  const selectLessonIntoForm = (lesson) => {
    if (!lesson) return;
    setSelectedLessonId(lesson.id);
    setLessonForm({
      title: lesson.title || '',
      description: lesson.description || '',
      lessonType: lesson.lessonType || 'TEXT',
      durationMinutes: lesson.durationMinutes ?? 15,
      contentUrl: lesson.contentUrl || '',
      storageKey: lesson.storageKey || '',
      fileName: lesson.fileName || '',
      fileSize: lesson.fileSize || null,
      mimeType: lesson.mimeType || '',
      textContent: lesson.textContent || '',
      externalUrl: lesson.externalUrl || '',
      isPreview: Boolean(lesson.isPreview),
      isMandatory: lesson.isMandatory !== false,
      resources: lesson.resources || [],
    });
  };

  useEffect(() => {
    const bootstrap = async () => {
      try {
        const [cats, quizzes, tpls] = await Promise.all([
          coursePlatformService.listCategories(),
          (assessmentPlatformService.teacherListQuizzes ? assessmentPlatformService.teacherListQuizzes() : Promise.resolve([])).catch(() => []),
          (assessmentPlatformService.adminListTemplates ? assessmentPlatformService.adminListTemplates() : Promise.resolve([])).catch(() => []),
        ]);
        setCategories(cats || []);
        setTeacherQuizzes(quizzes || []);
        setTemplates(tpls || []);
        if (!courseId && cats?.length > 0) {
          setForm((prev) => ({ ...prev, categoryId: String(cats[0].id) }));
        }
        if (courseId) {
          const detail = await coursePlatformService.getTeacherCourseDetail(courseId);
          hydrateCourseDetail(detail);
        }
      } catch (err) {
        showToast(err?.response?.data?.message || 'Failed to initialize course wizard', 'error');
      } finally {
        setLoading(false);
      }
    };
    bootstrap();
  }, [courseId]);

  const refreshDetail = async (id = activeCourseId) => {
    if (!id) return;
    const detail = await coursePlatformService.getTeacherCourseDetail(id);
    hydrateCourseDetail(detail);
  };

  const buildUpsertPayload = () => ({
    title: form.title,
    shortDescription: form.shortDescription,
    description: form.description,
    categoryId: Number(form.categoryId),
    primaryKeyword: form.primaryKeyword || null,
    youtubeVideoUrl: form.youtubeVideoUrl || null,
    thumbnail: form.thumbnail || null,
    level: form.level,
    language: form.language,
    duration: form.duration,
    instructorName: form.instructorName,
    learningOutcomes: form.learningOutcomes,
    prerequisites: form.prerequisites,
    targetAudience: form.targetAudience,
    visibility: form.visibility,
    enrollmentMode: form.enrollmentMode,
    startDate: form.startDate ? `${form.startDate}:00`.slice(0, 19) : null,
    endDate: form.endDate ? `${form.endDate}:00`.slice(0, 19) : null,
    enrollmentLimit: form.enrollmentLimit ? Number(form.enrollmentLimit) : null,
    certificateEnabled: form.certificateEnabled,
    certificateTemplateId: form.certificateTemplateId ? Number(form.certificateTemplateId) : null,
    completionCriteria: form.completionCriteria,
    minCompletionPercent: Number(form.minCompletionPercent) || 100,
    changeSummary: form.changeSummary || undefined,
  });

  const ensureCourseSaved = async () => {
    if (!form.title.trim()) {
      showToast('Course title is required', 'error');
      return null;
    }
    if (!form.categoryId) {
      showToast('Please select a course category', 'error');
      return null;
    }
    setSaving(true);
    try {
      let detail;
      if (activeCourseId) {
        detail = await coursePlatformService.updateCourse(activeCourseId, buildUpsertPayload());
      } else {
        detail = await coursePlatformService.createCourse(buildUpsertPayload());
        setActiveCourseId(detail.summary.id);
        navigate(`/teacher/courses/${detail.summary.id}/builder`, { replace: true });
      }
      hydrateCourseDetail(detail);
      return detail.summary.id;
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to save course', 'error');
      return null;
    } finally {
      setSaving(false);
    }
  };

  const handleStepChange = async (nextStep) => {
    if (nextStep > 1 && (!activeCourseId || step === 1 || step === 5)) {
      const id = await ensureCourseSaved();
      if (!id) return;
    }
    setStep(nextStep);
  };

  // Thumbnail Upload
  const handleThumbnailUpload = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploadingField('thumbnail');
    setUploadProgress(0);
    try {
      const data = await coursePlatformService.uploadMedia(file, 'thumbnail', setUploadProgress);
      setForm((prev) => ({ ...prev, thumbnail: data.url }));
      showToast('Course thumbnail uploaded', 'success');
    } catch (err) {
      showToast(err?.response?.data?.message || 'Thumbnail upload failed', 'error');
    } finally {
      setUploadingField('');
    }
  };

  // Module Actions
  const handleAddModule = async () => {
    if (!newModTitle.trim()) return;
    const id = activeCourseId || (await ensureCourseSaved());
    if (!id) return;
    try {
      await coursePlatformService.addModule(id, { title: newModTitle.trim(), description: newModDesc });
      setNewModTitle('');
      setNewModDesc('');
      await refreshDetail(id);
      showToast('Module added', 'success');
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to add module', 'error');
    }
  };

  const handleSaveModuleTitle = async (module) => {
    if (!editingModuleTitle.trim()) return;
    try {
      await coursePlatformService.updateModule(activeCourseId, module.id, {
        title: editingModuleTitle.trim(),
        description: module.description,
      });
      setEditingModuleId(null);
      await refreshDetail();
      showToast('Module updated', 'success');
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to update module', 'error');
    }
  };

  const handleDeleteModule = async (moduleId) => {
    if (!window.confirm('Delete this module and all of its lessons?')) return;
    try {
      await coursePlatformService.deleteModule(activeCourseId, moduleId);
      await refreshDetail();
      showToast('Module deleted', 'success');
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to delete module', 'error');
    }
  };

  const moveModuleOrder = async (index, delta) => {
    const target = index + delta;
    if (target < 0 || target >= modules.length) return;
    const reordered = [...modules];
    const [moved] = reordered.splice(index, 1);
    reordered.splice(target, 0, moved);
    setModules(reordered);
    await coursePlatformService.reorderModules(activeCourseId, reordered.map((m) => m.id));
    await refreshDetail();
  };

  const handleDropModule = async (targetModuleId) => {
    if (!draggedModuleId || draggedModuleId === targetModuleId) return;
    const fromIdx = modules.findIndex((m) => m.id === draggedModuleId);
    const toIdx = modules.findIndex((m) => m.id === targetModuleId);
    if (fromIdx < 0 || toIdx < 0) return;
    const reordered = [...modules];
    const [moved] = reordered.splice(fromIdx, 1);
    reordered.splice(toIdx, 0, moved);
    setDraggedModuleId(null);
    setModules(reordered);
    await coursePlatformService.reorderModules(activeCourseId, reordered.map((m) => m.id));
    await refreshDetail();
  };

  // Lesson Actions
  const handleAddLesson = async (moduleId) => {
    if (!newLessonTitle.trim()) return;
    try {
      const created = await coursePlatformService.addLesson(activeCourseId, moduleId, {
        title: newLessonTitle.trim(),
        lessonType: newLessonType,
        durationMinutes: 15,
      });
      setNewLessonTitle('');
      setAddingLessonModuleId(null);
      await refreshDetail();
      selectLessonIntoForm(created);
      showToast('Lesson added', 'success');
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to add lesson', 'error');
    }
  };

  const handleDeleteLesson = async (lessonId) => {
    if (!window.confirm('Delete this lesson?')) return;
    try {
      await coursePlatformService.deleteLesson(activeCourseId, lessonId);
      if (selectedLessonId === lessonId) setSelectedLessonId(null);
      await refreshDetail();
      showToast('Lesson deleted', 'success');
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to delete lesson', 'error');
    }
  };

  const handleDropLesson = async (moduleId, targetLessonId) => {
    if (!draggedLesson || draggedLesson.moduleId !== moduleId || draggedLesson.lessonId === targetLessonId) return;
    const mod = modules.find((m) => m.id === moduleId);
    if (!mod) return;
    const list = [...(mod.lessons || [])];
    const fromIdx = list.findIndex((l) => l.id === draggedLesson.lessonId);
    const toIdx = list.findIndex((l) => l.id === targetLessonId);
    if (fromIdx < 0 || toIdx < 0) return;
    const [moved] = list.splice(fromIdx, 1);
    list.splice(toIdx, 0, moved);
    setDraggedLesson(null);
    await coursePlatformService.reorderLessons(activeCourseId, moduleId, list.map((l) => l.id));
    await refreshDetail();
  };

  // Step 3: Upload Primary Content & Resources
  const handleLessonFileUpload = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const cat =
      lessonForm.lessonType === 'VIDEO_MP4' ? 'video' :
      lessonForm.lessonType === 'IMAGE' ? 'image' : 'document';
    setUploadingField('lessonPrimary');
    setUploadProgress(0);
    try {
      const data = await coursePlatformService.uploadMedia(file, cat, setUploadProgress);
      setLessonForm((prev) => ({
        ...prev,
        contentUrl: data.url,
        storageKey: data.storageKey || '',
        fileName: data.name || file.name,
        fileSize: data.size || file.size,
        mimeType: data.mimeType || file.type,
      }));
      showToast('Lesson material uploaded', 'success');
    } catch (err) {
      showToast(err?.response?.data?.message || 'Upload failed', 'error');
    } finally {
      setUploadingField('');
    }
  };

  const handleAddDownloadableResource = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploadingField('lessonResource');
    setUploadProgress(0);
    try {
      const data = await coursePlatformService.uploadMedia(file, 'document', setUploadProgress);
      setLessonForm((prev) => ({
        ...prev,
        resources: [
          ...(prev.resources || []),
          {
            title: file.name,
            resourceType: 'PDF',
            fileUrl: data.url,
            fileName: data.name || file.name,
            fileSize: data.size || file.size,
            mimeType: data.mimeType || file.type,
          },
        ],
      }));
      showToast('Resource attached — click Save Lesson Content to persist', 'success');
    } catch (err) {
      showToast(err?.response?.data?.message || 'Resource upload failed', 'error');
    } finally {
      setUploadingField('');
    }
  };

  const handleSaveLessonContent = async () => {
    if (!selectedLessonId) return;
    setSaving(true);
    try {
      await coursePlatformService.updateLesson(activeCourseId, selectedLessonId, {
        ...lessonForm,
        durationMinutes: Number(lessonForm.durationMinutes) || 10,
      });
      await refreshDetail();
      showToast('Lesson content saved', 'success');
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to save lesson content', 'error');
    } finally {
      setSaving(false);
    }
  };

  // Step 4: Assessments
  const handleAttachExistingQuiz = async () => {
    if (!attachQuizId) return;
    try {
      await coursePlatformService.attachAssessment(activeCourseId, {
        quizId: Number(attachQuizId),
        assessmentRole: attachRole,
        requiredForCompletion: attachRequired,
        dueDate: attachDueDate ? `${attachDueDate}:00`.slice(0, 19) : null,
      });
      setAttachQuizId('');
      await refreshDetail();
      showToast('Assessment attached to course', 'success');
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to attach assessment', 'error');
    }
  };

  const handleCreateInlineAssessment = async (e) => {
    e.preventDefault();
    if (!inlineQuiz.title.trim()) return;
    try {
      await coursePlatformService.createAndAttachAssessment(activeCourseId, {
        ...inlineQuiz,
        durationMinutes: Number(inlineQuiz.durationMinutes) || 30,
        totalMarks: Number(inlineQuiz.totalMarks) || 100,
        passingPercent: Number(inlineQuiz.passingPercent) || 60,
        maxAttempts: Number(inlineQuiz.maxAttempts) || 2,
        dueDate: inlineQuiz.dueDate ? `${inlineQuiz.dueDate}:00`.slice(0, 19) : null,
      });
      setInlineQuiz({
        title: '',
        description: '',
        assessmentRole: 'QUIZ',
        durationMinutes: 30,
        totalMarks: 100,
        passingPercent: 60,
        maxAttempts: 2,
        dueDate: '',
        requiredForCompletion: true,
      });
      await refreshDetail();
      showToast('Assessment created and attached! You can add questions in Quiz Builder.', 'success');
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to create assessment', 'error');
    }
  };

  const handleDetachAssessment = async (quizId) => {
    try {
      await coursePlatformService.detachAssessment(activeCourseId, quizId);
      await refreshDetail();
      showToast('Assessment removed from course', 'success');
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to detach assessment', 'error');
    }
  };

  // Step 6: Save Draft / Publish / Schedule
  const handlePublishAction = async ({ saveAsDraft = false, schedule = false }) => {
    const id = await ensureCourseSaved();
    if (!id) return;
    if (schedule && !scheduleAt) {
      showToast('Pick a scheduled date/time first', 'error');
      return;
    }
    setSaving(true);
    try {
      const detail = await coursePlatformService.publishOrScheduleCourse(id, {
        saveAsDraft,
        scheduledPublishAt: schedule ? `${scheduleAt}:00`.slice(0, 19) : null,
        changeSummary: form.changeSummary || (saveAsDraft ? 'Saved draft' : schedule ? 'Scheduled publication' : 'Published course'),
      });
      hydrateCourseDetail(detail);
      showToast(
        saveAsDraft
          ? 'Saved as draft'
          : detail.summary.courseStatus === 'PENDING_APPROVAL'
            ? 'Submitted for Admin approval'
            : schedule
              ? 'Course publication scheduled'
              : 'Course published live!',
        'success'
      );
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to update publish state', 'error');
    } finally {
      setSaving(false);
    }
  };

  const allLessons = modules.flatMap((m) => m.lessons || []);

  if (loading) {
    return (
      <div className="min-h-screen bg-[#F8F9FC] p-8 text-center dark:bg-slate-950">
        <p className="text-sm font-bold text-[#86198F]">Loading Course Builder Wizard...</p>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-[#F8F9FC] p-6 lg:p-8 text-[#171717] dark:bg-slate-950 dark:text-slate-100">
      {/* Header */}
      <div className="flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
        <div>
          <Link to="/teacher/courses" className="inline-flex items-center gap-1.5 text-xs font-bold text-[#86198F] hover:underline">
            <ArrowLeft className="h-3.5 w-3.5" />
            Back to Course Management
          </Link>
          <div className="mt-2 flex flex-wrap items-center gap-3">
            <h1 className="font-display text-2xl font-extrabold text-[#171717] dark:text-white">
              {activeCourseId ? `Course Builder: ${form.title || 'Untitled'}` : 'Create New Course'}
            </h1>
            {courseSummary && (
              <span className="rounded-full bg-[#86198F]/10 px-3 py-1 text-xs font-extrabold text-[#86198F] dark:bg-purple-900/40 dark:text-purple-300">
                {courseSummary.courseStatus} · v{courseSummary.versionNumber || 1}
              </span>
            )}
          </div>
        </div>

        <div className="flex items-center gap-2">
          {activeCourseId && (
            <Link to={`/teacher/courses/${activeCourseId}/enrollments`}>
              <Button variant="secondary" className="text-xs">Manage Enrollments</Button>
            </Link>
          )}
          <Button
            onClick={ensureCourseSaved}
            disabled={saving}
            className="bg-[#86198F] text-white hover:bg-[#701478]"
          >
            {saving ? 'Saving...' : 'Save Progress'}
          </Button>
        </div>
      </div>

      {/* Stepper */}
      <div className="mt-6 grid grid-cols-2 gap-2 rounded-2xl border border-[#E5E7EB] bg-white p-3 shadow-sm md:grid-cols-6 dark:border-slate-800 dark:bg-slate-900">
        {STEPS.map((s) => {
          const Icon = s.icon;
          const active = step === s.id;
          const completed = step > s.id && Boolean(activeCourseId);
          return (
            <button
              key={s.id}
              type="button"
              onClick={() => handleStepChange(s.id)}
              className={`flex items-center gap-2.5 rounded-xl px-3 py-2.5 text-left text-xs font-bold transition-all cursor-pointer ${
                active
                  ? 'bg-[#86198F] text-white shadow-sm'
                  : completed
                    ? 'bg-emerald-50 text-emerald-700 dark:bg-emerald-950/30 dark:text-emerald-300'
                    : 'bg-[#F8F9FC] text-[#555555] hover:bg-slate-100 dark:bg-slate-800 dark:text-slate-300'
              }`}
            >
              <span className={`flex h-6 w-6 shrink-0 items-center justify-center rounded-lg text-[11px] font-extrabold ${
                active ? 'bg-white/20 text-white' : completed ? 'bg-emerald-600 text-white' : 'bg-white text-[#171717] dark:bg-slate-700 dark:text-white'
              }`}>
                {completed ? <Check className="h-3.5 w-3.5" /> : s.id}
              </span>
              <span className="truncate">{s.title}</span>
            </button>
          );
        })}
      </div>

      {/* Step Content */}
      <div className="mt-6 rounded-2xl border border-[#E5E7EB] bg-white p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900">
        {/* STEP 1: BASIC INFORMATION */}
        {step === 1 && (
          <div className="space-y-6">
            <div>
              <h2 className="font-display text-lg font-extrabold text-[#171717] dark:text-white">
                Step 1: Basic Course Information
              </h2>
              <p className="text-xs text-[#555555] dark:text-slate-400">
                Define core course metadata, branding thumbnail, level, and outcomes.
              </p>
            </div>

            <div className="grid gap-5 md:grid-cols-2">
              <div className="md:col-span-2">
                <label className="mb-1.5 block text-xs font-bold uppercase text-[#555555]">Course Title *</label>
                <input
                  type="text"
                  value={form.title}
                  onChange={(e) => setForm({ ...form, title: e.target.value })}
                  placeholder="e.g., Enterprise Cloud Architecture & Kubernetes"
                  className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-4 py-2.5 text-sm font-semibold outline-none focus:border-[#86198F] focus:bg-white dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                />
              </div>

              <div>
                <div className="mb-1.5 flex items-center justify-between">
                  <label className="block text-xs font-bold uppercase text-[#555555]">Course Category *</label>
                  <button
                    type="button"
                    onClick={() => setAddingCategory((v) => !v)}
                    className="inline-flex items-center gap-1 text-[11px] font-extrabold text-[#86198F] hover:text-[#FF6B00] cursor-pointer"
                  >
                    <Plus className="h-3 w-3" />
                    {addingCategory ? 'Cancel' : 'Add Category'}
                  </button>
                </div>
                <select
                  value={form.categoryId}
                  onChange={(e) => setForm({ ...form, categoryId: e.target.value })}
                  className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-4 py-2.5 text-sm font-semibold outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                >
                  <option value="">{categories.length === 0 ? 'No categories yet — click + Add Category' : 'Select category'}</option>
                  {categories.map((c) => (
                    <option key={c.id} value={c.id}>{c.name}</option>
                  ))}
                </select>
                {addingCategory && (
                  <div className="mt-2 flex items-center gap-2">
                    <input
                      type="text"
                      value={newCategoryName}
                      onChange={(e) => setNewCategoryName(e.target.value)}
                      placeholder="New category / subject name..."
                      className="flex-1 rounded-xl border border-[#86198F]/40 bg-white px-3 py-2 text-xs font-semibold outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800"
                    />
                    <Button
                      type="button"
                      size="sm"
                      disabled={creatingCategory || !newCategoryName.trim()}
                      onClick={handleQuickCreateCategory}
                      className="bg-[#86198F] text-white text-xs"
                    >
                      {creatingCategory ? 'Adding...' : 'Save'}
                    </Button>
                  </div>
                )}
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-bold uppercase text-[#555555]">Instructor Name</label>
                <input
                  type="text"
                  value={form.instructorName}
                  onChange={(e) => setForm({ ...form, instructorName: e.target.value })}
                  className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-4 py-2.5 text-sm font-semibold outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                />
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-bold uppercase text-[#555555]">Course Level</label>
                <select
                  value={form.level}
                  onChange={(e) => setForm({ ...form, level: e.target.value })}
                  className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-4 py-2.5 text-sm font-semibold outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                >
                  <option value="Beginner">Beginner</option>
                  <option value="Intermediate">Intermediate</option>
                  <option value="Advanced">Advanced</option>
                  <option value="All Levels">All Levels</option>
                </select>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="mb-1.5 block text-xs font-bold uppercase text-[#555555]">Language</label>
                  <input
                    type="text"
                    value={form.language}
                    onChange={(e) => setForm({ ...form, language: e.target.value })}
                    className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-4 py-2.5 text-sm font-semibold outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                  />
                </div>
                <div>
                  <label className="mb-1.5 block text-xs font-bold uppercase text-[#555555]">Duration</label>
                  <input
                    type="text"
                    value={form.duration}
                    onChange={(e) => setForm({ ...form, duration: e.target.value })}
                    placeholder="e.g. 8 Weeks / 12 Hours"
                    className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-4 py-2.5 text-sm font-semibold outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                  />
                </div>
              </div>

              <div className="md:col-span-2">
                <label className="mb-1.5 block text-xs font-bold uppercase text-[#555555]">Short Description</label>
                <input
                  type="text"
                  value={form.shortDescription}
                  onChange={(e) => setForm({ ...form, shortDescription: e.target.value })}
                  placeholder="Concise 1-2 line overview displayed on catalog cards"
                  className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-4 py-2.5 text-sm font-medium outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                />
              </div>

              <div className="md:col-span-2">
                <label className="mb-1.5 block text-xs font-bold uppercase text-[#555555]">Detailed Description</label>
                <textarea
                  rows={4}
                  value={form.description}
                  onChange={(e) => setForm({ ...form, description: e.target.value })}
                  placeholder="Comprehensive course overview and syllabus summary"
                  className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-4 text-sm font-medium outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                />
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-bold uppercase text-[#555555]">Subject / Specialization Tag</label>
                <input
                  type="text"
                  value={form.primaryKeyword}
                  onChange={(e) => setForm({ ...form, primaryKeyword: e.target.value })}
                  placeholder="e.g., Spring Boot, Kubernetes, RAG"
                  className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-4 py-2.5 text-sm font-semibold outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                />
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-bold uppercase text-[#555555]">Course Intro YouTube Video URL</label>
                <input
                  type="url"
                  value={form.youtubeVideoUrl}
                  onChange={(e) => setForm({ ...form, youtubeVideoUrl: e.target.value })}
                  placeholder="https://www.youtube.com/watch?v=..."
                  className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-4 py-2.5 text-sm font-semibold outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                />
              </div>

              {/* Thumbnail Uploader */}
              <div className="md:col-span-2 rounded-2xl border border-[#E5E7EB] bg-[#F8F9FC] p-4 dark:border-slate-700 dark:bg-slate-800/60">
                <label className="mb-2 block text-xs font-bold uppercase text-[#555555]">Course Thumbnail</label>
                <div className="flex flex-col gap-4 sm:flex-row sm:items-center">
                  <div className="h-28 w-44 shrink-0 overflow-hidden rounded-xl border border-[#E5E7EB] bg-slate-200 dark:border-slate-700 dark:bg-slate-900">
                    {form.thumbnail ? (
                      <img src={resolveMediaUrl(form.thumbnail)} alt="Thumbnail" className="h-full w-full object-cover" />
                    ) : (
                      <div className="flex h-full items-center justify-center text-xs font-semibold text-[#555555]">No thumbnail</div>
                    )}
                  </div>
                  <div className="flex-1 space-y-2.5">
                    <div className="flex flex-wrap items-center gap-2">
                      <label className="inline-flex cursor-pointer items-center gap-2 rounded-xl bg-[#86198F] px-4 py-2 text-xs font-bold text-white hover:bg-[#701478]">
                        <Upload className="h-3.5 w-3.5" />
                        {uploadingField === 'thumbnail' ? `Uploading ${uploadProgress}%...` : 'Upload Image'}
                        <input type="file" accept="image/*" className="hidden" onChange={handleThumbnailUpload} />
                      </label>
                      {form.thumbnail && (
                        <button
                          type="button"
                          onClick={() => setForm({ ...form, thumbnail: '' })}
                          className="rounded-xl border border-red-200 bg-red-50 px-3 py-2 text-xs font-bold text-red-600"
                        >
                          Remove
                        </button>
                      )}
                    </div>
                    <input
                      type="text"
                      value={form.thumbnail}
                      onChange={(e) => setForm({ ...form, thumbnail: e.target.value })}
                      placeholder="Or paste image URL..."
                      className="w-full rounded-xl border border-[#E5E7EB] bg-white px-3 py-2 text-xs font-medium outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-900 dark:text-white"
                    />
                  </div>
                </div>
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-bold uppercase text-[#555555]">Learning Objectives</label>
                <textarea
                  rows={3}
                  value={form.learningOutcomes}
                  onChange={(e) => setForm({ ...form, learningOutcomes: e.target.value })}
                  placeholder="One objective per line..."
                  className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3 text-xs font-medium outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                />
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-bold uppercase text-[#555555]">Prerequisites</label>
                <textarea
                  rows={3}
                  value={form.prerequisites}
                  onChange={(e) => setForm({ ...form, prerequisites: e.target.value })}
                  placeholder="Required background knowledge..."
                  className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3 text-xs font-medium outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                />
              </div>

              <div className="md:col-span-2">
                <label className="mb-1.5 block text-xs font-bold uppercase text-[#555555]">Target Audience</label>
                <input
                  type="text"
                  value={form.targetAudience}
                  onChange={(e) => setForm({ ...form, targetAudience: e.target.value })}
                  placeholder="Who should enroll in this course?"
                  className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-4 py-2.5 text-sm font-medium outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                />
              </div>
            </div>
          </div>
        )}

        {/* STEP 2: COURSE CURRICULUM */}
        {step === 2 && (
          <div className="space-y-6">
            <div>
              <h2 className="font-display text-lg font-extrabold text-[#171717] dark:text-white">
                Step 2: Curriculum Builder (Drag & Drop)
              </h2>
              <p className="text-xs text-[#555555] dark:text-slate-400">
                Create modules, add multi-format lessons, and drag-and-drop to reorder your syllabus.
              </p>
            </div>

            {/* Add Module Bar */}
            <div className="grid gap-3 rounded-2xl border border-[#E5E7EB] bg-[#F8F9FC] p-4 md:grid-cols-[1fr_1fr_auto] dark:border-slate-700 dark:bg-slate-800/70">
              <input
                type="text"
                value={newModTitle}
                onChange={(e) => setNewModTitle(e.target.value)}
                placeholder="New module title (e.g., Module 1: Foundations)"
                className="rounded-xl border border-[#E5E7EB] bg-white px-3.5 py-2 text-xs font-semibold outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-900 dark:text-white"
              />
              <input
                type="text"
                value={newModDesc}
                onChange={(e) => setNewModDesc(e.target.value)}
                placeholder="Optional module summary..."
                className="rounded-xl border border-[#E5E7EB] bg-white px-3.5 py-2 text-xs font-medium outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-900 dark:text-white"
              />
              <Button onClick={handleAddModule} className="gap-1.5 bg-[#86198F] text-white hover:bg-[#701478]">
                <Plus className="h-4 w-4" />
                Add Module
              </Button>
            </div>

            {/* Modules Tree */}
            {modules.length === 0 ? (
              <div className="rounded-2xl border border-dashed border-[#E5E7EB] p-10 text-center text-sm text-[#555555] dark:border-slate-700">
                No modules added yet. Add your first module above.
              </div>
            ) : (
              <div className="space-y-4">
                {modules.map((mod, mIdx) => (
                  <div
                    key={mod.id}
                    draggable
                    onDragStart={() => setDraggedModuleId(mod.id)}
                    onDragOver={(e) => e.preventDefault()}
                    onDrop={() => handleDropModule(mod.id)}
                    className="rounded-2xl border border-[#E5E7EB] bg-[#F8F9FC] p-4 dark:border-slate-700 dark:bg-slate-800/50"
                  >
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="flex items-center gap-2.5">
                        <GripVertical className="h-4 w-4 cursor-grab text-[#555555]" />
                        {editingModuleId === mod.id ? (
                          <div className="flex items-center gap-2">
                            <input
                              type="text"
                              value={editingModuleTitle}
                              onChange={(e) => setEditingModuleTitle(e.target.value)}
                              className="rounded-lg border border-[#86198F] bg-white px-2.5 py-1 text-xs font-bold dark:bg-slate-900"
                            />
                            <button
                              type="button"
                              onClick={() => handleSaveModuleTitle(mod)}
                              className="rounded-lg bg-emerald-600 px-2.5 py-1 text-xs font-bold text-white"
                            >
                              Save
                            </button>
                            <button
                              type="button"
                              onClick={() => setEditingModuleId(null)}
                              className="rounded-lg bg-slate-200 px-2 py-1 text-xs font-bold text-slate-700"
                            >
                              Cancel
                            </button>
                          </div>
                        ) : (
                          <h3 className="font-display text-sm font-extrabold text-[#171717] dark:text-white">
                            Module {mIdx + 1}: {mod.title}
                          </h3>
                        )}
                      </div>

                      <div className="flex items-center gap-1.5">
                        <button
                          type="button"
                          onClick={() => moveModuleOrder(mIdx, -1)}
                          disabled={mIdx === 0}
                          className="rounded-lg p-1 text-[#555555] hover:bg-white disabled:opacity-40"
                          title="Move up"
                        >
                          <ChevronUp className="h-4 w-4" />
                        </button>
                        <button
                          type="button"
                          onClick={() => moveModuleOrder(mIdx, 1)}
                          disabled={mIdx === modules.length - 1}
                          className="rounded-lg p-1 text-[#555555] hover:bg-white disabled:opacity-40"
                          title="Move down"
                        >
                          <ChevronDown className="h-4 w-4" />
                        </button>
                        <button
                          type="button"
                          onClick={() => { setEditingModuleId(mod.id); setEditingModuleTitle(mod.title); }}
                          className="rounded-lg p-1.5 text-[#86198F] hover:bg-white"
                          title="Edit module"
                        >
                          <Edit3 className="h-3.5 w-3.5" />
                        </button>
                        <button
                          type="button"
                          onClick={() => handleDeleteModule(mod.id)}
                          className="rounded-lg p-1.5 text-red-500 hover:bg-red-50"
                          title="Delete module"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                        </button>
                        <Button
                          variant="secondary"
                          onClick={() => setAddingLessonModuleId(addingLessonModuleId === mod.id ? null : mod.id)}
                          className="ml-2 gap-1 text-xs"
                        >
                          <Plus className="h-3.5 w-3.5 text-[#FF6B00]" />
                          Add Lesson
                        </Button>
                      </div>
                    </div>

                    {addingLessonModuleId === mod.id && (
                      <div className="mt-3 flex flex-wrap items-center gap-2 rounded-xl border border-[#86198F]/20 bg-white p-3 dark:border-slate-700 dark:bg-slate-900">
                        <input
                          type="text"
                          value={newLessonTitle}
                          onChange={(e) => setNewLessonTitle(e.target.value)}
                          placeholder="Lesson title..."
                          className="flex-1 min-w-[200px] rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 text-xs font-semibold outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                        />
                        <select
                          value={newLessonType}
                          onChange={(e) => setNewLessonType(e.target.value)}
                          className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 text-xs font-bold outline-none dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                        >
                          {LESSON_TYPES.map((lt) => (
                            <option key={lt.value} value={lt.value}>{lt.label}</option>
                          ))}
                        </select>
                        <Button onClick={() => handleAddLesson(mod.id)} className="bg-[#FF6B00] text-white hover:bg-[#e55f00] text-xs">
                          Create Lesson
                        </Button>
                      </div>
                    )}

                    {/* Lessons List */}
                    <div className="mt-3 space-y-2">
                      {(mod.lessons || []).length === 0 ? (
                        <p className="px-2 text-xs text-[#555555]">No lessons in this module yet.</p>
                      ) : (
                        mod.lessons.map((lesson, lIdx) => (
                          <div
                            key={lesson.id}
                            draggable
                            onDragStart={(e) => {
                              e.stopPropagation();
                              setDraggedLesson({ moduleId: mod.id, lessonId: lesson.id });
                            }}
                            onDragOver={(e) => e.preventDefault()}
                            onDrop={(e) => {
                              e.stopPropagation();
                              handleDropLesson(mod.id, lesson.id);
                            }}
                            className="flex items-center justify-between rounded-xl border border-[#E5E7EB] bg-white px-3.5 py-2.5 text-xs dark:border-slate-700 dark:bg-slate-900"
                          >
                            <div className="flex items-center gap-2.5">
                              <GripVertical className="h-3.5 w-3.5 cursor-grab text-[#555555]" />
                              <span className="rounded-md bg-[#86198F]/10 px-2 py-0.5 text-[10px] font-extrabold text-[#86198F]">
                                {lesson.lessonType}
                              </span>
                              <span className="font-bold text-[#171717] dark:text-white">
                                {mIdx + 1}.{lIdx + 1} {lesson.title}
                              </span>
                            </div>

                            <div className="flex items-center gap-2">
                              <button
                                type="button"
                                onClick={() => { selectLessonIntoForm(lesson); setStep(3); }}
                                className="rounded-lg bg-[#F8F9FC] px-2.5 py-1 font-bold text-[#86198F] hover:bg-[#86198F]/10 dark:bg-slate-800"
                              >
                                Edit Content
                              </button>
                              <button
                                type="button"
                                onClick={() => handleDeleteLesson(lesson.id)}
                                className="rounded-lg p-1 text-red-500 hover:bg-red-50"
                              >
                                <Trash2 className="h-3.5 w-3.5" />
                              </button>
                            </div>
                          </div>
                        ))
                      )}
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}

        {/* STEP 3: CONTENT UPLOAD */}
        {step === 3 && (
          <div className="grid gap-6 lg:grid-cols-[290px_1fr]">
            {/* Lesson Selector Sidebar */}
            <div className="rounded-2xl border border-[#E5E7EB] bg-[#F8F9FC] p-4 dark:border-slate-700 dark:bg-slate-800/60">
              <h3 className="text-xs font-extrabold uppercase tracking-wider text-[#555555]">
                Select Lesson ({allLessons.length})
              </h3>
              <div className="mt-3 space-y-3">
                {modules.map((m, mIdx) => (
                  <div key={m.id} className="space-y-1">
                    <p className="text-[11px] font-extrabold text-[#86198F]">{mIdx + 1}. {m.title}</p>
                    {(m.lessons || []).map((l) => (
                      <button
                        key={l.id}
                        type="button"
                        onClick={() => selectLessonIntoForm(l)}
                        className={`w-full rounded-xl px-3 py-2 text-left text-xs font-semibold transition-all cursor-pointer ${
                          selectedLessonId === l.id
                            ? 'bg-[#86198F] text-white shadow-sm'
                            : 'bg-white text-[#171717] hover:bg-slate-100 dark:bg-slate-900 dark:text-slate-200'
                        }`}
                      >
                        <div className="truncate font-bold">{l.title}</div>
                        <div className={`text-[10px] ${selectedLessonId === l.id ? 'text-white/80' : 'text-[#555555]'}`}>
                          {l.lessonType}
                        </div>
                      </button>
                    ))}
                  </div>
                ))}
              </div>
            </div>

            {/* Content Upload & Preview Panel */}
            {!selectedLessonId ? (
              <div className="flex flex-col items-center justify-center rounded-2xl border border-dashed border-[#E5E7EB] p-12 text-center">
                <Upload className="h-10 w-10 text-[#86198F]" />
                <p className="mt-2 text-sm font-bold">Select or create a lesson in Step 2 first</p>
                <Button onClick={() => setStep(2)} variant="secondary" className="mt-3">Go to Curriculum</Button>
              </div>
            ) : (
              <div className="space-y-5">
                <div className="flex items-center justify-between">
                  <h2 className="font-display text-lg font-extrabold text-[#171717] dark:text-white">
                    Step 3: Lesson Content & Media Upload
                  </h2>
                  <Button onClick={handleSaveLessonContent} disabled={saving} className="bg-[#86198F] text-white hover:bg-[#701478]">
                    {saving ? 'Saving...' : 'Save Lesson Content'}
                  </Button>
                </div>

                <div className="grid gap-4 md:grid-cols-3">
                  <div className="md:col-span-2">
                    <label className="mb-1 block text-xs font-bold uppercase text-[#555555]">Lesson Title</label>
                    <input
                      type="text"
                      value={lessonForm.title}
                      onChange={(e) => setLessonForm({ ...lessonForm, title: e.target.value })}
                      className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3.5 py-2 text-sm font-semibold outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                    />
                  </div>
                  <div>
                    <label className="mb-1 block text-xs font-bold uppercase text-[#555555]">Duration (min)</label>
                    <input
                      type="number"
                      min={1}
                      value={lessonForm.durationMinutes}
                      onChange={(e) => setLessonForm({ ...lessonForm, durationMinutes: e.target.value })}
                      className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3.5 py-2 text-sm font-semibold outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                    />
                  </div>
                </div>

                <div>
                  <label className="mb-1.5 block text-xs font-bold uppercase text-[#555555]">Material Type</label>
                  <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
                    {LESSON_TYPES.map((lt) => {
                      const Icon = lt.icon;
                      const active = lessonForm.lessonType === lt.value;
                      return (
                        <button
                          key={lt.value}
                          type="button"
                          onClick={() => setLessonForm({ ...lessonForm, lessonType: lt.value })}
                          className={`flex items-center gap-2 rounded-xl border px-3 py-2 text-xs font-bold transition-all cursor-pointer ${
                            active
                              ? 'border-[#86198F] bg-[#86198F]/10 text-[#86198F]'
                              : 'border-[#E5E7EB] bg-[#F8F9FC] text-[#555555] dark:border-slate-700 dark:bg-slate-800 dark:text-slate-300'
                          }`}
                        >
                          <Icon className="h-3.5 w-3.5" />
                          <span className="truncate">{lt.label}</span>
                        </button>
                      );
                    })}
                  </div>
                </div>

                {/* Type-specific upload / URL / text inputs */}
                {lessonForm.lessonType === 'YOUTUBE' ? (
                  <div>
                    <label className="mb-1 block text-xs font-bold uppercase text-[#555555]">YouTube Video URL</label>
                    <input
                      type="url"
                      value={lessonForm.contentUrl}
                      onChange={(e) => setLessonForm({ ...lessonForm, contentUrl: e.target.value })}
                      placeholder="https://www.youtube.com/watch?v=..."
                      className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-4 py-2.5 text-sm font-medium outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                    />
                    {getYoutubeEmbed(lessonForm.contentUrl) && (
                      <div className="mt-3 aspect-video w-full overflow-hidden rounded-2xl border border-[#E5E7EB]">
                        <iframe src={getYoutubeEmbed(lessonForm.contentUrl)} className="h-full w-full" allowFullScreen title="Preview" />
                      </div>
                    )}
                  </div>
                ) : lessonForm.lessonType === 'EXTERNAL_LINK' ? (
                  <div>
                    <label className="mb-1 block text-xs font-bold uppercase text-[#555555]">External Resource URL</label>
                    <input
                      type="url"
                      value={lessonForm.externalUrl}
                      onChange={(e) => setLessonForm({ ...lessonForm, externalUrl: e.target.value })}
                      placeholder="https://docs.example.com/guide"
                      className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-4 py-2.5 text-sm font-medium outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                    />
                  </div>
                ) : lessonForm.lessonType === 'TEXT' ? (
                  <div>
                    <label className="mb-1 block text-xs font-bold uppercase text-[#555555]">Text Lesson Content</label>
                    <textarea
                      rows={8}
                      value={lessonForm.textContent}
                      onChange={(e) => setLessonForm({ ...lessonForm, textContent: e.target.value })}
                      placeholder="Write structured notes, code snippets, or reading material..."
                      className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-4 text-sm font-medium outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                    />
                  </div>
                ) : (
                  <div className="rounded-2xl border border-[#E5E7EB] bg-[#F8F9FC] p-4 dark:border-slate-700 dark:bg-slate-800/60">
                    <div className="flex flex-wrap items-center justify-between gap-3">
                      <div>
                        <p className="text-xs font-bold uppercase text-[#555555]">Upload File ({lessonForm.lessonType})</p>
                        <p className="text-[11px] text-[#555555]">
                          Stored securely via Cloudinary / Object Storage (never raw video BLOBs in DB).
                        </p>
                      </div>
                      <label className="inline-flex cursor-pointer items-center gap-2 rounded-xl bg-[#86198F] px-4 py-2 text-xs font-bold text-white hover:bg-[#701478]">
                        <Upload className="h-3.5 w-3.5" />
                        {uploadingField === 'lessonPrimary' ? `Uploading ${uploadProgress}%` : lessonForm.contentUrl ? 'Replace File' : 'Upload File'}
                        <input
                          type="file"
                          className="hidden"
                          accept={
                            lessonForm.lessonType === 'VIDEO_MP4' ? 'video/mp4,video/webm,video/quicktime' :
                            lessonForm.lessonType === 'IMAGE' ? 'image/*' :
                            '.pdf,.ppt,.pptx,.doc,.docx'
                          }
                          onChange={handleLessonFileUpload}
                        />
                      </label>
                    </div>

                    {lessonForm.contentUrl && (
                      <div className="mt-4 space-y-3">
                        <div className="flex items-center justify-between rounded-xl border border-[#E5E7EB] bg-white px-3.5 py-2 text-xs dark:border-slate-700 dark:bg-slate-900">
                          <span className="truncate font-bold">{lessonForm.fileName || lessonForm.contentUrl}</span>
                          <button
                            type="button"
                            onClick={() => setLessonForm({ ...lessonForm, contentUrl: '', fileName: '', fileSize: null })}
                            className="font-bold text-red-600 hover:underline"
                          >
                            Remove
                          </button>
                        </div>

                        {lessonForm.lessonType === 'VIDEO_MP4' && (
                          <video controls className="max-h-72 w-full rounded-xl bg-black">
                            <source src={resolveMediaUrl(lessonForm.contentUrl)} />
                          </video>
                        )}
                        {lessonForm.lessonType === 'IMAGE' && (
                          <img src={resolveMediaUrl(lessonForm.contentUrl)} alt="Lesson asset" className="max-h-72 rounded-xl object-contain" />
                        )}
                        {lessonForm.lessonType === 'PDF' && (
                          <iframe src={resolveMediaUrl(lessonForm.contentUrl)} className="h-72 w-full rounded-xl border" title="PDF Preview" />
                        )}
                      </div>
                    )}
                  </div>
                )}

                <div>
                  <label className="mb-1 block text-xs font-bold uppercase text-[#555555]">Lesson Notes / Summary</label>
                  <textarea
                    rows={3}
                    value={lessonForm.description}
                    onChange={(e) => setLessonForm({ ...lessonForm, description: e.target.value })}
                    className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3 text-xs font-medium outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                  />
                </div>

                {/* Downloadable Attachments */}
                <div className="rounded-2xl border border-[#E5E7EB] p-4 dark:border-slate-700">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-extrabold uppercase text-[#555555]">Downloadable Lesson Resources</span>
                    <label className="inline-flex cursor-pointer items-center gap-1.5 rounded-xl border border-[#86198F] px-3 py-1.5 text-xs font-bold text-[#86198F]">
                      <Plus className="h-3.5 w-3.5" />
                      {uploadingField === 'lessonResource' ? `Uploading ${uploadProgress}%` : 'Attach Resource'}
                      <input type="file" className="hidden" accept=".pdf,.ppt,.pptx,.doc,.docx,.txt,.csv,.zip,image/*" onChange={handleAddDownloadableResource} />
                    </label>
                  </div>
                  <div className="mt-3 space-y-2">
                    {(lessonForm.resources || []).map((res, idx) => (
                      <div key={idx} className="flex items-center justify-between rounded-xl bg-[#F8F9FC] px-3 py-2 text-xs dark:bg-slate-800">
                        <span className="truncate font-semibold">{res.title || res.fileName}</span>
                        <button
                          type="button"
                          onClick={() =>
                            setLessonForm((prev) => ({
                              ...prev,
                              resources: prev.resources.filter((_, rIdx) => rIdx !== idx),
                            }))
                          }
                          className="text-red-500 hover:underline"
                        >
                          Delete
                        </button>
                      </div>
                    ))}
                  </div>
                </div>
              </div>
            )}
          </div>
        )}

        {/* STEP 4: QUIZZES AND ASSIGNMENTS */}
        {step === 4 && (
          <div className="space-y-6">
            <div>
              <h2 className="font-display text-lg font-extrabold text-[#171717] dark:text-white">
                Step 4: Course Quizzes & Assignments
              </h2>
              <p className="text-xs text-[#555555] dark:text-slate-400">
                Attach existing quizzes or create new assessments linked directly to course completion and certificates.
              </p>
            </div>

            <div className="grid gap-6 lg:grid-cols-2">
              {/* Attach Existing Quiz */}
              <div className="rounded-2xl border border-[#E5E7EB] bg-[#F8F9FC] p-5 dark:border-slate-700 dark:bg-slate-800/60">
                <h3 className="text-sm font-extrabold text-[#171717] dark:text-white">Attach Existing Quiz</h3>
                <div className="mt-3 space-y-3">
                  <select
                    value={attachQuizId}
                    onChange={(e) => setAttachQuizId(e.target.value)}
                    className="w-full rounded-xl border border-[#E5E7EB] bg-white px-3.5 py-2.5 text-xs font-semibold dark:border-slate-700 dark:bg-slate-900 dark:text-white"
                  >
                    <option value="">Select from Teacher Quiz Library...</option>
                    {teacherQuizzes.map((q) => (
                      <option key={q.id} value={q.id}>
                        {q.title} ({q.totalMarks} pts · {q.status})
                      </option>
                    ))}
                  </select>
                  <div className="grid grid-cols-2 gap-3">
                    <select
                      value={attachRole}
                      onChange={(e) => setAttachRole(e.target.value)}
                      className="rounded-xl border border-[#E5E7EB] bg-white px-3 py-2 text-xs font-semibold dark:border-slate-700 dark:bg-slate-900 dark:text-white"
                    >
                      <option value="QUIZ">Quiz</option>
                      <option value="ASSIGNMENT">Assignment</option>
                    </select>
                    <input
                      type="datetime-local"
                      value={attachDueDate}
                      onChange={(e) => setAttachDueDate(e.target.value)}
                      className="rounded-xl border border-[#E5E7EB] bg-white px-3 py-2 text-xs font-semibold dark:border-slate-700 dark:bg-slate-900 dark:text-white"
                    />
                  </div>
                  <label className="flex items-center gap-2 text-xs font-bold">
                    <input
                      type="checkbox"
                      checked={attachRequired}
                      onChange={(e) => setAttachRequired(e.target.checked)}
                      className="h-4 w-4 accent-[#86198F]"
                    />
                    Required for Course Completion
                  </label>
                  <Button onClick={handleAttachExistingQuiz} disabled={!attachQuizId} className="w-full bg-[#86198F] text-white">
                    Attach Assessment
                  </Button>
                </div>
              </div>

              {/* Create New Assessment */}
              <form
                onSubmit={handleCreateInlineAssessment}
                className="rounded-2xl border border-[#E5E7EB] bg-[#F8F9FC] p-5 dark:border-slate-700 dark:bg-slate-800/60"
              >
                <h3 className="text-sm font-extrabold text-[#171717] dark:text-white">Create New Quiz / Assignment</h3>
                <div className="mt-3 space-y-3">
                  <input
                    type="text"
                    required
                    value={inlineQuiz.title}
                    onChange={(e) => setInlineQuiz({ ...inlineQuiz, title: e.target.value })}
                    placeholder="Assessment title..."
                    className="w-full rounded-xl border border-[#E5E7EB] bg-white px-3.5 py-2 text-xs font-semibold dark:border-slate-700 dark:bg-slate-900 dark:text-white"
                  />
                  <div className="grid grid-cols-3 gap-2">
                    <select
                      value={inlineQuiz.assessmentRole}
                      onChange={(e) => setInlineQuiz({ ...inlineQuiz, assessmentRole: e.target.value })}
                      className="rounded-xl border border-[#E5E7EB] bg-white px-2.5 py-2 text-xs font-semibold dark:border-slate-700 dark:bg-slate-900 dark:text-white"
                    >
                      <option value="QUIZ">Quiz</option>
                      <option value="ASSIGNMENT">Assignment</option>
                    </select>
                    <input
                      type="number"
                      min={1}
                      value={inlineQuiz.totalMarks}
                      onChange={(e) => setInlineQuiz({ ...inlineQuiz, totalMarks: e.target.value })}
                      placeholder="Marks"
                      className="rounded-xl border border-[#E5E7EB] bg-white px-2.5 py-2 text-xs font-semibold dark:border-slate-700 dark:bg-slate-900 dark:text-white"
                    />
                    <input
                      type="number"
                      min={1}
                      max={100}
                      value={inlineQuiz.passingPercent}
                      onChange={(e) => setInlineQuiz({ ...inlineQuiz, passingPercent: e.target.value })}
                      placeholder="Pass %"
                      className="rounded-xl border border-[#E5E7EB] bg-white px-2.5 py-2 text-xs font-semibold dark:border-slate-700 dark:bg-slate-900 dark:text-white"
                    />
                  </div>
                  <div className="grid grid-cols-2 gap-2">
                    <input
                      type="number"
                      min={5}
                      value={inlineQuiz.durationMinutes}
                      onChange={(e) => setInlineQuiz({ ...inlineQuiz, durationMinutes: e.target.value })}
                      placeholder="Duration (min)"
                      className="rounded-xl border border-[#E5E7EB] bg-white px-2.5 py-2 text-xs font-semibold dark:border-slate-700 dark:bg-slate-900 dark:text-white"
                    />
                    <input
                      type="datetime-local"
                      value={inlineQuiz.dueDate}
                      onChange={(e) => setInlineQuiz({ ...inlineQuiz, dueDate: e.target.value })}
                      className="rounded-xl border border-[#E5E7EB] bg-white px-2.5 py-2 text-xs font-semibold dark:border-slate-700 dark:bg-slate-900 dark:text-white"
                    />
                  </div>
                  <Button type="submit" className="w-full bg-[#FF6B00] text-white hover:bg-[#e55f00]">
                    Create & Attach to Course
                  </Button>
                </div>
              </form>
            </div>

            {/* Attached Assessments List */}
            <div className="rounded-2xl border border-[#E5E7EB] p-5 dark:border-slate-700">
              <h3 className="text-sm font-extrabold">Attached Assessments ({assessments.length})</h3>
              <div className="mt-3 space-y-2.5">
                {assessments.length === 0 ? (
                  <p className="text-xs text-[#555555]">No quizzes or assignments attached yet.</p>
                ) : (
                  assessments.map((a) => (
                    <div key={a.id} className="flex flex-wrap items-center justify-between gap-3 rounded-xl bg-[#F8F9FC] p-3.5 text-xs dark:bg-slate-800">
                      <div>
                        <span className="mr-2 rounded-md bg-[#86198F] px-2 py-0.5 text-[10px] font-bold text-white">
                          {a.assessmentRole}
                        </span>
                        <span className="font-extrabold text-[#171717] dark:text-white">{a.title}</span>
                        <span className="ml-2 text-[#555555] dark:text-slate-400">
                          {a.totalMarks} marks · Pass {a.passingPercent}% · {a.requiredForCompletion ? 'Required' : 'Optional'}
                        </span>
                      </div>
                      <div className="flex items-center gap-2">
                        <Link
                          to={`/teacher/quiz/${a.quizId}/edit`}
                          className="rounded-lg bg-white px-3 py-1.5 font-bold text-[#86198F] border border-[#E5E7EB] hover:bg-slate-50"
                        >
                          Edit Questions
                        </Link>
                        <button
                          type="button"
                          onClick={() => handleDetachAssessment(a.quizId)}
                          className="rounded-lg p-1.5 text-red-600 hover:bg-red-50"
                        >
                          <Trash2 className="h-4 w-4" />
                        </button>
                      </div>
                    </div>
                  ))
                )}
              </div>
            </div>
          </div>
        )}

        {/* STEP 5: COURSE SETTINGS */}
        {step === 5 && (
          <div className="space-y-6">
            <div>
              <h2 className="font-display text-lg font-extrabold text-[#171717] dark:text-white">
                Step 5: Visibility, Enrollment & Completion Rules
              </h2>
              <p className="text-xs text-[#555555] dark:text-slate-400">
                Configure course access controls, schedule window, enrollment limit, and certificate issuance.
              </p>
            </div>

            <div className="grid gap-5 md:grid-cols-2">
              <div>
                <label className="mb-1.5 block text-xs font-bold uppercase text-[#555555]">Course Visibility</label>
                <select
                  value={form.visibility}
                  onChange={(e) => setForm({ ...form, visibility: e.target.value })}
                  className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-4 py-2.5 text-sm font-semibold dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                >
                  <option value="PUBLIC">Public Course (Visible in Student Catalog)</option>
                  <option value="PRIVATE">Private Course (Only Invited / Enrolled Students)</option>
                </select>
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-bold uppercase text-[#555555]">Enrollment Mode</label>
                <select
                  value={form.enrollmentMode}
                  onChange={(e) => setForm({ ...form, enrollmentMode: e.target.value })}
                  className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-4 py-2.5 text-sm font-semibold dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                >
                  <option value="OPEN">Open Enrollment (Instant Self-Enroll)</option>
                  <option value="INVITE_ONLY">Invite-Only / Request Approval</option>
                </select>
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-bold uppercase text-[#555555]">Course Start Date</label>
                <input
                  type="datetime-local"
                  value={form.startDate}
                  onChange={(e) => setForm({ ...form, startDate: e.target.value })}
                  className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-4 py-2.5 text-sm font-semibold dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                />
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-bold uppercase text-[#555555]">Course End Date</label>
                <input
                  type="datetime-local"
                  value={form.endDate}
                  onChange={(e) => setForm({ ...form, endDate: e.target.value })}
                  className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-4 py-2.5 text-sm font-semibold dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                />
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-bold uppercase text-[#555555]">Enrollment Limit (blank = unlimited)</label>
                <input
                  type="number"
                  min={1}
                  value={form.enrollmentLimit}
                  onChange={(e) => setForm({ ...form, enrollmentLimit: e.target.value })}
                  placeholder="Unlimited"
                  className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-4 py-2.5 text-sm font-semibold dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                />
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-bold uppercase text-[#555555]">Completion Criteria</label>
                <select
                  value={form.completionCriteria}
                  onChange={(e) => setForm({ ...form, completionCriteria: e.target.value })}
                  className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-4 py-2.5 text-sm font-semibold dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                >
                  <option value="ALL_LESSONS">Complete Lessons (%)</option>
                  <option value="PASS_QUIZZES">Pass Required Course Quizzes</option>
                  <option value="BOTH">Complete Lessons AND Pass Required Quizzes</option>
                </select>
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-bold uppercase text-[#555555]">Minimum Lesson Completion %</label>
                <input
                  type="number"
                  min={1}
                  max={100}
                  value={form.minCompletionPercent}
                  onChange={(e) => setForm({ ...form, minCompletionPercent: e.target.value })}
                  className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-4 py-2.5 text-sm font-semibold dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                />
              </div>

              <div className="flex flex-col justify-center rounded-2xl border border-[#E5E7EB] bg-[#F8F9FC] p-4 dark:border-slate-700 dark:bg-slate-800">
                <label className="flex cursor-pointer items-center justify-between gap-3">
                  <div>
                    <p className="text-sm font-extrabold text-[#171717] dark:text-white">Certificate Eligibility</p>
                    <p className="text-xs text-[#555555] dark:text-slate-400">Auto-issue verified PDF certificate upon completion</p>
                  </div>
                  <input
                    type="checkbox"
                    checked={form.certificateEnabled}
                    onChange={(e) => setForm({ ...form, certificateEnabled: e.target.checked })}
                    className="h-5 w-5 accent-[#86198F]"
                  />
                </label>
              </div>
            </div>
          </div>
        )}

        {/* STEP 6: PREVIEW AND PUBLISH */}
        {step === 6 && (
          <div className="space-y-6">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div>
                <h2 className="font-display text-lg font-extrabold text-[#171717] dark:text-white">
                  Step 6: Preview, Version History & Publish
                </h2>
                <p className="text-xs text-[#555555] dark:text-slate-400">
                  Review your course as a student sees it, save as draft, publish immediately, or schedule release.
                </p>
              </div>
              <Button variant="secondary" onClick={() => setStudentPreviewOpen(true)} className="gap-2">
                <Eye className="h-4 w-4 text-[#86198F]" />
                Student View Preview
              </Button>
            </div>

            {/* Course Summary Card */}
            <div className="grid gap-5 rounded-2xl border border-[#E5E7EB] bg-[#F8F9FC] p-5 md:grid-cols-[220px_1fr] dark:border-slate-700 dark:bg-slate-800/60">
              <img
                src={
                  resolveMediaUrl(form.thumbnail) ||
                  'https://images.unsplash.com/photo-1516321318423-f06f85e504b3?w=800&auto=format&fit=crop&q=80'
                }
                alt={form.title}
                className="h-36 w-full rounded-xl object-cover"
              />
              <div className="space-y-2">
                <div className="flex flex-wrap items-center gap-2">
                  <span className="rounded-full bg-[#86198F] px-2.5 py-0.5 text-[10px] font-bold text-white">
                    {form.level}
                  </span>
                  <span className="rounded-full bg-[#FF6B00]/15 px-2.5 py-0.5 text-[10px] font-bold text-[#FF6B00]">
                    {form.visibility} · {form.enrollmentMode}
                  </span>
                  <span className="rounded-full bg-white px-2.5 py-0.5 text-[10px] font-bold text-[#171717]">
                    {modules.length} Modules · {allLessons.length} Lessons · {assessments.length} Assessments
                  </span>
                </div>
                <h3 className="font-display text-xl font-extrabold text-[#171717] dark:text-white">{form.title}</h3>
                <p className="text-xs text-[#555555] dark:text-slate-300">{form.description || form.shortDescription}</p>
              </div>
            </div>

            {/* Version Note & Schedule */}
            <div className="grid gap-4 md:grid-cols-2">
              <div>
                <label className="mb-1.5 block text-xs font-bold uppercase text-[#555555]">Revision / Change Summary</label>
                <input
                  type="text"
                  value={form.changeSummary}
                  onChange={(e) => setForm({ ...form, changeSummary: e.target.value })}
                  placeholder="e.g., Added Kubernetes lab videos and final quiz"
                  className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-4 py-2.5 text-xs font-semibold dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                />
              </div>
              <div>
                <label className="mb-1.5 block text-xs font-bold uppercase text-[#555555]">Schedule Publication (Optional)</label>
                <div className="flex gap-2">
                  <input
                    type="datetime-local"
                    value={scheduleAt}
                    onChange={(e) => setScheduleAt(e.target.value)}
                    className="flex-1 rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 text-xs font-semibold dark:border-slate-700 dark:bg-slate-800 dark:text-white"
                  />
                  <Button variant="secondary" onClick={() => handlePublishAction({ schedule: true })} disabled={saving} className="gap-1.5 text-xs">
                    <Clock className="h-3.5 w-3.5 text-blue-600" />
                    Schedule
                  </Button>
                </div>
              </div>
            </div>

            {/* Publish Buttons */}
            <div className="flex flex-wrap items-center justify-end gap-3 border-t border-[#E5E7EB] pt-5 dark:border-slate-800">
              <Button variant="secondary" onClick={() => handlePublishAction({ saveAsDraft: true })} disabled={saving}>
                Save as Draft
              </Button>
              <Button
                onClick={() => handlePublishAction({ saveAsDraft: false, schedule: false })}
                disabled={saving}
                className="gap-2 bg-[#86198F] text-white hover:bg-[#701478]"
              >
                <Send className="h-4 w-4" />
                Publish Course Now
              </Button>
            </div>

            {/* Version History */}
            {versionHistory.length > 0 && (
              <div className="rounded-2xl border border-[#E5E7EB] p-4 dark:border-slate-700">
                <h3 className="flex items-center gap-2 text-xs font-extrabold uppercase tracking-wider text-[#555555]">
                  <History className="h-3.5 w-3.5 text-[#86198F]" />
                  Course Version History
                </h3>
                <div className="mt-3 space-y-2">
                  {versionHistory.map((v) => (
                    <div key={v.id} className="flex flex-wrap items-center justify-between gap-2 rounded-xl bg-[#F8F9FC] px-3.5 py-2 text-xs dark:bg-slate-800">
                      <div>
                        <span className="mr-2 font-extrabold text-[#86198F]">v{v.versionNumber}</span>
                        <span className="font-bold">{v.statusSnapshot}</span>
                        <span className="ml-2 text-[#555555] dark:text-slate-400">— {v.changeSummary}</span>
                      </div>
                      <span className="text-[11px] text-[#555555]">
                        {v.editedByName} · {v.createdAt ? new Date(v.createdAt).toLocaleString() : ''}
                      </span>
                    </div>
                  ))}
                </div>
              </div>
            )}
          </div>
        )}

        {/* Footer Step Navigation */}
        <div className="mt-8 flex items-center justify-between border-t border-[#E5E7EB] pt-5 dark:border-slate-800">
          <Button
            variant="secondary"
            disabled={step === 1}
            onClick={() => setStep((s) => Math.max(1, s - 1))}
            className="gap-1.5"
          >
            <ArrowLeft className="h-4 w-4" />
            Previous Step
          </Button>
          {step < 6 && (
            <Button
              onClick={() => handleStepChange(step + 1)}
              disabled={saving}
              className="gap-1.5 bg-[#FF6B00] text-white hover:bg-[#e55f00]"
            >
              {saving ? 'Saving...' : 'Save & Continue'}
              <ArrowRight className="h-4 w-4" />
            </Button>
          )}
        </div>
      </div>

      {/* Student View Preview Modal */}
      {studentPreviewOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4 backdrop-blur-sm">
          <div className="max-h-[90vh] w-full max-w-4xl overflow-y-auto rounded-3xl bg-white p-6 text-[#171717] shadow-2xl dark:bg-slate-900 dark:text-slate-100">
            <div className="flex items-center justify-between border-b border-[#E5E7EB] pb-4 dark:border-slate-800">
              <div>
                <span className="text-[10px] font-extrabold uppercase tracking-wider text-[#FF6B00]">Student View Preview</span>
                <h3 className="font-display text-xl font-extrabold">{form.title}</h3>
              </div>
              <button
                type="button"
                onClick={() => setStudentPreviewOpen(false)}
                className="rounded-xl p-2 hover:bg-slate-100 dark:hover:bg-slate-800"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="mt-5 grid gap-5 md:grid-cols-[260px_1fr]">
              <div className="space-y-3 rounded-2xl border border-[#E5E7EB] bg-[#F8F9FC] p-4 dark:border-slate-800 dark:bg-slate-800/50">
                <p className="text-xs font-extrabold uppercase text-[#86198F]">Syllabus ({modules.length} Modules)</p>
                {modules.map((m, idx) => (
                  <div key={m.id} className="space-y-1">
                    <p className="text-xs font-bold">{idx + 1}. {m.title}</p>
                    {(m.lessons || []).map((l) => (
                      <div key={l.id} className="flex items-center gap-2 rounded-lg bg-white px-2.5 py-1.5 text-[11px] dark:bg-slate-900">
                        <PlayCircle className="h-3.5 w-3.5 text-[#FF6B00]" />
                        <span className="truncate">{l.title}</span>
                      </div>
                    ))}
                  </div>
                ))}
              </div>

              <div className="space-y-4">
                <div className="rounded-2xl border border-[#E5E7EB] p-4 dark:border-slate-800">
                  <p className="text-xs font-bold uppercase text-[#555555]">About this course</p>
                  <p className="mt-1 text-sm">{form.description || form.shortDescription}</p>
                  {form.learningOutcomes && (
                    <div className="mt-3">
                      <p className="text-xs font-bold uppercase text-[#86198F]">What you will learn</p>
                      <p className="mt-1 whitespace-pre-line text-xs text-[#555555] dark:text-slate-300">{form.learningOutcomes}</p>
                    </div>
                  )}
                </div>
                {assessments.length > 0 && (
                  <div className="rounded-2xl border border-[#E5E7EB] p-4 dark:border-slate-800">
                    <p className="text-xs font-bold uppercase text-[#FF6B00]">Graded Assessments</p>
                    <ul className="mt-2 space-y-1.5 text-xs font-semibold">
                      {assessments.map((a) => (
                        <li key={a.id}>• {a.title} ({a.totalMarks} marks · Pass {a.passingPercent}%)</li>
                      ))}
                    </ul>
                  </div>
                )}
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
