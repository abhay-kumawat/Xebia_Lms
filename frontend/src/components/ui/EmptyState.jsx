import { motion } from 'framer-motion';
import Button from './Button';

export default function EmptyState({
  icon: Icon,
  title,
  description,
  actionLabel,
  onAction,
  secondaryAction,
}) {
  return (
    <motion.div
      initial={{ opacity: 0, y: 12 }}
      animate={{ opacity: 1, y: 0 }}
      className="flex flex-col items-center justify-center rounded-2xl border-2 border-dashed border-[#E5E7EB] dark:border-slate-800 bg-white dark:bg-slate-900 px-6 py-16 text-center shadow-card transition-colors duration-300"
    >
      {Icon && (
        <div className="mb-4 flex h-16 w-16 items-center justify-center rounded-2xl bg-[#86198F]/10 dark:bg-purple-950/40 text-[#86198F] dark:text-purple-400">
          <Icon className="h-8 w-8" />
        </div>
      )}
      <h3 className="font-display text-lg font-bold text-[#171717] dark:text-slate-100">{title}</h3>
      {description && (
        <p className="mt-2 max-w-md text-sm text-[#555555] dark:text-slate-400">{description}</p>
      )}
      <div className="mt-6 flex gap-3">
        {actionLabel && onAction && (
          <Button onClick={onAction}>{actionLabel}</Button>
        )}
        {secondaryAction}
      </div>
    </motion.div>
  );
}
