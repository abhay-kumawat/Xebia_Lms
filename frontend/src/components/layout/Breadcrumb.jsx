'use client';

import { Link } from 'react-router-dom';
import { ChevronRight, Home } from 'lucide-react';
import { cn } from '@/utils';

export default function Breadcrumb({ items = [], homeHref = '/admin/dashboard' }) {
  return (
    <nav aria-label="Breadcrumb" className="flex items-center gap-1.5 overflow-x-auto text-sm scrollbar-thin">
      <Link
        to={homeHref}
        className="flex shrink-0 items-center gap-1 font-medium text-[#555555] transition-colors hover:text-[#86198F] dark:text-slate-400"
      >
        <Home className="h-3.5 w-3.5" />
        <span className="hidden sm:inline">Home</span>
      </Link>
      {items.map((item, i) => (
        <span key={i} className="flex shrink-0 items-center gap-1.5">
          <ChevronRight className="h-3.5 w-3.5 text-[#CBD5E1]" />
          {item.href && i < items.length - 1 ? (
            <Link
              to={item.href}
              className="max-w-[160px] truncate font-medium text-[#555555] transition-colors hover:text-[#86198F] sm:max-w-none dark:text-slate-400"
            >
              {item.label}
            </Link>
          ) : (
            <span
              className={cn(
                'max-w-[200px] truncate sm:max-w-none',
                i === items.length - 1
                  ? 'font-semibold text-[#171717] dark:text-slate-100'
                  : 'text-[#555555] dark:text-slate-400'
              )}
            >
              {item.label}
            </span>
          )}
        </span>
      ))}
    </nav>
  );
}
