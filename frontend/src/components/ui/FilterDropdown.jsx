'use client';

import { SlidersHorizontal } from 'lucide-react';
import { cn } from '@/utils';

export default function FilterDropdown({ label, value, options, onChange, className }) {
  return (
    <div className={cn('relative', className)}>
      <SlidersHorizontal className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#555555] dark:text-slate-400" />
      <select
        value={value}
        onChange={(e) => onChange(e.target.value)}
        aria-label={label}
        className="appearance-none rounded-xl border border-[#E5E7EB] dark:border-slate-700 bg-white dark:bg-slate-900 py-2.5 pl-10 pr-8 text-sm font-medium text-[#171717] dark:text-slate-100 hover:border-[#86198F]/40 focus:border-[#86198F] focus:ring-2 focus:ring-[#86198F]/15 outline-none transition-all cursor-pointer"
      >
        {options.map((opt) => (
          <option key={opt.value} value={opt.value} className="dark:bg-slate-900">{opt.label}</option>
        ))}
      </select>
    </div>
  );
}
