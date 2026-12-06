import React from 'react';
import { motion } from 'framer-motion';
import * as Icons from 'lucide-react';

const COLOR_SCHEMES = {
  purple: { bg: 'rgba(134, 25, 143, 0.10)', text: '#86198F', border: 'rgba(134, 25, 143, 0.18)' },
  teal:   { bg: 'rgba(1, 172, 159, 0.10)',  text: '#01AC9F', border: 'rgba(1, 172, 159, 0.18)' },
  emerald:{ bg: 'rgba(16, 185, 129, 0.10)', text: '#059669', border: 'rgba(16, 185, 129, 0.18)' },
  orange: { bg: 'rgba(255, 107, 0, 0.10)',  text: '#FF6B00', border: 'rgba(255, 107, 0, 0.18)' },
  plum:   { bg: 'rgba(134, 25, 143, 0.10)', text: '#86198F', border: 'rgba(134, 25, 143, 0.18)' },
  pink:   { bg: 'rgba(219, 39, 119, 0.10)', text: '#DB2777', border: 'rgba(219, 39, 119, 0.18)' },
};

export function StatCard({ title, value, trend, iconName, color = 'purple', index = 0 }) {
  const Icon = Icons[iconName] || Icons.BookOpen;
  const scheme = COLOR_SCHEMES[color] || COLOR_SCHEMES.purple;

  return (
    <motion.div
      initial={{ opacity: 0, y: 12 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ delay: index * 0.05, duration: 0.3 }}
      whileHover={{ y: -3, transition: { duration: 0.15 } }}
      className="group relative overflow-hidden rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-card transition-all duration-200 hover:border-[#86198F]/25 hover:shadow-card-hover dark:border-slate-800 dark:bg-slate-900"
    >
      <div className="flex items-start justify-between gap-2">
        <div
          className="inline-flex rounded-xl p-2.5 transition-transform duration-200 group-hover:scale-105"
          style={{
            backgroundColor: scheme.bg,
            color: scheme.text,
            border: `1px solid ${scheme.border}`,
          }}
        >
          <Icon className="h-5 w-5" />
        </div>

        {trend && (
          <span className="inline-flex items-center gap-1 rounded-full border border-[#E5E7EB] bg-[#F8F9FC] px-2.5 py-0.5 text-[11px] font-semibold text-[#555555] dark:border-slate-700 dark:bg-slate-800 dark:text-slate-300">
            <Icons.TrendingUp className="h-3 w-3 text-[#01AC9F]" />
            {trend}
          </span>
        )}
      </div>

      <div className="mt-4">
        <p className="text-[11px] font-bold uppercase tracking-wider text-[#555555] dark:text-slate-400">
          {title}
        </p>
        <p className="mt-1 font-display text-2xl font-extrabold tracking-tight text-[#171717] dark:text-white">
          {value}
        </p>
      </div>
    </motion.div>
  );
}
