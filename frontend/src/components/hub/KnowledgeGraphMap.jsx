import React, { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { BookOpen, FileCheck2, AlertTriangle, ArrowRight, Network, Filter } from 'lucide-react';

const STATE_META = {
  MASTERED: {
    label: 'Mastered',
    badge: 'bg-emerald-100 text-emerald-700 border-emerald-200',
    stroke: '#10B981',
    bg: '#ECFDF5',
  },
  IN_PROGRESS: {
    label: 'In Progress',
    badge: 'bg-orange-100 text-[#FF6B00] border-orange-200',
    stroke: '#FF6B00',
    bg: '#FFF7ED',
  },
  NEEDS_IMPROVEMENT: {
    label: 'Needs Improvement',
    badge: 'bg-red-100 text-red-700 border-red-200',
    stroke: '#EF4444',
    bg: '#FEF2F2',
  },
  NOT_STARTED: {
    label: 'Not Started',
    badge: 'bg-slate-100 text-slate-600 border-slate-200',
    stroke: '#94A3B8',
    bg: '#F8FAFC',
  },
};

export default function KnowledgeGraphMap({ graph, readOnly = false }) {
  const [selectedNodeId, setSelectedNodeId] = useState(null);
  const [courseFilter, setCourseFilter] = useState('ALL');

  const courses = useMemo(() => {
    const map = new Map();
    (graph?.nodes || []).forEach((n) => {
      if (n.courseId) map.set(String(n.courseId), n.courseTitle || `Course #${n.courseId}`);
    });
    return Array.from(map.entries());
  }, [graph]);

  const filteredNodes = useMemo(() => {
    return (graph?.nodes || []).filter(
      (n) => courseFilter === 'ALL' || String(n.courseId) === courseFilter
    );
  }, [graph, courseFilter]);

  const filteredNodeIds = useMemo(() => new Set(filteredNodes.map((n) => n.id)), [filteredNodes]);

  const filteredEdges = useMemo(
    () =>
      (graph?.edges || []).filter(
        (e) => filteredNodeIds.has(e.prerequisiteTopicId) && filteredNodeIds.has(e.targetTopicId)
      ),
    [graph, filteredNodeIds]
  );

  // Compute DAG column depth for clean left-to-right prerequisite flow
  const layout = useMemo(() => {
    const depth = new Map();
    filteredNodes.forEach((n) => depth.set(n.id, 0));
    for (let pass = 0; pass < filteredNodes.length; pass++) {
      let changed = false;
      for (const e of filteredEdges) {
        const dP = depth.get(e.prerequisiteTopicId) ?? 0;
        const dT = depth.get(e.targetTopicId) ?? 0;
        if (dT <= dP) {
          depth.set(e.targetTopicId, dP + 1);
          changed = true;
        }
      }
      if (!changed) break;
    }

    const columns = new Map();
    filteredNodes.forEach((n) => {
      const col = Math.min(4, depth.get(n.id) ?? 0);
      if (!columns.has(col)) columns.set(col, []);
      columns.get(col).push(n);
    });

    const nodeW = 196;
    const nodeH = 74;
    const colGap = 250;
    const rowGap = 104;
    const positions = new Map();
    let maxRows = 1;
    const sortedCols = Array.from(columns.keys()).sort((a, b) => a - b);

    sortedCols.forEach((colIdx) => {
      const list = columns.get(colIdx);
      maxRows = Math.max(maxRows, list.length);
      list.forEach((node, rIdx) => {
        positions.set(node.id, {
          x: 24 + colIdx * colGap,
          y: 28 + rIdx * rowGap,
          w: nodeW,
          h: nodeH,
        });
      });
    });

    return {
      positions,
      width: Math.max(680, sortedCols.length * colGap + 40),
      height: Math.max(260, maxRows * rowGap + 30),
    };
  }, [filteredNodes, filteredEdges]);

  const selectedNode = useMemo(() => {
    if (!filteredNodes.length) return null;
    return filteredNodes.find((n) => n.id === selectedNodeId) || filteredNodes[0];
  }, [filteredNodes, selectedNodeId]);

  if (!graph || !(graph.nodes || []).length) {
    return (
      <div className="rounded-2xl border border-dashed border-[#E5E7EB] bg-white p-10 text-center dark:border-slate-800 dark:bg-slate-900">
        <Network className="mx-auto h-10 w-10 text-[#86198F]" />
        <p className="mt-3 text-sm font-extrabold text-[#171717] dark:text-white">
          No Knowledge Graph Topics Yet
        </p>
        <p className="mt-1 text-xs text-[#555555] dark:text-slate-400">
          Enroll in a published course or complete lessons and quizzes to generate your interactive concept map.
        </p>
      </div>
    );
  }

  return (
    <div className="space-y-5">
      {/* Legend + Filter */}
      <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[#E5E7EB] bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <div className="flex flex-wrap items-center gap-2 text-xs">
          {Object.entries(STATE_META).map(([k, meta]) => {
            const count =
              k === 'MASTERED'
                ? graph.masteredCount
                : k === 'IN_PROGRESS'
                  ? graph.inProgressCount
                  : k === 'NEEDS_IMPROVEMENT'
                    ? graph.needsImprovementCount
                    : graph.notStartedCount;
            return (
              <span key={k} className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-1 text-[11px] font-bold ${meta.badge}`}>
                <span className="h-2 w-2 rounded-full" style={{ backgroundColor: meta.stroke }} />
                {meta.label} ({count})
              </span>
            );
          })}
        </div>

        {courses.length > 1 && (
          <div className="flex items-center gap-2">
            <Filter className="h-3.5 w-3.5 text-[#555555]" />
            <select
              value={courseFilter}
              onChange={(e) => setCourseFilter(e.target.value)}
              className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-1.5 text-xs font-bold text-[#171717] outline-none dark:border-slate-700 dark:bg-slate-800 dark:text-white"
            >
              <option value="ALL">All Courses ({filteredNodes.length} nodes)</option>
              {courses.map(([cid, title]) => (
                <option key={cid} value={cid}>{title}</option>
              ))}
            </select>
          </div>
        )}
      </div>

      {/* Interactive Map + Node Inspector */}
      <div className="grid gap-5 lg:grid-cols-3">
        <div className="overflow-x-auto rounded-2xl border border-[#E5E7EB] bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900 lg:col-span-2">
          <svg
            viewBox={`0 0 ${layout.width} ${layout.height}`}
            style={{ minWidth: `${Math.min(layout.width, 640)}px`, width: '100%', height: 'auto' }}
          >
            <defs>
              <marker id="kg-arrow" markerWidth="8" markerHeight="6" refX="7" refY="3" orient="auto">
                <polygon points="0 0, 8 3, 0 6" fill="#86198F" opacity="0.65" />
              </marker>
            </defs>

            {/* Prerequisite Edges */}
            {filteredEdges.map((edge) => {
              const from = layout.positions.get(edge.prerequisiteTopicId);
              const to = layout.positions.get(edge.targetTopicId);
              if (!from || !to) return null;
              const x1 = from.x + from.w;
              const y1 = from.y + from.h / 2;
              const x2 = to.x;
              const y2 = to.y + to.h / 2;
              const mx = (x1 + x2) / 2;
              return (
                <path
                  key={edge.id}
                  d={`M ${x1} ${y1} C ${mx} ${y1}, ${mx} ${y2}, ${x2 - 4} ${y2}`}
                  fill="none"
                  stroke="#86198F"
                  strokeOpacity="0.45"
                  strokeWidth="2"
                  markerEnd="url(#kg-arrow)"
                />
              );
            })}

            {/* Concept Nodes */}
            {filteredNodes.map((node) => {
              const pos = layout.positions.get(node.id);
              if (!pos) return null;
              const meta = STATE_META[node.masteryState] || STATE_META.NOT_STARTED;
              const isSelected = selectedNode?.id === node.id;

              return (
                <g
                  key={node.id}
                  onClick={() => setSelectedNodeId(node.id)}
                  className="cursor-pointer"
                >
                  <rect
                    x={pos.x}
                    y={pos.y}
                    width={pos.w}
                    height={pos.h}
                    rx="14"
                    fill={meta.bg}
                    stroke={isSelected ? '#86198F' : meta.stroke}
                    strokeWidth={isSelected ? 3 : 1.75}
                  />
                  <text
                    x={pos.x + 12}
                    y={pos.y + 22}
                    className="fill-[#171717] text-[11px] font-extrabold"
                  >
                    {node.title.length > 24 ? `${node.title.slice(0, 22)}..` : node.title}
                  </text>
                  <text
                    x={pos.x + 12}
                    y={pos.y + 40}
                    className="fill-[#555555] text-[9.5px] font-semibold"
                  >
                    {(node.courseTitle || node.categoryName || '').slice(0, 26)}
                  </text>
                  <text
                    x={pos.x + 12}
                    y={pos.y + 58}
                    fill={meta.stroke}
                    className="text-[10px] font-extrabold"
                  >
                    {meta.label} · {Math.round(node.masteryScore || 0)}%
                  </text>
                </g>
              );
            })}
          </svg>
        </div>

        {/* Selected Node Details */}
        <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          {selectedNode && (
            <>
              <span className={`inline-flex rounded-full border px-2.5 py-0.5 text-[10px] font-extrabold uppercase ${(STATE_META[selectedNode.masteryState] || STATE_META.NOT_STARTED).badge}`}>
                {(STATE_META[selectedNode.masteryState] || STATE_META.NOT_STARTED).label}
              </span>
              <h3 className="mt-3 font-display text-base font-extrabold text-[#171717] dark:text-white">
                {selectedNode.title}
              </h3>
              <p className="mt-1 text-xs font-semibold text-[#86198F] dark:text-purple-300">
                {selectedNode.courseTitle || selectedNode.categoryName} · {selectedNode.skillTag}
              </p>
              <p className="mt-3 text-xs leading-relaxed text-[#555555] dark:text-slate-400">
                {selectedNode.summary || 'Course concept node synced with your curriculum.'}
              </p>

              <div className="mt-4 rounded-xl bg-[#F8F9FC] p-3 text-xs dark:bg-slate-800">
                <p className="font-bold text-[#171717] dark:text-white">
                  Mastery Score: {Math.round(selectedNode.masteryScore || 0)}%
                </p>
                <p className="mt-0.5 text-[11px] text-[#555555] dark:text-slate-400">
                  {selectedNode.evidenceNotes}
                </p>
              </div>

              {!readOnly && (
                <div className="mt-4 flex flex-col gap-2">
                  {selectedNode.lessonRoute && (
                    <Link
                      to={selectedNode.lessonRoute}
                      className="inline-flex items-center justify-between rounded-xl bg-[#86198F] px-3.5 py-2.5 text-xs font-bold text-white hover:bg-[#701478]"
                    >
                      <span className="inline-flex items-center gap-1.5">
                        <BookOpen className="h-3.5 w-3.5" />
                        Open Related Lesson
                      </span>
                      <ArrowRight className="h-3.5 w-3.5" />
                    </Link>
                  )}
                  {selectedNode.quizRoute && (
                    <Link
                      to={selectedNode.quizRoute}
                      className="inline-flex items-center justify-between rounded-xl border border-[#FF6B00] bg-orange-50 px-3.5 py-2.5 text-xs font-bold text-[#FF6B00] hover:bg-orange-100"
                    >
                      <span className="inline-flex items-center gap-1.5">
                        <FileCheck2 className="h-3.5 w-3.5" />
                        Practice Assessment
                      </span>
                      <ArrowRight className="h-3.5 w-3.5" />
                    </Link>
                  )}
                </div>
              )}
            </>
          )}
        </div>
      </div>

      {/* Prerequisite Recommendations for Weak Concepts */}
      {(graph.prerequisiteRecommendations || []).length > 0 && (
        <div className="rounded-2xl border border-amber-200 bg-amber-50/70 p-5 dark:border-amber-800/50 dark:bg-amber-950/20">
          <div className="flex items-center gap-2">
            <AlertTriangle className="h-4 w-4 text-[#FF6B00]" />
            <h4 className="font-display text-sm font-extrabold text-[#171717] dark:text-white">
              Recommended Prerequisite Foundations
            </h4>
          </div>
          <div className="mt-3 grid gap-3 md:grid-cols-2">
            {graph.prerequisiteRecommendations.map((rec, idx) => (
              <div key={`${rec.weakTopicId}-${rec.prerequisiteTopicId}-${idx}`} className="flex items-center justify-between gap-3 rounded-xl border border-amber-200 bg-white p-3 dark:border-slate-700 dark:bg-slate-900">
                <div>
                  <p className="text-xs font-extrabold text-[#171717] dark:text-white">
                    {rec.prerequisiteTitle} &rarr; {rec.weakTopicTitle}
                  </p>
                  <p className="mt-0.5 text-[11px] text-[#555555] dark:text-slate-400">{rec.reason}</p>
                </div>
                {!readOnly && rec.actionRoute && (
                  <Link
                    to={rec.actionRoute}
                    className="shrink-0 rounded-lg bg-[#FF6B00] px-2.5 py-1.5 text-[11px] font-bold text-white hover:bg-[#e55f00]"
                  >
                    Revise
                  </Link>
                )}
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}
