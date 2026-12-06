'use client';

import { cn } from '@/utils';

export default function PageHeader({ title, subtitle, description, action, className }) {
  const sub = subtitle || description;
  return (
    <div className={cn('flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between', className)}>
      <div>
        <h1 className="font-display text-2xl font-extrabold tracking-tight text-[#171717] lg:text-[1.75rem] dark:text-slate-50">
          {title}
        </h1>
        {sub && (
          <p className="mt-1 text-sm text-[#555555] dark:text-slate-400">{sub}</p>
        )}
      </div>
      {action && <div className="shrink-0">{action}</div>}
    </div>
  );
}
