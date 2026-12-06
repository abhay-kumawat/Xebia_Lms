import { cn } from '@/utils';

const variants = {
  primary: 'bg-[#86198F] text-white hover:bg-[#701478] shadow-sm shadow-[#86198F]/20 hover:shadow-md hover:shadow-[#86198F]/25 hover:-translate-y-0.5',
  secondary: 'bg-[#01AC9F] text-white hover:bg-[#0B7F76] shadow-sm shadow-[#01AC9F]/20 hover:-translate-y-0.5',
  cta: 'bg-[#FF6B00] text-white hover:bg-[#E65D00] shadow-sm shadow-[#FF6B00]/25 hover:shadow-md hover:shadow-[#FF6B00]/30 hover:-translate-y-0.5',
  purple: 'bg-[#86198F] text-white hover:bg-[#701478] shadow-sm shadow-[#86198F]/20 hover:-translate-y-0.5',
  outline: 'border border-[#E5E7EB] bg-white text-[#171717] hover:bg-[#F8F9FC] hover:border-[#86198F]/40 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-100 dark:hover:bg-slate-800',
  ghost: 'text-[#555555] hover:bg-[#F8F9FC] hover:text-[#171717] dark:text-slate-300 dark:hover:bg-slate-800 dark:hover:text-white',
  danger: 'bg-red-600 text-white hover:bg-red-700 shadow-sm shadow-red-600/20',
};

const sizes = {
  xs: 'h-7 px-2.5 text-xs gap-1',
  sm: 'h-8 px-3.5 text-xs gap-1.5',
  md: 'h-10 px-4.5 text-sm gap-2',
  lg: 'h-11 px-5.5 text-sm gap-2',
  icon: 'h-9 w-9 p-0',
};

export default function Button({
  children,
  variant = 'primary',
  size = 'md',
  className,
  loading,
  disabled,
  ...props
}) {
  return (
    <button
      type="button"
      className={cn(
        'inline-flex items-center justify-center rounded-xl font-semibold transition-all duration-200 cursor-pointer',
        'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#86198F]/40 focus-visible:ring-offset-1',
        'disabled:opacity-50 disabled:pointer-events-none active:translate-y-0',
        variants[variant] || variants.primary,
        sizes[size] || sizes.md,
        className
      )}
      disabled={disabled || loading}
      {...props}
    >
      {loading && (
        <span className="h-4 w-4 animate-spin rounded-full border-2 border-current border-t-transparent" />
      )}
      {children}
    </button>
  );
}
