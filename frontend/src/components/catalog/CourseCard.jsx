'use client';

import { Link, useNavigate } from 'react-router-dom';
import { motion } from 'framer-motion';
import { Pencil, Trash2, Globe, Clock, ChevronRight, Star } from 'lucide-react';
import { countCourseStats } from '@/utils';

function StatusPill({ children, color }) {
  const colors = {
    active:    'bg-[#01AC9F]/10 border-[#01AC9F]/25 text-[#0B7F76] dark:text-emerald-400',
    inactive:  'bg-slate-100 border-[#E5E7EB] text-[#555555] dark:bg-white/[0.05] dark:border-white/[0.08] dark:text-slate-400',
    published: 'bg-[#86198F]/10 border-[#86198F]/25 text-[#86198F] dark:text-purple-400',
    draft:     'bg-slate-100 border-[#E5E7EB] text-[#555555] dark:bg-white/[0.05] dark:border-white/[0.08] dark:text-slate-400',
    archived:  'bg-[#FF6B00]/10 border-[#FF6B00]/25 text-[#E65D00] dark:text-orange-400',
  };
  const cls = colors[color] || colors.draft;
  return (
    <span className={`inline-flex items-center gap-1 rounded-full border px-2.5 py-0.5 text-[10px] font-bold uppercase tracking-wider ${cls}`}>
      {children}
    </span>
  );
}

export default function CourseCard({ course, categoryName, categoryColor = '#86198F', onEdit, onDelete, isCurriculumView = false }) {
  const navigate = useNavigate();
  const stats = countCourseStats(course);
  const isPublished = course.status === 'published';
  const isActive = course.status !== 'archived';

  const isTeacher = window.location.pathname.startsWith('/teacher');
  const urlPrefix = isTeacher ? '/teacher' : '/admin';
  const targetUrl = `${urlPrefix}/courses/${course.id}/builder`;

  const handleCardClick = (e) => {
    if (e.target.closest('button') || e.target.closest('a')) {
      return;
    }
    navigate(targetUrl);
  };

  return (
    <motion.div
      whileHover={{ y: -4 }}
      onClick={handleCardClick}
      className="group flex h-full cursor-pointer flex-col overflow-hidden rounded-2xl border border-[#E5E7EB] bg-white shadow-card transition-all duration-200 hover:border-[#86198F]/35 hover:shadow-card-hover dark:border-slate-800 dark:bg-slate-900"
    >
      {/* Thumbnail */}
      <Link to={targetUrl} className="relative block bg-[#F8F9FC] dark:bg-slate-950" style={{ aspectRatio: '16/9' }}>
        {course.thumbnail ? (
          <img
            src={course.thumbnail}
            alt={course.title}
            className="h-full w-full object-cover transition-transform duration-300 group-hover:scale-105"
            style={{ aspectRatio: '16/9' }}
          />
        ) : (
          <div className="flex h-full w-full items-center justify-center bg-gradient-to-br from-[#86198F]/10 via-[#F8F9FC] to-[#FF6B00]/10 text-3xl">
            📘
          </div>
        )}
        {/* Featured star */}
        {(course.isFeatured || isPublished) && (
          <div className="absolute right-3 top-3 flex h-7 w-7 items-center justify-center rounded-full border border-[#FF6B00]/30 bg-white/95 text-xs shadow-sm">
            ⭐
          </div>
        )}
        {/* Tech icon bottom left */}
        <div className="absolute bottom-3 left-3 flex h-8 w-8 items-center justify-center overflow-hidden rounded-lg border border-[#E5E7EB] bg-white text-base shadow-sm dark:border-slate-700 dark:bg-slate-900">
          {(() => {
            const logoVal = course.logo || course.icon || '';
            if (logoVal) {
              if (logoVal.startsWith('http') || logoVal.startsWith('/') || logoVal.startsWith('data:') || logoVal.startsWith('blob:')) {
                const srcUrl = (logoVal.startsWith('/') && !logoVal.startsWith('/uploads/'))
                  ? `https://res.cloudinary.com${logoVal}`
                  : logoVal;
                return <img src={srcUrl} alt="icon" className="h-full w-full object-cover" />;
              }
            }
            return <span>{logoVal || '💻'}</span>;
          })()}
        </div>
      </Link>

      {/* Card body */}
      <div className="flex flex-1 flex-col gap-3 p-4.5">
        {/* Category + level tags */}
        <div className="flex flex-wrap items-center gap-2">
          <span
            className="rounded-full px-2.5 py-0.5 text-[10px] font-bold"
            style={{ backgroundColor: `${categoryColor}16`, color: categoryColor }}
          >
            {categoryName}
          </span>
          <span
            className="rounded-full px-2.5 py-0.5 text-[10px] font-bold text-white"
            style={{ backgroundColor: categoryColor }}
          >
            {course.difficulty || 'Intermediate'}
          </span>
        </div>

        {/* Title + slug */}
        <div>
          <Link
            to={targetUrl}
            className="block truncate font-display text-sm font-bold leading-snug text-[#171717] transition-colors hover:text-[#86198F] hover:underline dark:text-slate-100 dark:hover:text-purple-400"
          >
            {course.title}
          </Link>
          <p className="mt-0.5 truncate font-mono text-[10px] text-[#555555] dark:text-slate-400">/{course.slug}</p>
        </div>

        <div className="border-t border-[#E5E7EB] dark:border-slate-800" />

        {/* Meta stats */}
        <div className="flex flex-wrap items-center gap-3.5 text-xs font-medium text-[#555555] dark:text-slate-400">
          <span className="flex items-center gap-1.5">
            <Globe className="h-3.5 w-3.5 text-[#86198F]" />
            {course.language || 'English'}
          </span>
          <span className="flex items-center gap-1.5">
            <Clock className="h-3.5 w-3.5 text-[#FF6B00]" />
            {course.duration || '—'}
          </span>
          <span className="flex items-center gap-1.5">
            📦 {stats.moduleCount} Modules
          </span>
        </div>

        {/* Status pills + action buttons */}
        <div className="mt-auto flex items-center gap-2 pt-2">
          <StatusPill color={isActive ? 'active' : 'inactive'}>
            {isActive ? 'Active' : 'Inactive'}
          </StatusPill>
          <StatusPill color={isPublished ? 'published' : 'draft'}>
            {isPublished ? 'Published' : 'Draft'}
          </StatusPill>

          {isCurriculumView ? (
            <Link
              to={`/admin/courses/${course.id}/builder`}
              className="ml-auto flex items-center gap-0.5 text-xs font-bold text-[#86198F] hover:underline"
            >
              Manage →
            </Link>
          ) : (
            <div className="ml-auto flex items-center gap-1.5">
              {onEdit && (
                <button
                  type="button"
                  onClick={(e) => { e.preventDefault(); onEdit(course); }}
                  className="flex h-7 w-7 items-center justify-center rounded-lg border border-[#E5E7EB] bg-white hover:border-[#86198F]/40 hover:bg-[#86198F]/5 dark:border-slate-700 dark:bg-slate-800 cursor-pointer"
                  title="Edit"
                >
                  <Pencil className="h-3.5 w-3.5 text-[#86198F]" />
                </button>
              )}
              {onDelete && (
                <button
                  type="button"
                  onClick={(e) => { e.preventDefault(); onDelete(course); }}
                  className="flex h-7 w-7 items-center justify-center rounded-lg border border-[#E5E7EB] bg-white hover:border-[#FF6B00]/40 hover:bg-[#FF6B00]/10 dark:border-slate-700 dark:bg-slate-800 cursor-pointer"
                  title="Delete"
                >
                  <Trash2 className="h-3.5 w-3.5 text-[#FF6B00]" />
                </button>
              )}
              <Link
                to={targetUrl}
                className="ml-1 flex items-center gap-0.5 text-xs font-semibold text-[#555555] hover:text-[#86198F] dark:text-slate-300"
              >
                Open <ChevronRight className="h-3 w-3" />
              </Link>
            </div>
          )}
        </div>
      </div>
    </motion.div>
  );
}

