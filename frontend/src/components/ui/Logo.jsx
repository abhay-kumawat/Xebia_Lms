'use client';

import { GraduationCap } from 'lucide-react';
import { cn } from '@/utils';
import { useCatalog } from '@/hooks/useCatalog';

export default function Logo({ className, iconOnly = false, variant = 'light', subtitle = 'LMS PORTAL' }) {
  const isDark = variant === 'dark';
  let branding = null;

  try {
    const catalog = useCatalog();
    branding = catalog?.branding;
  } catch (e) {
    // Context may not be available outside CatalogProvider
  }

  const companyName = branding?.companyName || 'xebia academy';

  return (
    <div className={cn('inline-flex items-center gap-3 select-none', className)}>
      <div
        className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl shadow-sm"
        style={{
          background: 'linear-gradient(135deg, #86198F 0%, #701478 100%)',
          boxShadow: '0 4px 12px rgba(134, 25, 143, 0.24)',
        }}
      >
        <GraduationCap className="h-5 w-5 text-white" strokeWidth={2.2} />
      </div>

      {!iconOnly && (
        <div className="flex flex-col">
          <span
            className={cn(
              'font-display text-lg font-extrabold leading-tight tracking-tight',
              isDark ? 'text-white' : 'text-[#86198F]'
            )}
          >
            {companyName === 'xebia academy' || companyName === 'Xebia Academy' ? (
              <>
                xebia <span className="text-[#FF6B00]">academy</span>
              </>
            ) : (
              companyName
            )}
          </span>
          <span
            className={cn(
              'text-[10px] font-bold uppercase tracking-[0.08em]',
              isDark ? 'text-slate-400' : 'text-[#555555]'
            )}
          >
            {subtitle}
          </span>
        </div>
      )}
    </div>
  );
}
