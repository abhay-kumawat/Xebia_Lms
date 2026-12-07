import React, { useState } from 'react';

export default function SkillRadarChart({ skills = [] }) {
  const [hoveredIdx, setHoveredIdx] = useState(null);
  const topSkills = skills.slice(0, 7);

  if (topSkills.length < 3) {
    return (
      <div className="flex flex-col items-center justify-center rounded-2xl border border-dashed border-[#E5E7EB] bg-[#F8F9FC] p-8 text-center dark:border-slate-700 dark:bg-slate-800/40">
        <p className="text-sm font-bold text-[#171717] dark:text-white">
          Multi-Axis Skill Radar
        </p>
        <p className="mt-1 max-w-xs text-xs text-[#555555] dark:text-slate-400">
          Complete or engage in at least 3 skill domains (courses, quizzes, assignments, or challenges) to unlock the multi-axis Skill Radar.
        </p>
        {topSkills.length > 0 && (
          <div className="mt-4 w-full space-y-2 text-left">
            {topSkills.map((s) => (
              <div key={s.skillName} className="flex items-center justify-between rounded-xl bg-white px-3 py-2 text-xs shadow-sm dark:bg-slate-900">
                <span className="font-bold">{s.skillName}</span>
                <span className="font-extrabold text-[#86198F]">{s.scorePercent}%</span>
              </div>
            ))}
          </div>
        )}
      </div>
    );
  }

  const size = 320;
  const cx = size / 2;
  const cy = size / 2;
  const maxR = 104;
  const levels = [25, 50, 75, 100];
  const n = topSkills.length;

  const pointAt = (idx, pct) => {
    const angle = (Math.PI * 2 * idx) / n - Math.PI / 2;
    const r = (Math.max(0, Math.min(100, pct)) / 100) * maxR;
    return {
      x: cx + r * Math.cos(angle),
      y: cy + r * Math.sin(angle),
    };
  };

  const dataPolygon = topSkills
    .map((s, idx) => {
      const p = pointAt(idx, s.scorePercent);
      return `${p.x.toFixed(1)},${p.y.toFixed(1)}`;
    })
    .join(' ');

  return (
    <div className="flex flex-col items-center">
      <svg viewBox={`0 0 ${size} ${size}`} className="w-full max-w-[340px]">
        {/* Concentric grid rings */}
        {levels.map((lvl) => {
          const pts = topSkills
            .map((_, idx) => {
              const p = pointAt(idx, lvl);
              return `${p.x.toFixed(1)},${p.y.toFixed(1)}`;
            })
            .join(' ');
          return (
            <polygon
              key={lvl}
              points={pts}
              fill="none"
              stroke="currentColor"
              className="text-slate-200 dark:text-slate-700"
              strokeWidth="1"
            />
          );
        })}

        {/* Axis lines */}
        {topSkills.map((_, idx) => {
          const outer = pointAt(idx, 100);
          return (
            <line
              key={idx}
              x1={cx}
              y1={cy}
              x2={outer.x}
              y2={outer.y}
              stroke="currentColor"
              className="text-slate-200 dark:text-slate-700"
              strokeWidth="1"
            />
          );
        })}

        {/* Radar area */}
        <polygon
          points={dataPolygon}
          fill="#86198F"
          fillOpacity="0.22"
          stroke="#86198F"
          strokeWidth="2.5"
        />

        {/* Vertices + Labels */}
        {topSkills.map((s, idx) => {
          const pt = pointAt(idx, s.scorePercent);
          const lbl = pointAt(idx, 122);
          const active = hoveredIdx === idx;
          return (
            <g
              key={s.skillName}
              onMouseEnter={() => setHoveredIdx(idx)}
              onMouseLeave={() => setHoveredIdx(null)}
              className="cursor-pointer"
            >
              <circle
                cx={pt.x}
                cy={pt.y}
                r={active ? 6 : 4.5}
                fill={active ? '#FF6B00' : '#86198F'}
                stroke="#FFFFFF"
                strokeWidth="2"
              />
              <text
                x={lbl.x}
                y={lbl.y}
                textAnchor="middle"
                dominantBaseline="middle"
                className="fill-[#171717] text-[10px] font-bold dark:fill-slate-200"
              >
                {s.skillName.length > 14 ? `${s.skillName.slice(0, 12)}..` : s.skillName}
              </text>
            </g>
          );
        })}
      </svg>

      {hoveredIdx !== null && topSkills[hoveredIdx] && (
        <div className="mt-2 rounded-xl border border-purple-200 bg-purple-50/80 px-3 py-2 text-center text-xs dark:border-purple-800 dark:bg-purple-950/40">
          <span className="font-extrabold text-[#86198F] dark:text-purple-300">
            {topSkills[hoveredIdx].skillName}: {topSkills[hoveredIdx].scorePercent}% ({topSkills[hoveredIdx].proficiencyLevel})
          </span>
          <p className="mt-0.5 text-[11px] text-[#555555] dark:text-slate-300">
            {topSkills[hoveredIdx].evidenceSummary}
          </p>
        </div>
      )}
    </div>
  );
}