export function CourseRow({ course, index, categoryName, categoryColor = '#86198F', onEdit, onDelete }) {
  const isPublished = course.status === 'published';
  const isActive    = course.status !== 'archived';
  const isFeatured  = course.isFeatured || isPublished;

  return (
    <tr className="border-b border-[#E5E7EB] dark:border-slate-800 transition-colors hover:bg-[#F8F9FC] dark:hover:bg-slate-800/50">
      <td className="px-4 py-4 text-sm text-[#555555] dark:text-slate-400">{index}</td>
      <td className="px-4 py-4">
        <Link to={`/admin/courses/${course.id}/builder`} className="flex items-center gap-3">
          <img
            src={course.thumbnail}
            alt=""
            className="h-10 w-14 shrink-0 rounded-lg border border-[#E5E7EB] bg-[#F8F9FC] object-cover"
          />
          <div className="min-w-0">
            <p className="truncate text-sm font-semibold text-[#171717] dark:text-slate-100 hover:text-[#86198F] hover:underline">{course.title}</p>
            <p className="truncate font-mono text-xs text-[#555555] dark:text-slate-400">{course.slug}</p>
          </div>
        </Link>
      </td>
      <td className="px-4 py-4">
        <span
          className="rounded-full px-2.5 py-1 text-xs font-semibold"
          style={{ backgroundColor: `${categoryColor}18`, color: categoryColor }}
        >
          {categoryName}
        </span>
      </td>
      <td className="px-4 py-4">
        <span
          className="rounded-full px-2.5 py-1 text-xs font-semibold text-white"
          style={{ backgroundColor: categoryColor }}
        >
          {course.difficulty || 'Intermediate'}
        </span>
      </td>
      <td className="px-4 py-4 text-sm text-[#555555] dark:text-slate-400">{course.language || 'English'}</td>
      <td className="px-4 py-4 text-sm text-[#555555] dark:text-slate-400">{course.duration || '—'}</td>
      <td className="px-4 py-4">
        <div className="flex flex-wrap gap-1.5">
          <StatusPill color={isActive ? 'active' : 'inactive'}>{isActive ? 'Active' : 'Inactive'}</StatusPill>
          <StatusPill color={isPublished ? 'published' : 'draft'}>{isPublished ? 'Published' : 'Draft'}</StatusPill>
        </div>
      </td>
      <td className="px-4 py-4">
        <Star className={`h-4 w-4 ${isFeatured ? 'fill-amber-400 text-amber-400' : 'text-[#E5E7EB]'}`} />
      </td>
      <td className="px-4 py-4">
        <div className="flex gap-1.5">
          <button
            type="button"
            onClick={() => onEdit(course)}
            className="flex h-7 w-7 items-center justify-center rounded-lg border border-[#E5E7EB] bg-white hover:bg-[#F8F9FC] dark:border-slate-700 dark:bg-slate-800 cursor-pointer"
          >
            <Pencil className="h-3.5 w-3.5 text-[#86198F]" />
          </button>
          <button
            type="button"
            onClick={() => onDelete(course)}
            className="flex h-7 w-7 items-center justify-center rounded-lg border border-[#E5E7EB] bg-white hover:bg-[#FF6B00]/10 dark:border-slate-700 dark:bg-slate-800 cursor-pointer"
          >
            <Trash2 className="h-3.5 w-3.5 text-[#FF6B00]" />
          </button>
        </div>
      </td>
    </tr>
  );
}
