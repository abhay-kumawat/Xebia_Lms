import React, { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import {
  BrainCircuit, Award, Compass, Download, Flame,
  ArrowRight, Sparkles, Network, History, Trophy, Briefcase, Info,
  Bot, ExternalLink, TrendingUp
} from 'lucide-react';
import { intelligenceService } from '@/services/intelligenceService';
import { hubService } from '@/services/hubService';
import { useToast } from '@/hooks/useToast';
import Button from '@/components/ui/Button';
import {
  ReadinessGaugeRing,
  TopicMasteryBarChart,
  ProgressTrendChart,
} from '@/components/intelligence/IntelligenceCharts';
import KnowledgeGraphMap from '@/components/hub/KnowledgeGraphMap';
import SkillRadarChart from '@/components/hub/SkillRadarChart';
import AiAssistantPanel from '@/components/hub/AiAssistantPanel';
import ChallengeArenaPanel from '@/components/hub/ChallengeArenaPanel';
import CareerReadinessPanel from '@/components/hub/CareerReadinessPanel';

const TABS = [
  { key: 'overview', label: 'Intelligence Dashboard', icon: BrainCircuit },
  { key: 'knowledge-graph', label: 'Knowledge Graph', icon: Network },
  { key: 'skills', label: 'Skill Intelligence & Passport', icon: Award },
  { key: 'timeline', label: 'Learning Timeline', icon: History },
  { key: 'assistant', label: 'AI Assistant', icon: Bot },
  { key: 'challenges', label: 'Challenge Arena', icon: Trophy },
  { key: 'career', label: 'Career Readiness', icon: Briefcase },
];

const PROFICIENCY_STYLE = {
  EXPERT: 'bg-purple-100 text-[#86198F] border-purple-200',
  VERIFIED_MASTER: 'bg-purple-100 text-[#86198F] border-purple-200',
  PROFICIENT: 'bg-emerald-100 text-emerald-700 border-emerald-200',
  INTERMEDIATE: 'bg-orange-100 text-[#FF6B00] border-orange-200',
  FOUNDATIONAL: 'bg-slate-100 text-slate-700 border-slate-200',
};

const EVENT_TYPES = [
  '',
  'COURSE_ENROLLMENT',
  'LESSON_COMPLETION',
  'QUIZ_ATTEMPT',
  'ASSIGNMENT_SUBMISSION',
  'PROJECT_COMPLETION',
  'CERTIFICATE_ISSUED',
  'CHALLENGE_SUBMISSION',
  'RESUME_ANALYSIS',
  'AI_STUDY_SESSION',
];

export default function StudentIntelligencePage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const initialTab = searchParams.get('tab') || 'overview';
  const [tab, setTab] = useState(TABS.some((t) => t.key === initialTab) ? initialTab : 'overview');

  const [hubOverview, setHubOverview] = useState(null);
  const [passport, setPassport] = useState(null);
  const [knowledgeGraph, setKnowledgeGraph] = useState(null);
  const [skillIntel, setSkillIntel] = useState(null);
  const [timelineData, setTimelineData] = useState(null);
  const [eventFilter, setEventFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [downloadingPdf, setDownloadingPdf] = useState(false);
  const [seedingDemo, setSeedingDemo] = useState(false);
  const { showToast } = useToast();

  const switchTab = (key) => {
    setTab(key);
    setSearchParams({ tab: key });
  };

  const fetchOverview = () => {
    setLoading(true);
    setLoadError('');
    Promise.all([
      hubService.getStudentOverview(),
      intelligenceService.getStudentSkillPassport(),
    ])
      .then(([ov, sp]) => {
        setHubOverview(ov);
        setPassport(sp);
      })
      .catch((err) => {
        const msg = err?.response?.data?.message || 'Failed to load Learning Intelligence Hub';
        setLoadError(msg);
        showToast(msg, 'error');
      })
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    fetchOverview();
  }, []);

  useEffect(() => {
    if (tab === 'knowledge-graph' && !knowledgeGraph) {
      hubService.getStudentKnowledgeGraph()
        .then(setKnowledgeGraph)
        .catch((err) => showToast(err?.response?.data?.message || 'Unable to load Knowledge Graph', 'error'));
    }
    if (tab === 'skills' && !skillIntel) {
      hubService.getStudentSkills()
        .then(setSkillIntel)
        .catch((err) => showToast(err?.response?.data?.message || 'Unable to load Skill Intelligence', 'error'));
    }
    if (tab === 'timeline') {
      hubService.getStudentTimeline(eventFilter)
        .then(setTimelineData)
        .catch((err) => showToast(err?.response?.data?.message || 'Unable to load Learning Timeline', 'error'));
    }
  }, [tab, eventFilter]);

  const handleDownloadPassportPdf = async () => {
    setDownloadingPdf(true);
    try {
      const blob = await intelligenceService.downloadMySkillPassportPdf();
      const url = window.URL.createObjectURL(new Blob([blob], { type: 'application/pdf' }));
      const a = document.createElement('a');
      a.href = url;
      a.download = `Xebia-Skill-Passport-${hubOverview?.studentId || 'profile'}.pdf`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      window.URL.revokeObjectURL(url);
      showToast('Skill Passport PDF downloaded!', 'success');
    } catch {
      showToast('Failed to download Skill Passport PDF', 'error');
    } finally {
      setDownloadingPdf(false);
    }
  };

  const handleSeedDemo = async () => {
    setSeedingDemo(true);
    try {
      await hubService.seedStudentDemo();
      setKnowledgeGraph(null);
      setSkillIntel(null);
      setTimelineData(null);
      await fetchOverview();
      showToast('Presentation demo portfolio loaded across all Hub modules!', 'success');
    } catch (err) {
      showToast(hubService.formatSeedDemoError(err, 'Unable to load demo data'), 'error');
    } finally {
      setSeedingDemo(false);
    }
  };

  if (loading) {
    return (
      <div className="min-h-screen bg-[#F8F9FC] p-8 text-center text-sm font-bold text-[#86198F] dark:bg-slate-950">
        Loading Xebia Learning Intelligence Hub...
      </div>
    );
  }

  const core = hubOverview?.coreIntelligence;
  const support = core?.supportIndicator;
  const streak = hubOverview?.streak;

  return (
    <div className="min-h-screen bg-[#F8F9FC] p-6 lg:p-8 text-[#171717] dark:bg-slate-950 dark:text-slate-100">
      {/* Enterprise Hub Header */}
      <div className="flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
        <div>
          <span className="inline-flex items-center gap-1.5 rounded-full bg-[#86198F]/10 px-3 py-1 text-[11px] font-bold uppercase tracking-wider text-[#86198F] dark:bg-purple-900/40 dark:text-purple-300">
            <Sparkles className="h-3.5 w-3.5 text-[#FF6B00]" />
            Xebia Learning Intelligence Hub
          </span>
          <h1 className="mt-2 font-display text-2xl font-extrabold text-[#171717] dark:text-white">
            Intelligent Learning Ecosystem
          </h1>
          <p className="mt-1 text-sm text-[#555555] dark:text-slate-400">
            Real-time mastery analytics, visual Knowledge Graph, Skill Intelligence, grounded AI Companion, Challenge Arena &amp; Career Readiness.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          {streak && (
            <div className="inline-flex items-center gap-2 rounded-xl border border-orange-200 bg-white px-3.5 py-2 text-xs font-extrabold shadow-sm dark:border-slate-800 dark:bg-slate-900">
              <Flame className="h-4 w-4 text-[#FF6B00]" />
              <span>{streak.currentStreakDays}-Day Streak</span>
              <span className="text-[10px] font-semibold text-[#555555]">(Best: {streak.longestStreakDays})</span>
            </div>
          )}
          <Button
            onClick={handleSeedDemo}
            disabled={seedingDemo}
            variant="outline"
            className="gap-1.5 border-[#FF6B00] text-[#FF6B00] hover:bg-orange-50"
          >
            <Sparkles className="h-4 w-4" />
            {seedingDemo ? 'Loading Demo...' : 'Load Demo Data'}
          </Button>
          <Button
            onClick={handleDownloadPassportPdf}
            disabled={downloadingPdf}
            className="gap-2 bg-[#86198F] text-white hover:bg-[#701478]"
          >
            <Download className="h-4 w-4" />
            {downloadingPdf ? 'Generating PDF...' : 'Skill Portfolio PDF'}
          </Button>
        </div>
      </div>

      {/* Hub Navigation Bar */}
      <div className="mt-6 flex flex-wrap gap-1.5 rounded-2xl border border-[#E5E7EB] bg-white p-2 shadow-sm dark:border-slate-800 dark:bg-slate-900">
        {TABS.map((t) => {
          const Icon = t.icon;
          const active = tab === t.key;
          return (
            <button
              key={t.key}
              type="button"
              onClick={() => switchTab(t.key)}
              className={`inline-flex items-center gap-1.5 rounded-xl px-3.5 py-2 text-xs font-extrabold transition-all cursor-pointer ${
                active
                  ? 'bg-[#86198F] text-white shadow-sm'
                  : 'text-[#555555] hover:bg-[#F8F9FC] dark:text-slate-300 dark:hover:bg-slate-800'
              }`}
            >
              <Icon className="h-3.5 w-3.5" />
              {t.label}
            </button>
          );
        })}
      </div>

      {/* MODULE 1: LEARNING INTELLIGENCE DASHBOARD */}
      {tab === 'overview' && loadError && !hubOverview && (
        <div className="mt-6 rounded-2xl border border-red-200 bg-white p-6 shadow-sm dark:border-red-900/50 dark:bg-slate-900">
          <h3 className="font-display text-base font-extrabold text-red-600 dark:text-red-400">
            Unable to Connect to Learning Intelligence Hub API
          </h3>
          <p className="mt-1 text-xs text-[#555555] dark:text-slate-400">
            {loadError}. If you just pushed an update, Render may still be deploying or warming up the backend service.
          </p>
          <Button size="sm" onClick={fetchOverview} className="mt-4 bg-[#86198F] text-white hover:bg-[#701478]">
            Retry Connection
          </Button>
        </div>
      )}

      {tab === 'overview' && hubOverview && core && (
        <div className="mt-6 space-y-6">
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-6">
            {[
              { label: 'Overall Progress', value: `${hubOverview.overallLearningProgressPercent}%`, sub: 'Readiness composite' },
              { label: 'Course Completion', value: `${hubOverview.courseCompletionPercent}%`, sub: `${core.completedCoursesCount}/${core.enrolledCoursesCount} completed` },
              { label: 'Quiz Performance', value: `${hubOverview.quizPerformancePercent}%`, sub: `${core.passedQuizzesCount}/${core.totalQuizzesTaken} passed` },
              { label: 'Assignment Avg', value: `${hubOverview.assignmentPerformancePercent}%`, sub: 'Graded assignments' },
              { label: 'Skill Proficiency', value: `${hubOverview.averageSkillProficiencyPercent}%`, sub: `${hubOverview.challengeProjectsCount} project(s)` },
              { label: 'Weekly Study', value: `${streak?.minutesThisWeek || 0}m`, sub: `Goal: ${streak?.weeklyGoalMinutes || 180}m` },
            ].map((k) => (
              <div key={k.label} className="rounded-2xl border border-[#E5E7EB] bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900">
                <p className="text-[11px] font-bold uppercase tracking-wider text-[#555555] dark:text-slate-400">{k.label}</p>
                <p className="mt-1 font-display text-2xl font-extrabold text-[#171717] dark:text-white">{k.value}</p>
                <p className="mt-0.5 text-[11px] font-semibold text-[#86198F] dark:text-purple-300">{k.sub}</p>
              </div>
            ))}
          </div>

          <div className="grid gap-6 lg:grid-cols-3">
            <div className="flex flex-col items-center justify-center rounded-2xl border border-[#E5E7EB] bg-white p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900">
              <ReadinessGaugeRing score={hubOverview.overallLearningProgressPercent} label="Overall Learning Readiness" size={140} />
              <p className="mt-3 text-center text-xs text-[#555555] dark:text-slate-400">
                Verified Certificates: <strong className="text-[#171717] dark:text-white">{hubOverview.verifiedCertificatesCount}</strong>
              </p>
            </div>

            <div className="rounded-2xl border border-[#E5E7EB] bg-white p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900 lg:col-span-2">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <span className="text-xs font-extrabold uppercase tracking-wider text-[#555555]">
                    Transparent Academic Support Indicator
                  </span>
                  <h2 className="mt-1 font-display text-lg font-extrabold text-[#171717] dark:text-white">
                    {support?.supportLevel === 'HIGH'
                      ? 'Targeted Academic Focus Recommended'
                      : support?.supportLevel === 'MEDIUM'
                        ? 'Moderate Revision Opportunity'
                        : 'On Track Across Active Modules'}
                  </h2>
                </div>
                <span className={`rounded-full border px-3 py-1 text-xs font-extrabold ${
                  support?.supportLevel === 'HIGH'
                    ? 'border-red-200 bg-red-100 text-red-700'
                    : support?.supportLevel === 'MEDIUM'
                      ? 'border-amber-200 bg-amber-100 text-amber-700'
                      : 'border-emerald-200 bg-emerald-100 text-emerald-700'
                }`}>
                  {support?.supportLevel || 'LOW'} PRIORITY
                </span>
              </div>

              <ul className="mt-3 space-y-1 text-xs text-[#555555] dark:text-slate-300">
                {(support?.reasons || []).map((r, i) => <li key={i}>• {r}</li>)}
              </ul>

              <div className="mt-4 flex flex-wrap gap-2">
                <button
                  type="button"
                  onClick={() => switchTab('knowledge-graph')}
                  className="inline-flex items-center gap-1.5 rounded-xl bg-[#86198F] px-3.5 py-2 text-xs font-bold text-white hover:bg-[#701478] cursor-pointer"
                >
                  <Network className="h-3.5 w-3.5" /> Inspect Knowledge Graph
                </button>
                <button
                  type="button"
                  onClick={() => switchTab('assistant')}
                  className="inline-flex items-center gap-1.5 rounded-xl border border-[#FF6B00] bg-orange-50 px-3.5 py-2 text-xs font-bold text-[#FF6B00] hover:bg-orange-100 cursor-pointer"
                >
                  <Bot className="h-3.5 w-3.5" /> Ask AI Tutor
                </button>
              </div>
            </div>
          </div>

          <div className="grid gap-6 xl:grid-cols-2">
            <TopicMasteryBarChart topics={core.allTopics || []} />
            <ProgressTrendChart points={core.progressTimeline || []} />
          </div>

          <div className="grid gap-6 lg:grid-cols-2">
            <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
              <div className="flex items-center justify-between">
                <h3 className="font-display text-base font-extrabold text-[#171717] dark:text-white">
                  Personalized Next Steps
                </h3>
                <Compass className="h-4 w-4 text-[#86198F]" />
              </div>
              <div className="mt-4 space-y-2.5">
                {(hubOverview.recommendations || []).length === 0 ? (
                  <p className="text-xs text-[#555555]">Enroll in a course from the Catalog to generate personalized recommendations.</p>
                ) : (
                  hubOverview.recommendations.map((rec) => (
                    <div key={rec.id} className="flex items-center justify-between gap-3 rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3 text-xs dark:border-slate-800 dark:bg-slate-800/40">
                      <div>
                        <span className="text-[10px] font-extrabold uppercase text-[#FF6B00]">{rec.recommendationType.replace('_', ' ')}</span>
                        <p className="font-extrabold text-[#171717] dark:text-white">{rec.title}</p>
                        <p className="mt-0.5 text-[11px] text-[#555555] dark:text-slate-400">{rec.reason}</p>
                      </div>
                      <Link
                        to={rec.actionRoute}
                        className="inline-flex shrink-0 items-center gap-1 rounded-lg bg-[#86198F] px-3 py-1.5 text-[11px] font-bold text-white hover:bg-[#701478]"
                      >
                        {rec.actionLabel} <ArrowRight className="h-3 w-3" />
                      </Link>
                    </div>
                  ))
                )}
              </div>
            </div>

            <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
              <div className="flex items-center justify-between">
                <h3 className="font-display text-base font-extrabold text-[#171717] dark:text-white">
                  Recent Learning Activities
                </h3>
                <button
                  type="button"
                  onClick={() => switchTab('timeline')}
                  className="text-xs font-extrabold text-[#86198F] hover:underline cursor-pointer"
                >
                  Full Timeline &rarr;
                </button>
              </div>
              <div className="mt-4 space-y-2.5">
                {(hubOverview.recentActivities || []).length === 0 ? (
                  <p className="text-xs text-[#555555]">No recent learning activity logged yet.</p>
                ) : (
                  hubOverview.recentActivities.slice(0, 6).map((ev) => (
                    <div key={ev.id} className="flex items-start justify-between gap-3 rounded-xl bg-[#F8F9FC] p-3 text-xs dark:bg-slate-800/50">
                      <div>
                        <p className="font-extrabold text-[#171717] dark:text-white">{ev.title}</p>
                        <p className="text-[11px] text-[#555555] dark:text-slate-400">{ev.description}</p>
                      </div>
                      <span className="shrink-0 text-[10px] font-semibold text-[#555555]">
                        {new Date(ev.occurredAt).toLocaleDateString()}
                      </span>
                    </div>
                  ))
                )}
              </div>
            </div>
          </div>

          <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
            <h3 className="flex items-center gap-2 text-xs font-extrabold uppercase tracking-wider text-[#86198F]">
              <Info className="h-4 w-4" /> Explainable Intelligence Rules
            </h3>
            <div className="mt-3 grid gap-3 md:grid-cols-2">
              {(core.explainableRules || []).map((rule) => (
                <div key={rule.metricName} className="rounded-xl bg-[#F8F9FC] p-3 text-xs dark:bg-slate-800">
                  <p className="font-extrabold text-[#171717] dark:text-white">{rule.metricName}</p>
                  <p className="mt-0.5 text-[11px] text-[#555555] dark:text-slate-400">{rule.formulaDescription}</p>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* MODULE 3: INTERACTIVE KNOWLEDGE GRAPH */}
      {tab === 'knowledge-graph' && (
        <div className="mt-6">
          <KnowledgeGraphMap graph={knowledgeGraph} />
        </div>
      )}

      {/* MODULE 4 + SMART SKILL PASSPORT */}
      {tab === 'skills' && (
        <div className="mt-6 space-y-6">
          <div className="grid gap-6 lg:grid-cols-2">
            <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
              <div className="flex items-center justify-between">
                <div>
                  <h3 className="font-display text-base font-extrabold text-[#171717] dark:text-white">
                    Multi-Evidence Skill Radar
                  </h3>
                  <p className="text-xs text-[#555555] dark:text-slate-400">
                    Combines Courses, Quizzes, Assignments, Projects &amp; Teacher Evaluations
                  </p>
                </div>
                <span className="rounded-xl bg-purple-50 px-3 py-1 text-xs font-extrabold text-[#86198F]">
                  Index: {skillIntel?.overallSkillIndex ?? passport?.overallSkillIndex ?? 0}%
                </span>
              </div>
              <div className="mt-4">
                <SkillRadarChart skills={skillIntel?.radarSkills || []} />
              </div>
            </div>

            <div className="space-y-4">
              <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
                <h3 className="font-display text-sm font-extrabold text-emerald-700">
                  Verified Strengths ({skillIntel?.strengths?.length || 0})
                </h3>
                <div className="mt-3 space-y-2">
                  {(skillIntel?.strengths || []).length === 0 ? (
                    <p className="text-xs text-[#555555]">Achieve &ge;75% composite evidence to highlight top strengths.</p>
                  ) : (
                    skillIntel.strengths.map((s) => (
                      <div key={s.skillName} className="rounded-xl bg-emerald-50/70 p-3 text-xs dark:bg-emerald-950/30">
                        <div className="flex justify-between font-extrabold">
                          <span>{s.skillName}</span>
                          <span className="text-emerald-700">{s.scorePercent}% · {s.proficiencyLevel}</span>
                        </div>
                        <p className="mt-0.5 text-[11px] text-[#555555] dark:text-slate-300">{s.evidenceSummary}</p>
                      </div>
                    ))
                  )}
                </div>
              </div>

              <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
                <h3 className="font-display text-sm font-extrabold text-[#FF6B00]">
                  Growth Opportunities / Weaknesses ({skillIntel?.weaknesses?.length || 0})
                </h3>
                <div className="mt-3 space-y-2">
                  {(skillIntel?.weaknesses || []).length === 0 ? (
                    <p className="text-xs text-[#555555]">No weak skill gaps detected.</p>
                  ) : (
                    skillIntel.weaknesses.map((s) => (
                      <div key={s.skillName} className="rounded-xl bg-orange-50/70 p-3 text-xs dark:bg-orange-950/30">
                        <div className="flex justify-between font-extrabold">
                          <span>{s.skillName}</span>
                          <span className="text-[#FF6B00]">{s.scorePercent}% · {s.proficiencyLevel}</span>
                        </div>
                        <p className="mt-0.5 text-[11px] text-[#555555] dark:text-slate-300">{s.evidenceSummary}</p>
                      </div>
                    ))
                  )}
                </div>
              </div>
            </div>
          </div>

          {(skillIntel?.skillTimeline || []).length > 0 && (
            <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
              <div className="flex items-center gap-2">
                <TrendingUp className="h-4 w-4 text-[#86198F]" />
                <h3 className="font-display text-base font-extrabold text-[#171717] dark:text-white">
                  Skill Development Timeline
                </h3>
              </div>
              <div className="mt-4 grid gap-2.5 sm:grid-cols-2 lg:grid-cols-4">
                {skillIntel.skillTimeline.map((snap, i) => (
                  <div key={i} className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3 text-xs dark:border-slate-800 dark:bg-slate-800/40">
                    <span className="rounded bg-purple-100 px-2 py-0.5 text-[10px] font-extrabold text-[#86198F]">{snap.sourceType}</span>
                    <p className="mt-1.5 font-extrabold text-[#171717] dark:text-white">{snap.skillName}: {snap.scorePercent}%</p>
                    <p className="truncate text-[11px] text-[#555555]">{snap.sourceTitle}</p>
                  </div>
                ))}
              </div>
            </div>
          )}

          {passport && (
            <div className="rounded-2xl border border-[#E5E7EB] bg-white p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <h3 className="font-display text-base font-extrabold">Smart Skill Passport &amp; Verified Credentials</h3>
                  <p className="text-xs text-[#555555]">{passport.passportHeadline}</p>
                </div>
                <Button size="sm" onClick={handleDownloadPassportPdf} className="gap-1.5 bg-[#86198F] text-white">
                  <Download className="h-3.5 w-3.5" /> Download PDF
                </Button>
              </div>
              <div className="mt-4 grid gap-3 md:grid-cols-2">
                {(passport.skills || []).map((s, idx) => (
                  <div key={idx} className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3.5 dark:border-slate-700 dark:bg-slate-800/50">
                    <div className="flex items-center justify-between">
                      <span className="text-xs font-extrabold">{s.skillName}</span>
                      <span className={`rounded-full border px-2 py-0.5 text-[10px] font-extrabold ${PROFICIENCY_STYLE[s.proficiencyLevel] || PROFICIENCY_STYLE.FOUNDATIONAL}`}>
                        {s.proficiencyLevel.replace('_', ' ')} ({s.scorePercent}%)
                      </span>
                    </div>
                    <p className="mt-1 text-[11px] text-[#555555] dark:text-slate-400">{s.evidenceSummary}</p>
                  </div>
                ))}
              </div>
              {(passport.verifiedCredentials || []).length > 0 && (
                <div className="mt-4 space-y-2">
                  {passport.verifiedCredentials.map((c) => (
                    <div key={c.certificateId} className="flex items-center justify-between rounded-xl bg-[#F8F9FC] px-4 py-2.5 text-xs dark:bg-slate-800">
                      <span><strong>{c.title}</strong> · {c.scoreDisplay} · ID {c.certificateId}</span>
                      <Link to={c.verifyPath} className="inline-flex items-center gap-1 font-bold text-[#86198F] hover:underline">
                        Verify <ExternalLink className="h-3 w-3" />
                      </Link>
                    </div>
                  ))}
                </div>
              )}
            </div>
          )}
        </div>
      )}

      {/* MODULE 5: CHRONOLOGICAL LEARNING TIMELINE */}
      {tab === 'timeline' && (
        <div className="mt-6 space-y-6">
          <div className="grid gap-6 md:grid-cols-2">
            {[
              { title: 'Weekly Progress Comparison', rows: timelineData?.weeklyComparison || hubOverview?.weeklyComparison || [] },
              { title: 'Monthly Progress Comparison', rows: timelineData?.monthlyComparison || hubOverview?.monthlyComparison || [] },
            ].map((grp) => (
              <div key={grp.title} className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
                <h3 className="font-display text-base font-extrabold text-[#171717] dark:text-white">{grp.title}</h3>
                <div className="mt-4 grid gap-3 sm:grid-cols-2">
                  {grp.rows.map((b) => (
                    <div key={b.periodLabel} className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3.5 text-xs dark:border-slate-800 dark:bg-slate-800/40">
                      <p className="font-extrabold text-[#86198F]">{b.periodLabel}</p>
                      <p className="mt-1 font-display text-lg font-extrabold text-[#171717] dark:text-white">{b.learningMinutes} mins</p>
                      <p className="mt-1 text-[11px] text-[#555555] dark:text-slate-400">
                        {b.lessonsCompleted} lessons · {b.quizzesTaken} quizzes · {b.assignmentsSubmitted} assignments · {b.challengesSubmitted} projects
                      </p>
                    </div>
                  ))}
                </div>
              </div>
            ))}
          </div>

          <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <h3 className="font-display text-base font-extrabold text-[#171717] dark:text-white">
                Chronological Learning History
              </h3>
              <select
                value={eventFilter}
                onChange={(e) => setEventFilter(e.target.value)}
                className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-1.5 text-xs font-bold outline-none dark:border-slate-700 dark:bg-slate-800"
              >
                {EVENT_TYPES.map((t) => (
                  <option key={t || 'ALL'} value={t}>
                    {t ? t.replace(/_/g, ' ') : 'All Learning Events'}
                  </option>
                ))}
              </select>
            </div>

            <div className="mt-4 space-y-2.5">
              {(timelineData?.events || hubOverview?.recentActivities || []).length === 0 ? (
                <p className="py-8 text-center text-xs text-[#555555]">No chronological learning events recorded for this filter.</p>
              ) : (
                (timelineData?.events || hubOverview?.recentActivities || []).map((ev) => (
                  <div key={ev.id} className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3.5 text-xs dark:border-slate-800 dark:bg-slate-800/40">
                    <div>
                      <span className="rounded-md bg-purple-100 px-2 py-0.5 text-[10px] font-extrabold text-[#86198F]">{ev.eventType.replace(/_/g, ' ')}</span>
                      <p className="mt-1 font-extrabold text-[#171717] dark:text-white">{ev.title}</p>
                      <p className="text-[11px] text-[#555555] dark:text-slate-400">{ev.description}</p>
                    </div>
                    <div className="text-right text-[11px] font-semibold text-[#555555]">
                      <p>{new Date(ev.occurredAt).toLocaleString()}</p>
                      {ev.scoreOrProgress != null && <p className="font-extrabold text-[#86198F]">{ev.scoreOrProgress}%</p>}
                    </div>
                  </div>
                ))
              )}
            </div>
          </div>
        </div>
      )}

      {tab === 'assistant' && <div className="mt-6"><AiAssistantPanel /></div>}
      {tab === 'challenges' && <div className="mt-6"><ChallengeArenaPanel /></div>}
      {tab === 'career' && <div className="mt-6"><CareerReadinessPanel /></div>}
    </div>
  );
}
