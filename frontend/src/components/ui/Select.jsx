import { cn } from '@/utils';

export default function Select({ label, error, options = [], placeholder, className, ...props }) {
  return (
    <div className="space-y-1.5">
      {label && (
        <label className="block text-sm font-semibold text-[#171717] dark:text-slate-200">
          {label}
          {props.required && <span className="ml-0.5 text-red-500">*</span>}
        </label>
      )}
      <select
        className={cn(
          'w-full rounded-xl border border-[#E5E7EB] dark:border-slate-700 bg-white dark:bg-slate-900 px-3.5 py-2.5 text-sm appearance-none text-[#171717] dark:text-slate-100 outline-none transition-all',
          'hover:border-[#86198F]/40 focus:border-[#86198F] focus:ring-2 focus:ring-[#86198F]/15',
          error && 'border-red-400 focus:border-red-500',
          className
        )}
        {...props}
      >
        {placeholder && <option value="" className="dark:bg-slate-900">{placeholder}</option>}
        {options.map((opt) => (
          <option key={opt.value ?? opt} value={opt.value ?? opt} className="dark:bg-slate-900">
            {opt.label ?? opt}
          </option>
        ))}
      </select>
      {error && <p className="text-xs font-medium text-red-600 dark:text-red-400">{error}</p>}
    </div>
  );
}
