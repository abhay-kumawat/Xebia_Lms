import React, { useState } from 'react';

export function ReadinessGaugeRing({ score = 0, label = 'Readiness Index', size = 128 }) {
  const safeScore = Math.max(0, Math.min(100, Number(score) || 0));
  const strokeWidth = 10;
  const radius = (size - strokeWidth) / 2;
  const circumference = radius * 2 * Math.PI;
  const offset = circumference - (safeScore / 100) * circumference;

  const strokeColor =
    safeScore >= 75 ? '#10B981' : safeScore >= 55 ? '#FF6B00' : '#86198F';

  return (
    <div className="flex flex-col items-center">
      <div className="relative" style={{ width: size, height: size }}>
        <svg width={size} height={size} className="-rotate-90">
          <circle
            cx={size / 2}
            cy={size / 2}
            r={radius}
            stroke="currentColor"
            className="text-slate-200 dark:text-slate-800"
            strokeWidth={strokeWidth}
            fill="transparent"
          />
          <circle
            cx={size / 2}
            cy={size / 2}
            r={radius}
            stroke={strokeColor}
            strokeWidth={strokeWidth}
            strokeDasharray={circumference}
            strokeDashoffset={offset}
            strokeLinecap="round"
            fill="transparent"
            className="transition-all duration-700"
          />
        </svg>
        <div className="absolute inset-0 flex flex-col items-center justify-center">
          <span className="font-display text-2xl font-extrabold text-[#171717] dark:text-white">
            {Math.round(safeScore)}%
          </span>
          <span className="text-[10px] font-bold uppercase tracking-wider text-[#555555] dark:text-slate-400">
            Score
          </span>
        </div>
      </div>
      <span className="mt-2 text-xs font-extrabold text-[#171717] dark:text-slate-200">{label}</span>
    </div>
  );
}

