import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { motion } from 'framer-motion';
import { TrendingUp, BarChart3, BrainCircuit, ArrowRight } from 'lucide-react';
import { intelligenceService } from '@/services/intelligenceService';
import { TopicMasteryBarChart, ProgressTrendChart } from '@/components/intelligence/IntelligenceCharts';
import Button from '@/components/ui/Button';

export default function StudentProgressPage() {
  const [intel, setIntel] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    intelligenceService
      .getStudentOverview()
      .then((res) => setIntel(res))
      .catch(() => {})
      .finally(() => setLoading(false));
  }, []);

  if (loading) {
    return <div className="min-h-screen bg-[#F8F9FC] p-8 text-center text-sm font-bold text-[#86198F] dark:bg-slate-950">Loading real learning progress...</div>;
  }

  return (
    <div className="min-h-screen bg-[#F8F9FC] p-6 lg:p-8 text-[#171717] dark:bg-slate-950 dark:text-slate-100">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="font-display text-2xl font-extrabold">Progress Tracker</h1>
          <p className="mt-1 text-sm text-[#555555] dark:text-slate-400">
            Real-time database summary across your enrolled courses, lessons, and published assessments.
          </p>
        </div>
        <Link to="/student/intelligence">
          <Button className="gap-2 bg-[#86198F] text-white hover:bg-[#701478]">
            <BrainCircuit className="h-4 w-4" />
            Open Full Learning Intelligence
            <ArrowRight className="h-4 w-4" />
          </Button>
        </Link>
      </div>

      <div className="mt-6 grid gap-4 sm:grid-cols-3">
        <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <p className="text-xs font-bold uppercase text-[#555555]">Average Quiz Score</p>
          <p className="mt-2 font-display text-2xl font-extrabold text-[#86198F]">{intel?.averageQuizScorePercent ?? 0}%</p>
        </div>
        <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <p className="text-xs font-bold uppercase text-[#555555]">Learning Time</p>
          <p className="mt-2 font-display text-2xl font-extrabold text-[#FF6B00]">{intel?.totalLearningMinutes ?? 0} min</p>
        </div>
        <div className="rounded-2xl border border-[#E5E7EB] bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <p className="text-xs font-bold uppercase text-[#555555]">Overall Course Progress</p>
          <p className="mt-2 font-display text-2xl font-extrabold">{intel?.averageCourseProgressPercent ?? 0}%</p>
        </div>
      </div>

      <div className="mt-6 grid gap-6 xl:grid-cols-2">
        <TopicMasteryBarChart topics={intel?.allTopics || []} />
        <ProgressTrendChart points={intel?.progressTimeline || []} />
      </div>
    </div>
  );
}
