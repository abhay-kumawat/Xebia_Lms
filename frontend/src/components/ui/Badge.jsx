import { cn } from '@/utils';

const colors = {
  teal:          'bg-[#01AC9F] text-white',
  orange:        'bg-[#FF6B00] text-white',
  purple:        'bg-[#86198F] text-white',
  plum:          'bg-[#86198F] text-white',
  slate:         'bg-slate-600 text-white',
  gray:          'bg-[#F8F9FC] text-[#555555] border border-[#E5E7EB]',
  amber:         'bg-amber-500 text-white',
  red:           'bg-red-600 text-white',
  green:         'bg-[#01AC9F] text-white',
  blue:          'bg-blue-600 text-white',
  'soft-teal':   'bg-[#01AC9F]/10 text-[#0B7F76]',
  'soft-orange': 'bg-[#FF6B00]/10 text-[#E65D00]',
  'soft-purple': 'bg-[#86198F]/10 text-[#86198F]',
  'soft-gray':   'bg-[#F8F9FC] text-[#555555]',
  'soft-plum':   'bg-[#86198F]/10 text-[#86198F]',
};

/** Generic badge */
export default function Badge({ children, color = 'gray', className, dot }) {
  return (
    <span
      className={cn(
        'inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-[11px] font-semibold',
        colors[color] || colors.gray,
        className
      )}
    >
      {dot && <span className="h-1.5 w-1.5 rounded-full bg-current opacity-80" />}
      {children}
    </span>
  );
}

/**
 * Status badge matching Xebia Academy design system.
 */
export function CourseStatusBadge({ status }) {
  const map = {
    active:    { label: 'Active',    bg: 'rgba(1, 172, 159, 0.12)', text: '#0B7F76' },
    inactive:  { label: 'Inactive',  bg: '#F3F4F6',                 text: '#555555' },
    published: { label: 'Published', bg: 'rgba(134, 25, 143, 0.12)', text: '#86198F' },
    draft:     { label: 'Draft',     bg: '#F3F4F6',                 text: '#555555' },
    in_review: { label: 'In Review', bg: 'rgba(245, 158, 11, 0.14)', text: '#B45309' },
    archived:  { label: 'Archived',  bg: 'rgba(255, 107, 0, 0.12)', text: '#E65D00' },
    completed: { label: 'Completed', bg: 'rgba(1, 172, 159, 0.12)', text: '#0B7F76' },
  };
  const cfg = map[status] || map.draft;
  return (
    <span
      className="inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-[11px] font-semibold"
      style={{ backgroundColor: cfg.bg, color: cfg.text }}
    >
      {cfg.label}
    </span>
  );
}

export function LevelBadge({ level }) {
  const map = {
    Beginner:               { bg: 'rgba(1, 172, 159, 0.12)', text: '#0B7F76' },
    Intermediate:           { bg: 'rgba(134, 25, 143, 0.12)', text: '#86198F' },
    Advanced:               { bg: 'rgba(255, 107, 0, 0.12)', text: '#E65D00' },
    Expert:                 { bg: '#F3F4F6',                  text: '#555555' },
    'Beginner to Advanced': { bg: 'rgba(134, 25, 143, 0.12)', text: '#86198F' },
  };
  const s = map[level] || { bg: '#F3F4F6', text: '#555555' };
  return (
    <span
      className="inline-flex items-center rounded-full px-2.5 py-0.5 text-[11px] font-semibold"
      style={{ backgroundColor: s.bg, color: s.text }}
    >
      {level}
    </span>
  );
}

export function CategoryBadge({ name, color = '#86198F' }) {
  return (
    <span
      className="inline-flex items-center gap-1.5 rounded-full border px-2.5 py-0.5 text-[11px] font-semibold"
      style={{ backgroundColor: `${color}14`, color, borderColor: `${color}33` }}
    >
      <span className="h-1.5 w-1.5 rounded-full" style={{ backgroundColor: color }} />
      {name}
    </span>
  );
}
