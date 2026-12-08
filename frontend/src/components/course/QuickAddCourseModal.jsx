import React, { useEffect, useState } from 'react';
import { X, Youtube, Plus, Sparkles, BookOpen } from 'lucide-react';
import { coursePlatformService } from '@/services/coursePlatformService';
import { useToast } from '@/hooks/useToast';
import Button from '@/components/ui/Button';

export function getYoutubeEmbed(url) {
  if (!url) return null;
  const match = url.match(/(?:youtube\.com\/(?:[^/]+\/.+\/|(?:v|e(?:mbed)?)\/|.*[?&]v=)|youtu\.be\/)([^"&?/ ]{11})/);
  return match?.[1] ? `https://www.youtube.com/embed/${match[1]}` : null;
}

export default function QuickAddCourseModal({ open, onClose, onCreated }) {
  const [categories, setCategories] = useState([]);
  const [saving, setSaving] = useState(false);
  const [addingCat, setAddingCat] = useState(false);
  const [newCatName, setNewCatName] = useState('');
  const [savingCat, setSavingCat] = useState(false);
  const [form, setForm] = useState({
    title: '',
    categoryId: '',
    primaryKeyword: '',
    level: 'Intermediate',
    duration: '6h 00m',
    shortDescription: '',
    youtubeVideoUrl: '',
    videoLessonTitle: '',
    thumbnail: '',
    publishNow: true,
  });
  const { showToast } = useToast();

  useEffect(() => {
    if (!open) return;
    coursePlatformService.listCategories()
      .then((list) => {
        const cats = Array.isArray(list) ? list : [];
        setCategories(cats);
        if (cats.length > 0 && !form.categoryId) {
          setForm((prev) => ({ ...prev, categoryId: String(cats[0].id) }));
        }
      })
      .catch(() => {});
  }, [open]);

  if (!open) return null;

  const embedUrl = getYoutubeEmbed(form.youtubeVideoUrl);

  const handleQuickAddCategory = async () => {
    const trimmed = newCatName.trim();
    if (!trimmed) return;
    setSavingCat(true);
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
      }
      setNewCatName('');
      setAddingCat(false);
      showToast(`Category "${trimmed}" added!`, 'success');
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to add category', 'error');
    } finally {
      setSavingCat(false);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!form.title.trim() || !form.categoryId) return;
    setSaving(true);
    try {
      const created = await coursePlatformService.createCourse({
        title: form.title.trim(),
        categoryId: Number(form.categoryId),
        primaryKeyword: form.primaryKeyword.trim() || undefined,
        level: form.level,
        duration: form.duration || '6h 00m',
        shortDescription: form.shortDescription.trim(),
        description: form.shortDescription.trim() || `Structured course covering ${form.title.trim()} with YouTube video lectures.`,
        youtubeVideoUrl: form.youtubeVideoUrl.trim() || undefined,
        thumbnail: form.thumbnail.trim() || 'https://images.unsplash.com/photo-1516321318423-f06f85e504b3?w=900&auto=format&fit=crop&q=80',
        completionCriteria: 'ALL_LESSONS',
        certificateEnabled: true,
      });

      const courseId = created?.summary?.id;
      if (courseId) {
        const mod = await coursePlatformService.addModule(courseId, {
          title: `${form.primaryKeyword.trim() || form.title.trim()} Core Lessons`,
          description: 'Core curriculum module with video walkthrough.',
        });
        if (mod?.id) {
          if (form.youtubeVideoUrl.trim()) {
            await coursePlatformService.addLesson(courseId, mod.id, {
              title: form.videoLessonTitle.trim() || `${form.title.trim()} — Video Lecture`,
              description: form.shortDescription.trim() || 'YouTube instructional walkthrough',
              lessonType: 'YOUTUBE',
              durationMinutes: 25,
              contentUrl: form.youtubeVideoUrl.trim(),
              isPreview: true,
              isMandatory: true,
            });
          } else {
            await coursePlatformService.addLesson(courseId, mod.id, {
              title: `${form.title.trim()} — Overview`,
              lessonType: 'TEXT',
              durationMinutes: 15,
              textContent: form.shortDescription.trim() || 'Course introduction and learning objectives.',
              isMandatory: true,
            });
          }
        }
        if (form.publishNow) {
          await coursePlatformService.publishCourse(courseId, 'Published via Quick Course Creator');
        }
      }

      showToast(`Course "${form.title.trim()}" ${form.publishNow ? 'created and published' : 'saved as draft'}!`, 'success');
      setForm({
        title: '',
        categoryId: categories[0]?.id ? String(categories[0].id) : '',
        primaryKeyword: '',
        level: 'Intermediate',
        duration: '6h 00m',
        shortDescription: '',
        youtubeVideoUrl: '',
        videoLessonTitle: '',
        thumbnail: '',
        publishNow: true,
      });
      onCreated?.();
      onClose();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to create course', 'error');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4 backdrop-blur-sm">
      <div className="w-full max-w-2xl max-h-[90vh] overflow-y-auto rounded-2xl border border-[#E5E7EB] bg-white p-6 shadow-2xl dark:border-slate-800 dark:bg-slate-900">
        <div className="flex items-center justify-between border-b border-[#E5E7EB] pb-3 dark:border-slate-800">
          <div className="flex items-center gap-2">
            <Sparkles className="h-4 w-4 text-[#FF6B00]" />
            <h3 className="font-display text-lg font-extrabold text-[#171717] dark:text-white">
              Add Course with YouTube Video
            </h3>
          </div>
          <button type="button" onClick={onClose} className="rounded-lg p-1 text-[#555555] hover:bg-slate-100 dark:hover:bg-slate-800 cursor-pointer">
            <X className="h-4 w-4" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="mt-4 space-y-3.5 text-xs">
          <div className="grid gap-3 sm:grid-cols-2">
            <div>
              <label className="font-bold text-[#171717] dark:text-slate-200">Course Title *</label>
              <input
                type="text"
                required
                value={form.title}
                onChange={(e) => setForm({ ...form, title: e.target.value })}
                placeholder="e.g., System Design & Distributed Caching"
                className="mt-1 w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800"
              />
            </div>
            <div>
              <div className="flex items-center justify-between">
                <label className="font-bold text-[#171717] dark:text-slate-200">Subject / Category *</label>
                <button
                  type="button"
                  onClick={() => setAddingCat((v) => !v)}
                  className="inline-flex items-center gap-0.5 text-[11px] font-extrabold text-[#86198F] hover:text-[#FF6B00] cursor-pointer"
                >
                  <Plus className="h-3 w-3" /> {addingCat ? 'Cancel' : 'Add Category'}
                </button>
              </div>
              <select
                required
                value={form.categoryId}
                onChange={(e) => setForm({ ...form, categoryId: e.target.value })}
                className="mt-1 w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none dark:border-slate-700 dark:bg-slate-800"
              >
                {categories.length === 0 && <option value="">No categories — add one</option>}
                {categories.map((cat) => (
                  <option key={cat.id} value={cat.id}>{cat.name}</option>
                ))}
              </select>
              {addingCat && (
                <div className="mt-1.5 flex items-center gap-1.5">
                  <input
                    type="text"
                    value={newCatName}
                    onChange={(e) => setNewCatName(e.target.value)}
                    placeholder="Category name..."
                    className="flex-1 rounded-lg border border-[#86198F]/40 bg-white px-2.5 py-1.5 text-xs outline-none dark:border-slate-700 dark:bg-slate-800"
                  />
                  <Button
                    type="button"
                    size="sm"
                    disabled={savingCat || !newCatName.trim()}
                    onClick={handleQuickAddCategory}
                    className="bg-[#86198F] text-white text-[11px]"
                  >
                    {savingCat ? '...' : 'Save'}
                  </Button>
                </div>
              )}
            </div>
          </div>

          <div className="grid gap-3 sm:grid-cols-3">
            <div>
              <label className="font-bold text-[#171717] dark:text-slate-200">Sub-Topic / Skill Tag</label>
              <input
                type="text"
                value={form.primaryKeyword}
                onChange={(e) => setForm({ ...form, primaryKeyword: e.target.value })}
                placeholder="e.g., System Design"
                className="mt-1 w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none dark:border-slate-700 dark:bg-slate-800"
              />
            </div>
            <div>
              <label className="font-bold text-[#171717] dark:text-slate-200">Difficulty Level</label>
              <select
                value={form.level}
                onChange={(e) => setForm({ ...form, level: e.target.value })}
                className="mt-1 w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none dark:border-slate-700 dark:bg-slate-800"
              >
                <option value="Beginner">Beginner</option>
                <option value="Intermediate">Intermediate</option>
                <option value="Advanced">Advanced</option>
              </select>
            </div>
            <div>
              <label className="font-bold text-[#171717] dark:text-slate-200">Duration</label>
              <input
                type="text"
                value={form.duration}
                onChange={(e) => setForm({ ...form, duration: e.target.value })}
                placeholder="e.g., 6h 00m"
                className="mt-1 w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none dark:border-slate-700 dark:bg-slate-800"
              />
            </div>
          </div>

          <div>
            <label className="font-bold text-[#171717] dark:text-slate-200">Short Description *</label>
            <textarea
              rows={2}
              required
              value={form.shortDescription}
              onChange={(e) => setForm({ ...form, shortDescription: e.target.value })}
              placeholder="Summarize key skills and learning goals..."
              className="mt-1 w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 outline-none focus:border-[#86198F] dark:border-slate-700 dark:bg-slate-800"
            />
          </div>

          <div className="rounded-xl border border-red-200 bg-red-50/50 p-3.5 dark:border-red-900/40 dark:bg-red-950/20 space-y-2.5">
            <div className="flex items-center gap-1.5 font-extrabold text-red-700 dark:text-red-300">
              <Youtube className="h-4 w-4" />
              YouTube Video Lecture &amp; Course Preview
            </div>
            <div className="grid gap-2.5 sm:grid-cols-2">
              <input
                type="url"
                value={form.youtubeVideoUrl}
                onChange={(e) => setForm({ ...form, youtubeVideoUrl: e.target.value })}
                placeholder="https://www.youtube.com/watch?v=..."
                className="w-full rounded-xl border border-[#E5E7EB] bg-white px-3 py-2 outline-none dark:border-slate-700 dark:bg-slate-800"
              />
              <input
                type="text"
                value={form.videoLessonTitle}
                onChange={(e) => setForm({ ...form, videoLessonTitle: e.target.value })}
                placeholder="Video Lesson Title (optional)"
                className="w-full rounded-xl border border-[#E5E7EB] bg-white px-3 py-2 outline-none dark:border-slate-700 dark:bg-slate-800"
              />
            </div>
            {embedUrl && (
              <div className="overflow-hidden rounded-xl border border-[#E5E7EB] bg-black aspect-video">
                <iframe src={embedUrl} title="YouTube Preview" className="h-full w-full" allowFullScreen />
              </div>
            )}
          </div>

          <div className="flex flex-wrap items-center justify-between gap-3 pt-2">
            <label className="inline-flex items-center gap-2 font-bold cursor-pointer">
              <input
                type="checkbox"
                checked={form.publishNow}
                onChange={(e) => setForm({ ...form, publishNow: e.target.checked })}
                className="h-4 w-4 accent-[#86198F]"
              />
              Publish immediately to Course Catalog
            </label>

            <div className="flex gap-2">
              <Button type="button" variant="outline" onClick={onClose}>Cancel</Button>
              <Button type="submit" disabled={saving} className="gap-1.5 bg-[#86198F] text-white hover:bg-[#701478]">
                <Plus className="h-3.5 w-3.5" />
                {saving ? 'Creating...' : 'Save Course'}
              </Button>
            </div>
          </div>
        </form>
      </div>
    </div>
  );
}
