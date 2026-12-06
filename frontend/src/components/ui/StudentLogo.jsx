import { GraduationCap } from 'lucide-react';
import { cn } from '@/utils';

export default function StudentLogo({ className, iconOnly = false, size = 'md' }) {
  const boxSize = size === 'lg' || size === 'xl' ? 'h-11 w-11' : 'h-9 w-9';
  const iconSize = size === 'lg' || size === 'xl' ? 'h-6 w-6' : 'h-5 w-5';

  return (
    <div className={cn('inline-flex items-center gap-3 select-none', className)}>
      <div
        className={cn('flex shrink-0 items-center justify-center rounded-xl shadow-sm', boxSize)}
        style={{
          background: 'linear-gradient(135deg, #86198F 0%, #701478 100%)',
          boxShadow: '0 4px 12px rgba(134, 25, 143, 0.24)',
        }}
      >
        <GraduationCap className={cn('text-white', iconSize)} strokeWidth={2.2} />
      </div>

      {!iconOnly && (
        <div className="flex flex-col">
          <span className="font-display text-lg font-extrabold leading-tight tracking-tight text-[#86198F] dark:text-purple-400">
            xebia <span className="text-[#FF6B00]">academy</span>
          </span>
          <span className="text-[10px] font-bold uppercase tracking-[0.08em] text-[#555555] dark:text-slate-400">
            LMS PORTAL
          </span>
        </div>
      )}
    </div>
  );
}
