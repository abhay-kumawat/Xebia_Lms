'use client';

import { motion } from 'framer-motion';
import { cn } from '@/utils';

const accentBar = {
  teal: 'bg-[#01AC9F]',
  orange: 'bg-[#FF6B00]',
  purple: 'bg-[#86198F]',
  pink: 'bg-[#DB2777]',
  plum: 'bg-[#86198F]',
};

const accentText = {
  teal: 'text-[#0B7F76]',
  orange: 'text-[#E65D00]',
  purple: 'text-[#86198F]',
  pink: 'text-[#DB2777]',
  plum: 'text-[#86198F]',
};

const accentChip = {
  teal: 'bg-[#01AC9F]/10 text-[#0B7F76]',
  orange: 'bg-[#FF6B00]/10 text-[#E65D00]',
  purple: 'bg-[#86198F]/10 text-[#86198F]',
  pink: 'bg-[#DB2777]/10 text-[#DB2777]',
  plum: 'bg-[#86198F]/10 text-[#86198F]',
};

export default function SectionCard({ icon: Icon, title, subtitle, accent = 'purple', actions, children, delay = 0, className }) {
  return (
    <motion.div
      initial={{ opacity: 0, y: 8 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ delay }}
      className={cn(
        'overflow-hidden rounded-2xl border border-[#E5E7EB] dark:border-slate-800 bg-white dark:bg-slate-900 shadow-card',
        className
      )}
    >
      <div className={cn('h-1.5 rounded-t-2xl', accentBar[accent] || accentBar.purple)} />
      <div className="p-5 sm:p-6">
        {(Icon || title) && (
          <div className="mb-4 flex items-center justify-between gap-3">
            <div className="flex items-center gap-3">
              {Icon && (
                <span className={cn('flex h-9 w-9 items-center justify-center rounded-xl shrink-0', accentChip[accent] || accentChip.purple)}>
                  <Icon className="h-4.5 w-4.5" />
                </span>
              )}
              <div>
                <h3 className={cn('font-display text-sm font-bold uppercase tracking-wide', accentText[accent] || accentText.purple)}>{title}</h3>
                {subtitle && <p className="mt-0.5 text-xs text-[#555555] dark:text-slate-400">{subtitle}</p>}
              </div>
            </div>
            {actions}
          </div>
        )}
        {children}
      </div>
    </motion.div>
  );
}
