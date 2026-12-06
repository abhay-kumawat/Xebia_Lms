import { cn } from '@/utils';

export default function Input({ label, error, className, ...props }) {
  return (
    <div className="space-y-1.5">
      {label && (
        <label className="block text-sm font-semibold text-[#171717] dark:text-slate-200">
          {label}
          {props.required && <span className="ml-0.5 text-red-500">*</span>}
        </label>
      )}
      <input
        className={cn(
          'w-full rounded-xl border border-[#E5E7EB] dark:border-slate-700 bg-white dark:bg-slate-900 px-3.5 py-2.5 text-sm text-[#171717] dark:text-slate-100',
          'placeholder:text-[#555555]/60 transition-all outline-none',
          'hover:border-[#86198F]/40 focus:border-[#86198F] focus:ring-2 focus:ring-[#86198F]/15',
          error && 'border-red-400 focus:border-red-500 focus:ring-red-200',
          className
        )}
        {...props}
      />
      {error && <p className="text-xs font-medium text-red-600 dark:text-red-400">{error}</p>}
    </div>
  );
}
