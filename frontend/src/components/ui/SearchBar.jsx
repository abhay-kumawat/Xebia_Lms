'use client';

import { Search, X } from 'lucide-react';
import { cn } from '@/utils';

export default function SearchBar({ value, onChange, placeholder = 'Search...', className }) {
  return (
    <div className={cn('relative', className)}>
      <Search className="absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#555555] dark:text-slate-400" />
      <input
        type="search"
        value={value}
        onChange={(e) => onChange(e.target.value)}
        placeholder={placeholder}
        className="w-full rounded-xl border border-[#E5E7EB] dark:border-slate-700 bg-white dark:bg-slate-900 py-2.5 pl-10 pr-10 text-sm text-[#171717] dark:text-slate-100 placeholder:text-[#555555]/60 hover:border-[#86198F]/40 focus:border-[#86198F] focus:ring-2 focus:ring-[#86198F]/15 outline-none transition-all"
        aria-label={placeholder}
      />
      {value && (
        <button
          type="button"
          onClick={() => onChange('')}
          className="absolute right-3 top-1/2 -translate-y-1/2 rounded p-0.5 text-[#555555] dark:text-slate-400 hover:text-[#171717] dark:hover:text-slate-200 cursor-pointer"
          aria-label="Clear search"
        >
          <X className="h-4 w-4" />
        </button>
      )}
    </div>
  );
}
