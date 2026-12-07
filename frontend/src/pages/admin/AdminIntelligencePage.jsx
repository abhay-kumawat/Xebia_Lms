import React, { useState } from 'react';
import { BrainCircuit, Sliders, Trophy } from 'lucide-react';
import IntelligenceDashboardView from '@/components/intelligence/IntelligenceDashboardView';
import AdminGovernancePanel from '@/components/hub/AdminHubPanels';
import { TeacherChallengeManagerPanel } from '@/components/hub/TeacherHubPanels';

const TABS = [
  { key: 'platform', label: 'Platform Intelligence & Student Insights', icon: BrainCircuit },
  { key: 'governance', label: 'AI Governance, Activity & Reports', icon: Sliders },
  { key: 'challenges', label: 'Platform Challenge Management', icon: Trophy },
];

export default function AdminIntelligencePage() {
  const [tab, setTab] = useState('platform');

  return (
    <div className="min-h-screen bg-[#F8F9FC] dark:bg-slate-950">
      <div className="px-6 pt-6 lg:px-8">
        <div className="flex flex-wrap gap-2 rounded-2xl border border-[#E5E7EB] bg-white p-2 shadow-sm dark:border-slate-800 dark:bg-slate-900">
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
      </div>

      {tab === 'platform' && <IntelligenceDashboardView mode="admin" />}
      {tab === 'governance' && <div className="p-6 lg:p-8"><AdminGovernancePanel /></div>}
      {tab === 'challenges' && <div className="p-6 lg:p-8"><TeacherChallengeManagerPanel /></div>}
    </div>
  );
}