export function TopicMasteryBarChart({ topics = [], title = 'Topic & Category Mastery' }) {
  const [hoveredIdx, setHoveredIdx] = useState(null);

  return (
    <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
      <div className="flex items-center justify-between">
        <div>
          <h3 className="font-display text-base font-extrabold text-[#171717] dark:text-white">{title}</h3>
          <p className="text-xs text-[#555555] dark:text-slate-400">
            Hover bars to inspect quiz vs course progress breakdown
          </p>
        </div>
        <div className="flex items-center gap-2 text-[10px] font-bold">
          <span className="inline-flex items-center gap-1"><span className="h-2 w-2 rounded-full bg-emerald-500" />Strong (&ge;75%)</span>
          <span className="inline-flex items-center gap-1"><span className="h-2 w-2 rounded-full bg-[#FF6B00]" />Developing</span>
          <span className="inline-flex items-center gap-1"><span className="h-2 w-2 rounded-full bg-red-500" />Weak (&lt;55%)</span>
        </div>
      </div>

      {topics.length === 0 ? (
        <div className="py-12 text-center text-xs font-semibold text-[#555555]">
          No course or assessment topic records yet.
        </div>
      ) : (
        <div className="mt-5 space-y-3.5">
          {topics.map((t, idx) => {
            const pct = Math.max(0, Math.min(100, Number(t.scorePercent) || 0));
            const barColor =
              t.strengthLabel === 'STRONG'
                ? 'bg-emerald-500'
                : t.strengthLabel === 'DEVELOPING'
                  ? 'bg-[#FF6B00]'
                  : 'bg-red-500';
            const hovered = hoveredIdx === idx;

            return (
              <div
                key={`${t.courseTitle}-${idx}`}
                onMouseEnter={() => setHoveredIdx(idx)}
                onMouseLeave={() => setHoveredIdx(null)}
                className="rounded-xl p-2 transition-colors hover:bg-[#F8F9FC] dark:hover:bg-slate-800/60"
              >
                <div className="mb-1 flex items-center justify-between text-xs">
                  <span className="truncate font-bold text-[#171717] dark:text-white">
                    {t.courseTitle || t.topicName}
                  </span>
                  <span className="ml-2 shrink-0 font-extrabold text-[#86198F] dark:text-purple-300">
                    {pct.toFixed(1)}%
                  </span>
                </div>
                <div className="h-2.5 w-full overflow-hidden rounded-full bg-slate-200 dark:bg-slate-800">
                  <div
                    className={`h-full rounded-full transition-all duration-500 ${barColor}`}
                    style={{ width: `${pct}%` }}
                  />
                </div>
                {hovered && (
                  <p className="mt-1.5 text-[11px] font-medium text-[#555555] dark:text-slate-400">
                    {t.explanation} · Quiz Avg: {t.quizAvgPercent}% · Course Progress: {t.courseProgressPercent}%
                  </p>
                )}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}

export function ProgressTrendChart({ points = [], title = 'Performance & Progress Over Time' }) {
  const [activeIdx, setActiveIdx] = useState(null);
  const width = 540;
  const height = 210;
  const padL = 38;
  const padR = 20;
  const padT = 20;
  const padB = 34;
  const chartW = width - padL - padR;
  const chartH = height - padT - padB;

  const coords = points.map((p, idx) => {
    const x = points.length === 1 ? padL + chartW / 2 : padL + (idx / (points.length - 1)) * chartW;
    const val = Math.max(0, Math.min(100, Number(p.scoreOrProgressPercent) || 0));
    const y = padT + chartH * (1 - val / 100);
    return { x, y, val, point: p };
  });

  const linePath =
    coords.length > 1
      ? coords.map((c, i) => `${i === 0 ? 'M' : 'L'} ${c.x} ${c.y}`).join(' ')
      : '';

  return (
    <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
      <div className="flex items-center justify-between">
        <div>
          <h3 className="font-display text-base font-extrabold text-[#171717] dark:text-white">{title}</h3>
          <p className="text-xs text-[#555555] dark:text-slate-400">
            Real chronological quiz scores &amp; course progress milestones
          </p>
        </div>
        {activeIdx !== null && coords[activeIdx] && (
          <span className="rounded-full bg-[#86198F]/10 px-3 py-1 text-[11px] font-bold text-[#86198F]">
            {coords[activeIdx].point.title}: {coords[activeIdx].val}%
          </span>
        )}
      </div>

      {points.length === 0 ? (
        <div className="py-12 text-center text-xs font-semibold text-[#555555]">
          Complete lessons or submit assessments to populate your timeline chart.
        </div>
      ) : (
        <div className="mt-3 w-full overflow-hidden">
          <svg viewBox={`0 0 ${width} ${height}`} className="h-auto w-full">
            {[0, 25, 50, 75, 100].map((tick) => {
              const y = padT + chartH * (1 - tick / 100);
              return (
                <g key={tick}>
                  <line x1={padL} y1={y} x2={width - padR} y2={y} stroke="#E5E7EB" strokeDasharray="4 4" />
                  <text x={padL - 6} y={y + 3} textAnchor="end" fontSize="10" fill="#555555">
                    {tick}%
                  </text>
                </g>
              );
            })}

            {linePath && (
              <path d={linePath} fill="none" stroke="#86198F" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" />
            )}

            {coords.map((c, idx) => (
              <g
                key={idx}
                onMouseEnter={() => setActiveIdx(idx)}
                onMouseLeave={() => setActiveIdx(null)}
                className="cursor-pointer"
              >
                <circle
                  cx={c.x}
                  cy={c.y}
                  r={activeIdx === idx ? 7 : 5}
                  fill={c.point.eventType === 'QUIZ' ? '#FF6B00' : '#86198F'}
                  stroke="#FFFFFF"
                  strokeWidth="2"
                />
                <text x={c.x} y={height - 10} textAnchor="middle" fontSize="9.5" fill="#555555">
                  {c.point.dateLabel}
                </text>
              </g>
            ))}
          </svg>
        </div>
      )}
    </div>
  );
}
