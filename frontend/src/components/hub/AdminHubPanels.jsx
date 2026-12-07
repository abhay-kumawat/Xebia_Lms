import React, { useEffect, useState } from 'react';
import { Download, Sliders, Activity, BookOpen, Users, ShieldCheck } from 'lucide-react';
import { hubService } from '@/services/hubService';
import { useToast } from '@/hooks/useToast';
import Button from '@/components/ui/Button';

export default function AdminGovernancePanel() {
  const [data, setData] = useState(null);
  const [config, setConfig] = useState(null);
  const [saving, setSaving] = useState(false);
  const [loading, setLoading] = useState(true);
  const { showToast } = useToast();

  const load = () => {
    setLoading(true);
    hubService
      .getAdminGovernance()
      .then((res) => {
        setData(res);
        setConfig(res?.aiConfig);
      })
      .catch((err) => showToast(err?.response?.data?.message || 'Unable to load Admin Hub Governance', 'error'))
      .finally(() => setLoading(false));
  };

  useEffect(() => { load(); }, []);

  const handleSaveConfig = async () => {
    if (!config) return;
    setSaving(true);
    try {
      const updated = await hubService.updateAdminAiConfig(config);
      setConfig(updated);
      showToast('AI Feature Governance settings saved & audited!', 'success');
      load();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to update AI settings', 'error');
    } finally {
      setSaving(false);
    }
  };

  const handleExportCsv = async () => {
    try {
      const blob = await hubService.exportAdminHubReportCsv();
      const url = window.URL.createObjectURL(new Blob([blob], { type: 'text/csv' }));
      const a = document.createElement('a');
      a.href = url;
      a.download = 'xebia-learning-intelligence-report.csv';
      document.body.appendChild(a);
      a.click();
      a.remove();
      window.URL.revokeObjectURL(url);
      showToast('Platform CSV report exported!', 'success');
    } catch {
      showToast('Failed to export report', 'error');
    }
  };

  if (loading || !data) {
    return (
      <div className="rounded-2xl border border-[#E5E7EB] bg-white p-8 text-center text-xs font-bold text-[#86198F]">
        Loading Platform Governance, Activity &amp; Audit Logs...
      </div>
    );
  }

  return (
    <div className="space-y-6">
      {/* Platform Hub KPIs + Export */}
      <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[#E5E7EB] bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <div className="flex flex-wrap gap-4 text-xs">
          <div><span className="text-[#555555]">Learning Events:</span> <strong className="text-[#171717] dark:text-white">{data.totalLearningEvents}</strong></div>
          <div><span className="text-[#555555]">AI Sessions (Messages):</span> <strong className="text-[#171717] dark:text-white">{data.totalAiConversations} ({data.totalAiMessages})</strong></div>
          <div><span className="text-[#555555]">Challenges (Submissions):</span> <strong className="text-[#171717] dark:text-white">{data.totalChallenges} ({data.totalChallengeSubmissions})</strong></div>
          <div><span className="text-[#555555]">Avg Career Readiness:</span> <strong className="text-[#86198F]">{data.averageCareerReadinessPercent}%</strong></div>
        </div>
        <Button size="sm" onClick={handleExportCsv} className="gap-1.5 bg-[#86198F] text-white">
          <Download className="h-3.5 w-3.5" /> Export Course CSV Report
        </Button>
      </div>

      {/* AI Feature Controls */}
      {config && (
        <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2">
              <Sliders className="h-4 w-4 text-[#FF6B00]" />
              <h3 className="font-display text-base font-extrabold">AI Hub Feature &amp; Safety Governance</h3>
            </div>
            <Button size="sm" onClick={handleSaveConfig} disabled={saving} className="bg-[#FF6B00] text-white hover:bg-[#e55f00]">
              {saving ? 'Saving...' : 'Save Governance Rules'}
            </Button>
          </div>

          <div className="mt-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-4 text-xs">
            {[
              { key: 'assistantEnabled', label: 'AI Learning Assistant' },
              { key: 'socraticModeEnabled', label: 'Socratic Mode' },
              { key: 'knowledgeGraphEnabled', label: 'Knowledge Graph' },
              { key: 'challengeArenaEnabled', label: 'Challenge Arena' },
              { key: 'careerReadinessEnabled', label: 'Career Readiness' },
              { key: 'teacherContentAiEnabled', label: 'Teacher AI Content Studio' },
              { key: 'strictLmsGrounding', label: 'Strict LMS Grounding' },
            ].map((item) => (
              <label
                key={item.key}
                className="flex items-center justify-between rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3 font-bold cursor-pointer dark:border-slate-800 dark:bg-slate-800/50"
              >
                <span>{item.label}</span>
                <input
                  type="checkbox"
                  checked={Boolean(config[item.key])}
                  onChange={(e) => setConfig({ ...config, [item.key]: e.target.checked })}
                  className="h-4 w-4 accent-[#86198F]"
                />
              </label>
            ))}

            <div className="flex items-center justify-between rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-3 font-bold dark:border-slate-800 dark:bg-slate-800/50">
              <span>Daily AI Limit</span>
              <input
                type="number"
                min="5"
                max="500"
                value={config.maxDailyAssistantQueries}
                onChange={(e) => setConfig({ ...config, maxDailyAssistantQueries: Number(e.target.value) })}
                className="w-16 rounded-lg border border-[#E5E7EB] bg-white px-2 py-1 text-center dark:border-slate-700 dark:bg-slate-900"
              />
            </div>
          </div>
        </div>
      )}

      {/* Course Performance + Teacher Activity */}
      <div className="grid gap-6 lg:grid-cols-2">
        <div className="overflow-hidden rounded-2xl border border-[#E5E7EB] bg-white shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <div className="flex items-center gap-2 border-b border-[#E5E7EB] px-5 py-3.5 dark:border-slate-800">
            <BookOpen className="h-4 w-4 text-[#86198F]" />
            <h3 className="font-display text-sm font-extrabold">Course Performance</h3>
          </div>
          <div className="overflow-x-auto max-h-[300px]">
            <table className="w-full text-left text-xs">
              <thead className="bg-[#F8F9FC] text-[10px] font-extrabold uppercase text-[#555555] dark:bg-slate-800">
                <tr>
                  <th className="px-4 py-2.5">Course</th>
                  <th className="px-3 py-2.5">Enrolled</th>
                  <th className="px-3 py-2.5">Progress</th>
                  <th className="px-3 py-2.5">Quiz Avg</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#E5E7EB] dark:divide-slate-800">
                {(data.coursePerformance || []).map((c) => (
                  <tr key={c.courseId}>
                    <td className="px-4 py-2.5 font-bold">{c.title}</td>
                    <td className="px-3 py-2.5">{c.enrollmentsCount}</td>
                    <td className="px-3 py-2.5 font-bold">{c.avgProgressPercent}%</td>
                    <td className="px-3 py-2.5 font-bold text-[#86198F]">{c.avgQuizPercent}%</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        <div className="overflow-hidden rounded-2xl border border-[#E5E7EB] bg-white shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <div className="flex items-center gap-2 border-b border-[#E5E7EB] px-5 py-3.5 dark:border-slate-800">
            <Users className="h-4 w-4 text-[#FF6B00]" />
            <h3 className="font-display text-sm font-extrabold">Instructor Activity</h3>
          </div>
          <div className="overflow-x-auto max-h-[300px]">
            <table className="w-full text-left text-xs">
              <thead className="bg-[#F8F9FC] text-[10px] font-extrabold uppercase text-[#555555] dark:bg-slate-800">
                <tr>
                  <th className="px-4 py-2.5">Instructor</th>
                  <th className="px-3 py-2.5">Courses</th>
                  <th className="px-3 py-2.5">Quizzes</th>
                  <th className="px-3 py-2.5">Challenges (Reviews)</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#E5E7EB] dark:divide-slate-800">
                {(data.teacherActivity || []).map((t) => (
                  <tr key={t.teacherId}>
                    <td className="px-4 py-2.5">
                      <p className="font-bold">{t.teacherName}</p>
                      <p className="text-[10px] text-[#555555]">{t.teacherEmail}</p>
                    </td>
                    <td className="px-3 py-2.5 font-bold">{t.coursesCreated}</td>
                    <td className="px-3 py-2.5 font-bold">{t.quizzesCreated}</td>
                    <td className="px-3 py-2.5 font-bold">{t.challengesCreated} ({t.challengeReviewsCompleted})</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>

      {/* Audit Logs + Recent Activity Stream */}
      <div className="grid gap-6 lg:grid-cols-2">
        <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <h3 className="flex items-center gap-2 font-display text-sm font-extrabold">
            <ShieldCheck className="h-4 w-4 text-[#86198F]" /> Governance Audit Logs
          </h3>
          <div className="mt-3 space-y-2 max-h-[260px] overflow-y-auto text-xs">
            {(data.recentAuditLogs || []).map((a) => (
              <div key={a.id} className="rounded-xl bg-[#F8F9FC] p-2.5 dark:bg-slate-800/50">
                <div className="flex justify-between font-extrabold">
                  <span className="text-[#86198F]">{a.action}</span>
                  <span className="text-[10px] text-[#555555]">{new Date(a.createdAt).toLocaleString()}</span>
                </div>
                <p className="text-[11px] text-[#555555] dark:text-slate-300">
                  {a.actorEmail} ({a.actorRole}) · {a.details}
                </p>
              </div>
            ))}
          </div>
        </div>

        <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <h3 className="flex items-center gap-2 font-display text-sm font-extrabold">
            <Activity className="h-4 w-4 text-[#FF6B00]" /> Live Platform Learning Events
          </h3>
          <div className="mt-3 space-y-2 max-h-[260px] overflow-y-auto text-xs">
            {(data.recentLearningEvents || []).map((e) => (
              <div key={e.id} className="rounded-xl bg-[#F8F9FC] p-2.5 dark:bg-slate-800/50">
                <div className="flex justify-between font-extrabold">
                  <span>{e.title}</span>
                  <span className="text-[10px] text-[#555555]">{e.eventType}</span>
                </div>
                <p className="text-[11px] text-[#555555] dark:text-slate-300">{e.description}</p>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
