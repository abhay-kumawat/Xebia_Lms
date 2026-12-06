'use client';

import { motion } from 'framer-motion';

const ICON_COLORS = {
  purple: { bg: 'rgba(134, 25, 143, 0.10)', text: '#86198F' },
  teal:   { bg: 'rgba(1, 172, 159, 0.10)', text: '#01AC9F' },
  emerald:{ bg: 'rgba(16, 185, 129, 0.12)', text: '#059669' },
  blue:   { bg: 'rgba(59, 130, 246, 0.10)', text: '#2563EB' },
  orange: { bg: 'rgba(255, 107, 0, 0.10)', text: '#FF6B00' },
  plum:   { bg: 'rgba(134, 25, 143, 0.10)', text: '#86198F' },
  pink:   { bg: 'rgba(219, 39, 119, 0.10)', text: '#DB2777' },
};

export default function StatCard({ icon: Icon, label, title, description, value, color = 'purple', index = 0, className }) {
  const scheme = ICON_COLORS[color] || ICON_COLORS.purple;
  const displayLabel = label || title;

  return (
    <motion.div
      initial={{ opacity: 0, y: 8 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ delay: index * 0.04 }}
      whileHover={{ y: -2 }}
      className={`flex items-center gap-4 rounded-2xl border border-[#E5E7EB] bg-white p-4.5 shadow-card transition-all duration-200 hover:border-[#86198F]/25 hover:shadow-card-hover dark:border-slate-800 dark:bg-slate-900 ${className || ''}`}
    >
      {Icon && (
        <div
          className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl"
          style={{ backgroundColor: scheme.bg }}
        >
          <Icon className="h-5 w-5" style={{ color: scheme.text }} />
        </div>
      )}
      <div className="min-w-0 flex-1">
        <p className="font-display text-2xl font-extrabold leading-tight tracking-tight text-[#171717] dark:text-slate-100">
          {value}
        </p>
        {displayLabel && (
          <p className="mt-0.5 truncate text-xs font-medium text-[#555555] dark:text-slate-400">
            {displayLabel}
          </p>
        )}
        {description && (
          <p className="mt-0.5 truncate text-[11px] font-medium text-[#555555]/80 dark:text-slate-500">
            {description}
          </p>
        )}
      </div>
    </motion.div>
  );
}
