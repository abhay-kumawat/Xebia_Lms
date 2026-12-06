'use client';

import { motion } from 'framer-motion';
import { Pencil, Trash2, BookOpen, Users } from 'lucide-react';

function slugify(name) {
  return (name || 'category').toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');
}

/** Status badge matching Xebia design system */
function StatusBadge({ status }) {
  const isActive = status === 'active';
  return (
    <span
      className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-[10px] font-bold uppercase tracking-wider ${
        isActive
          ? 'bg-[#01AC9F]/10 text-[#0B7F76] border-[#01AC9F]/25 dark:text-emerald-400'
          : 'bg-slate-100 text-[#555555] border-[#E5E7EB] dark:bg-white/[0.05] dark:text-slate-400 dark:border-white/[0.08]'
      }`}
    >
      {isActive ? 'Active' : 'Inactive'}
    </span>
  );
}

export default function CategoryCard({ category, courseCount, onEdit, onDelete, onView }) {
  const color = category.color || '#86198F';
  const studentCount = category.studentCount ?? Math.max((courseCount ?? 0) * 120, 0);
  const slug = slugify(category.name);

  return (
    <motion.div
      whileHover={{ y: -4 }}
      onClick={() => onView(category)}
      className="group relative cursor-pointer overflow-hidden rounded-2xl border border-[#E5E7EB] bg-white shadow-card transition-all duration-200 hover:border-[#86198F]/35 hover:shadow-card-hover dark:border-slate-800 dark:bg-slate-900"
    >
      {/* Top color accent bar */}
      <div className="h-1.5 w-full" style={{ backgroundColor: color }} />

      <div className="p-5">
        {/* Icon + Status badge */}
        <div className="mb-4 flex items-start justify-between">
          <div className="flex h-12 w-12 items-center justify-center overflow-hidden rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] text-2xl dark:border-slate-700 dark:bg-slate-800">
            {category.icon && (category.icon.startsWith('http') || category.icon.startsWith('/') || category.icon.startsWith('data:') || category.icon.startsWith('blob:')) ? (
              <img src={category.icon} alt={category.name} className="h-full w-full object-cover" />
            ) : (
              category.icon || '💻'
            )}
          </div>
          <StatusBadge status={category.deletedAt ? 'inactive' : (category.status || 'active')} />
        </div>

        {/* Name + slug */}
        <div className="mb-2">
          <p className="font-display text-sm font-bold text-[#171717] transition-colors group-hover:text-[#86198F] dark:text-slate-100">{category.name}</p>
          <p className="mt-0.5 font-mono text-[10px] text-[#555555] dark:text-slate-400">/{slug}</p>
        </div>

        {/* Description */}
        <p
          className="mb-4 text-xs leading-relaxed text-[#555555] dark:text-slate-400"
          style={{
            display: '-webkit-box',
            WebkitLineClamp: 2,
            WebkitBoxOrient: 'vertical',
            overflow: 'hidden',
          }}
        >
          {category.description || 'No description provided.'}
        </p>

        {/* Stats row */}
        <div className="mb-4 flex items-center gap-3.5 text-xs font-semibold text-[#555555] dark:text-slate-400">
          <span className="flex items-center gap-1.5">
            <BookOpen className="h-3.5 w-3.5 text-[#86198F]" />
            {(courseCount ?? category.courseCount ?? 0)} courses
          </span>
          <span className="flex items-center gap-1.5">
            <Users className="h-3.5 w-3.5 text-[#FF6B00]" />
            {studentCount.toLocaleString()} enrolled
          </span>
        </div>

        {/* Footer: color swatch + action buttons */}
        <div
          className="flex items-center justify-between border-t border-[#E5E7EB] pt-3 dark:border-slate-800"
          onClick={(e) => e.stopPropagation()}
        >
          <div className="flex items-center gap-1.5">
            <div className="h-3 w-3 rounded-full" style={{ backgroundColor: color }} />
            <span className="font-mono text-[10px] font-semibold text-[#555555] dark:text-slate-400">{color.toUpperCase()}</span>
          </div>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={(e) => { e.stopPropagation(); onEdit(category); }}
              className="flex h-7 w-7 items-center justify-center rounded-lg border border-[#E5E7EB] bg-white hover:border-[#86198F]/40 hover:bg-[#86198F]/5 dark:border-slate-700 dark:bg-slate-800 cursor-pointer"
              title="Edit"
            >
              <Pencil className="h-3 w-3 text-[#86198F]" />
            </button>
            <button
              type="button"
              onClick={(e) => { e.stopPropagation(); onDelete(category); }}
              className="flex h-7 w-7 items-center justify-center rounded-lg border border-[#E5E7EB] bg-white hover:border-[#FF6B00]/40 hover:bg-[#FF6B00]/10 dark:border-slate-700 dark:bg-slate-800 cursor-pointer"
              title="Delete"
            >
              <Trash2 className="h-3 w-3 text-[#FF6B00]" />
            </button>
          </div>
        </div>
      </div>
    </motion.div>
  );
}

export function CategoryRow({ category, courseCount, onEdit, onDelete, onView }) {
  const color = category.color || '#86198F';
  const slug = slugify(category.name);

  return (
    <tr className="border-b border-[#E5E7EB] dark:border-slate-800 transition-colors hover:bg-[#F8F9FC] dark:hover:bg-slate-800/50">
      <td className="px-4 py-3">
        <button type="button" onClick={() => onView(category)} className="flex items-center gap-2.5 text-left cursor-pointer">
          <span
            className="flex h-9 w-9 items-center justify-center rounded-xl text-base overflow-hidden"
            style={{ backgroundColor: `${color}18`, border: `1.5px solid ${color}30` }}
          >
            {category.icon && (category.icon.startsWith('http') || category.icon.startsWith('/') || category.icon.startsWith('data:') || category.icon.startsWith('blob:')) ? (
              <img src={category.icon} alt={category.name} className="w-full h-full object-cover" />
            ) : (
              category.icon || '💻'
            )}
          </span>
          <div>
            <p className="text-sm font-semibold text-[#171717] dark:text-slate-100">{category.name}</p>
            <p className="font-mono text-xs text-[#555555] dark:text-slate-400">{slug}</p>
          </div>
        </button>
      </td>
      <td className="max-w-xs truncate px-4 py-3 text-xs text-[#555555] dark:text-slate-400">{category.description}</td>
      <td className="px-4 py-3 text-sm font-semibold text-[#171717] dark:text-slate-200">{courseCount ?? 0}</td>
      <td className="px-4 py-3">
        <StatusBadge status={category.status} />
      </td>
      <td className="px-4 py-3">
        <div className="flex gap-1.5">
          <button
            type="button"
            onClick={() => onEdit(category)}
            className="flex h-7 w-7 items-center justify-center rounded-lg border border-[#E5E7EB] bg-white hover:bg-[#F8F9FC] dark:border-slate-700 dark:bg-slate-800 cursor-pointer"
          >
            <Pencil className="h-3 w-3 text-[#86198F]" />
          </button>
          <button
            type="button"
            onClick={() => onDelete(category)}
            className="flex h-7 w-7 items-center justify-center rounded-lg border border-[#E5E7EB] bg-white hover:bg-[#FF6B00]/10 dark:border-slate-700 dark:bg-slate-800 cursor-pointer"
          >
            <Trash2 className="h-3 w-3 text-[#FF6B00]" />
          </button>
        </div>
      </td>
    </tr>
  );
}
