import React, { useState } from 'react';
import { BrainCircuit, Network, Trophy, Sparkles } from 'lucide-react';
import IntelligenceDashboardView from '@/components/intelligence/IntelligenceDashboardView';
import { TeacherKnowledgeAndAiPanel, TeacherChallengeManagerPanel } from '@/components/hub/TeacherHubPanels';
import { hubService } from '@/services/hubService';
import { useToast } from '@/hooks/useToast';

const TABS = [
  { key: 'cohort', label: 'Cohort Intelligence & Reports', icon: BrainCircuit },
  { key: 'studio', label: 'Knowledge Graph & AI Content Studio', icon: Network },
  { key: 'challenges', label: 'Challenge Arena & Grading', icon: Trophy },
];

export default function TeacherIntelligencePage() {
  const [tab, setTab] = useState('cohort');
  const [refreshKey, setRefreshKey] = useState(0);
  const [seeding, setSeeding] = useState(false);
  const { showToast } = useToast();

  const handleSeedDemo = async () => {
    setSeeding(true);
    try {
      await hubService.seedTeacherDemo();
      setRefreshKey((k) => k + 1);
      showToast('Faculty cohort demo data populated across courses, challenges & intelligence!', 'success');
    } catch (err) {
      showToast(hubService.formatSeedDemoError(err, 'Failed to populate demo data'), 'error');
    } finally {
      setSeeding(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#F8F9FC] dark:bg-slate-950">
      <div className="px-6 pt-6 lg:px-8">
        <div className="flex flex-wrap items-center justify-between gap-2 rounded-2xl border border-[#E5E7EB] bg-white p-2 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <div className="flex flex-wrap gap-2">
            {TABS.map((t) => {
              const Icon = t.icon;
              const active = tab === t.key;
              return (
                <button
                  key={t.key}
                  type="button"
                  onClick={() => setTab(t.key)}
                  className={`inline-flex items-center gap-2 rounded-xl px-4 py-2 text-xs font-extrabold transition-all cursor-pointer ${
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

          <button
            type="button"
            disabled={seeding}
            onClick={handleSeedDemo}
            className="inline-flex items-center gap-1.5 rounded-xl border border-[#FF6B00] px-3 py-1.5 text-xs font-extrabold text-[#FF6B00] hover:bg-orange-50 cursor-pointer disabled:opacity-50"
          >
            <Sparkles className="h-3.5 w-3.5" />
            {seeding ? 'Populating...' : 'Load Faculty Demo Data'}
          </button>
        </div>
      </div>

      {tab === 'cohort' && <IntelligenceDashboardView key={`cohort-${refreshKey}`} mode="teacher" />}
      {tab === 'studio' && <div className="p-6 lg:p-8"><TeacherKnowledgeAndAiPanel key={`studio-${refreshKey}`} /></div>}
      {tab === 'challenges' && <div className="p-6 lg:p-8"><TeacherChallengeManagerPanel key={`ch-${refreshKey}`} /></div>}
    </div>
  );
}
