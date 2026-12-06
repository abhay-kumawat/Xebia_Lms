import React, { useCallback, useEffect, useState } from 'react';
import {
  Award,
  Ban,
  BookOpen,
  ClipboardCheck,
  History,
  Palette,
  RefreshCw,
  RotateCcw,
  Settings,
  ShieldCheck,
  X,
} from 'lucide-react';
import PageHeader from '@/components/layout/PageHeader';
import { assessmentPlatformService } from '@/services/assessmentPlatformService';
import { useToast } from '@/hooks/useToast';

export default function AdminAssessmentManagement() {
  const { showToast } = useToast();
  const [tab, setTab] = useState('certificates'); // 'quizzes' | 'assignments' | 'submissions' | 'certificates' | 'templates' | 'policies' | 'audit'
  const [loading, setLoading] = useState(true);

  const [stats, setStats] = useState(null);
  const [quizzes, setQuizzes] = useState([]);
  const [assignments, setAssignments] = useState([]);
  const [submissions, setSubmissions] = useState([]);
  const [certificates, setCertificates] = useState([]);
  const [templates, setTemplates] = useState([]);
  const [policies, setPolicies] = useState(null);
  const [auditLogs, setAuditLogs] = useState([]);

  const [revokeTarget, setRevokeTarget] = useState(null);
  const [revokeReason, setRevokeReason] = useState('');
  const [submittingRevoke, setSubmittingRevoke] = useState(false);

  const [tplForm, setTplForm] = useState({
    id: null,
    name: '',
    primaryColor: '#86198F',
    accentColor: '#FF6B00',
    issuerName: 'Xebia Academy',
    subtitleText: 'Authority in Digital Learning & Engineering Excellence',
    signatureTitle: 'Lead Technical Instructor',
    isDefault: true,
  });

  const loadAll = useCallback(async () => {
    setLoading(true);
    try {
      const [st, qz, asg, sub, crts, tpls, pol, logs] = await Promise.all([
        assessmentPlatformService.adminGetAssessmentStats(),
        assessmentPlatformService.adminListQuizzes(),
        assessmentPlatformService.adminListAssignments(),
        assessmentPlatformService.adminListSubmissions(),
        assessmentPlatformService.adminListCertificates(),
        assessmentPlatformService.adminListTemplates(),
        assessmentPlatformService.adminGetPolicies(),
        assessmentPlatformService.adminListAuditLogs(0, 30),
      ]);
      setStats(st);
      setQuizzes(qz || []);
      setAssignments(asg || []);
      setSubmissions(sub || []);
      setCertificates(crts || []);
      setTemplates(tpls || []);
      setPolicies(pol);
      setAuditLogs(logs?.content || []);
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to load assessment governance data', 'error');
    } finally {
      setLoading(false);
    }
  }, [showToast]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const handleRevoke = async (e) => {
    e.preventDefault();
    if (!revokeTarget || !revokeReason.trim()) return;
    setSubmittingRevoke(true);
    try {
      await assessmentPlatformService.adminRevokeCertificate(revokeTarget.certificateId, revokeReason);
      showToast(`Certificate ${revokeTarget.certificateId} revoked`, 'success');
      setRevokeTarget(null);
      setRevokeReason('');
      await loadAll();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to revoke certificate', 'error');
    } finally {
      setSubmittingRevoke(false);
    }
  };

  const handleReissue = async (cert) => {
    try {
      const reissued = await assessmentPlatformService.adminReissueCertificate(cert.certificateId);
      showToast(`Reissued new certificate: ${reissued.certificateId}`, 'success');
      await loadAll();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Reissue failed', 'error');
    }
  };

  const handleSavePolicy = async (e) => {
    e.preventDefault();
    if (!policies) return;
    try {
      await assessmentPlatformService.adminUpdatePolicies({
        defaultPassingPercent: Number(policies.defaultPassingPercent) || 60,
        defaultMaxAttempts: Number(policies.defaultMaxAttempts) || 2,
        certificateExpiryDays: policies.certificateExpiryDays ? Number(policies.certificateExpiryDays) : null,
        allowStudentReviewAfterPublish: Boolean(policies.allowStudentReviewAfterPublish),
        autoIssueCertificateOnPublish: Boolean(policies.autoIssueCertificateOnPublish),
        requireAdminApprovalBeforePublish: Boolean(policies.requireAdminApprovalBeforePublish),
      });
      showToast('Global assessment policies saved', 'success');
      await loadAll();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to save policies', 'error');
    }
  };

  const handleSaveTemplate = async (e) => {
    e.preventDefault();
    if (!tplForm.name.trim()) return;
    try {
      await assessmentPlatformService.adminSaveTemplate(tplForm.id, tplForm);
      showToast('Certificate template saved', 'success');
      setTplForm({
        id: null,
        name: '',
        primaryColor: '#86198F',
        accentColor: '#FF6B00',
        issuerName: 'Xebia Academy',
        subtitleText: 'Authority in Digital Learning & Engineering Excellence',
        signatureTitle: 'Lead Technical Instructor',
        isDefault: true,
      });
      await loadAll();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Template save failed', 'error');
    }
  };

  const evalStats = stats?.evaluations || {};
  const certStats = stats?.certificates || {};

  return (
    <div className="space-y-6">
      <PageHeader
        title="Assessment & Certificate Governance"
        description="Monitor quizzes, teacher evaluations, revoke or reissue certificates, configure policies, and inspect audit trails."
        action={
          <button
            type="button"
            onClick={loadAll}
            className="inline-flex items-center gap-1.5 rounded-xl border border-[#E5E7EB] bg-white px-4 py-2.5 text-xs font-bold text-[#171717]"
          >
            <RefreshCw className="h-3.5 w-3.5" /> Refresh
          </button>
        }
      />

      {/* Stats Overview */}
      <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 xl:grid-cols-6">
        {[
          { label: 'Total Quizzes', value: quizzes.length, color: '#86198F' },
          { label: 'Submissions', value: evalStats.totalSubmissions ?? 0, color: '#FF6B00' },
          { label: 'Pending Eval', value: evalStats.pendingEvaluation ?? 0, color: '#F59E0B' },
          { label: 'Valid Certificates', value: certStats.validCertificates ?? 0, color: '#10B981' },
          { label: 'Revoked Certs', value: certStats.revokedCertificates ?? 0, color: '#EF4444' },
          { label: 'Expired Certs', value: certStats.expiredCertificates ?? 0, color: '#64748B' },
        ].map((s) => (
          <div key={s.label} className="rounded-2xl border border-[#E5E7EB] bg-white p-4 shadow-xs">
            <p className="text-xs font-semibold text-[#555555]">{s.label}</p>
            <p className="mt-2 text-2xl font-extrabold" style={{ color: s.color }}>{s.value}</p>
          </div>
        ))}
      </div>

      {/* Main Governance Container */}
      <div className="rounded-2xl border border-[#E5E7EB] bg-white shadow-card">
        <div className="flex flex-wrap gap-2 border-b border-[#E5E7EB] px-6 py-4">
          {[
            { id: 'certificates', label: `Certificates (${certificates.length})`, icon: Award },
            { id: 'quizzes', label: `Quizzes (${quizzes.length})`, icon: BookOpen },
            { id: 'assignments', label: `Assignments (${assignments.length})`, icon: ClipboardCheck },
            { id: 'submissions', label: `Evaluations (${submissions.length})`, icon: ShieldCheck },
            { id: 'templates', label: 'Templates', icon: Palette },
            { id: 'policies', label: 'Policies', icon: Settings },
            { id: 'audit', label: 'Audit Logs', icon: History },
          ].map((t) => {
            const Icon = t.icon;
            return (
              <button
                key={t.id}
                type="button"
                onClick={() => setTab(t.id)}
                className={`inline-flex items-center gap-1.5 rounded-xl px-3.5 py-2 text-xs font-bold transition-all ${
                  tab === t.id ? 'bg-[#86198F] text-white' : 'bg-[#F8F9FC] text-[#555555] hover:text-[#171717]'
                }`}
              >
                <Icon className="h-3.5 w-3.5" /> {t.label}
              </button>
            );
          })}
        </div>

        <div className="p-6">
          {loading ? (
            <div className="py-12 text-center text-sm text-[#555555]">Loading governance data...</div>
          ) : tab === 'certificates' ? (
            <div className="overflow-x-auto rounded-xl border border-[#E5E7EB]">
              <table className="w-full min-w-[900px] border-collapse text-left text-sm">
                <thead className="bg-[#F8F9FC] text-xs font-bold uppercase text-[#555555]">
                  <tr>
                    <th className="px-4 py-3">Certificate ID</th>
                    <th className="px-4 py-3">Student</th>
                    <th className="px-4 py-3">Assessment & Course</th>
                    <th className="px-4 py-3">Score</th>
                    <th className="px-4 py-3">Status</th>
                    <th className="px-4 py-3 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#E5E7EB]">
                  {certificates.length === 0 ? (
                    <tr><td colSpan={6} className="px-4 py-10 text-center text-sm text-[#555555]">No certificates issued yet.</td></tr>
                  ) : (
                    certificates.map((c) => (
                      <tr key={c.id} className="hover:bg-[#F8F9FC]/60">
                        <td className="px-4 py-3 font-mono text-xs font-bold text-[#86198F]">{c.certificateId}</td>
                        <td className="px-4 py-3 font-semibold">{c.studentFullName}</td>
                        <td className="px-4 py-3 text-xs">
                          <p className="font-bold text-[#171717]">{c.assessmentName}</p>
                          <p className="text-[#555555]">{c.courseName}</p>
                        </td>
                        <td className="px-4 py-3 text-xs font-bold">{c.finalScoreDisplay}</td>
                        <td className="px-4 py-3">
                          <span className={`rounded-lg px-2.5 py-0.5 text-xs font-extrabold ${
                            c.status === 'VALID' ? 'bg-emerald-50 text-emerald-700' : 'bg-red-50 text-red-700'
                          }`}>
                            {c.status}
                          </span>
                          {c.revokeReason && <p className="mt-1 text-[11px] text-red-600">{c.revokeReason}</p>}
                        </td>
                        <td className="px-4 py-3 text-right space-x-2">
                          {c.status === 'VALID' && (
                            <button
                              type="button"
                              onClick={() => setRevokeTarget(c)}
                              className="inline-flex items-center gap-1 rounded-lg border border-red-200 bg-red-50 px-2.5 py-1 text-xs font-bold text-red-700"
                            >
                              <Ban className="h-3 w-3" /> Revoke
                            </button>
                          )}
                          <button
                            type="button"
                            onClick={() => handleReissue(c)}
                            className="inline-flex items-center gap-1 rounded-lg border border-[#E5E7EB] px-2.5 py-1 text-xs font-bold text-[#171717] hover:border-[#86198F]"
                          >
                            <RotateCcw className="h-3 w-3" /> Reissue
                          </button>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          ) : tab === 'quizzes' ? (
            <div className="overflow-x-auto rounded-xl border border-[#E5E7EB]">
              <table className="w-full min-w-[780px] border-collapse text-left text-sm">
                <thead className="bg-[#F8F9FC] text-xs font-bold uppercase text-[#555555]">
                  <tr>
                    <th className="px-4 py-3">Quiz Title</th>
                    <th className="px-4 py-3">Teacher</th>
                    <th className="px-4 py-3">Course</th>
                    <th className="px-4 py-3">Marks / Pass</th>
                    <th className="px-4 py-3">Assigned / Submitted</th>
                    <th className="px-4 py-3">Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#E5E7EB]">
                  {quizzes.map((q) => (
                    <tr key={q.id}>
                      <td className="px-4 py-3 font-bold">{q.title}</td>
                      <td className="px-4 py-3 text-xs">{q.teacherName || 'Instructor'}</td>
                      <td className="px-4 py-3 text-xs">{q.course}</td>
                      <td className="px-4 py-3 text-xs font-semibold">{q.totalMarks} ({q.passingPercent}%)</td>
                      <td className="px-4 py-3 text-xs">{q.assignedStudentsCount} / {q.submissionsCount}</td>
                      <td className="px-4 py-3 text-xs font-bold text-[#86198F]">{q.effectiveStatus || q.status}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          ) : tab === 'assignments' ? (
            <div className="overflow-x-auto rounded-xl border border-[#E5E7EB]">
              <table className="w-full min-w-[720px] border-collapse text-left text-sm">
                <thead className="bg-[#F8F9FC] text-xs font-bold uppercase text-[#555555]">
                  <tr>
                    <th className="px-4 py-3">Quiz</th>
                    <th className="px-4 py-3">Target</th>
                    <th className="px-4 py-3">Teacher</th>
                    <th className="px-4 py-3">Students</th>
                    <th className="px-4 py-3">Due Date</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#E5E7EB]">
                  {assignments.map((a) => (
                    <tr key={a.id}>
                      <td className="px-4 py-3 font-bold">{a.quizTitle}</td>
                      <td className="px-4 py-3 text-xs font-bold text-[#86198F]">{a.assignmentType}</td>
                      <td className="px-4 py-3 text-xs">{a.assignedByTeacherName}</td>
                      <td className="px-4 py-3 text-xs font-bold">{a.studentsCount}</td>
                      <td className="px-4 py-3 text-xs">{a.dueDate ? new Date(a.dueDate).toLocaleString() : '—'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          ) : tab === 'submissions' ? (
            <div className="overflow-x-auto rounded-xl border border-[#E5E7EB]">
              <table className="w-full min-w-[820px] border-collapse text-left text-sm">
                <thead className="bg-[#F8F9FC] text-xs font-bold uppercase text-[#555555]">
                  <tr>
                    <th className="px-4 py-3">Student</th>
                    <th className="px-4 py-3">Quiz</th>
                    <th className="px-4 py-3">Auto / Manual / Final</th>
                    <th className="px-4 py-3">Status</th>
                    <th className="px-4 py-3">Published</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#E5E7EB]">
                  {submissions.map((s) => (
                    <tr key={s.attemptId}>
                      <td className="px-4 py-3 text-xs">
                        <p className="font-bold text-[#171717]">{s.studentName}</p>
                        <p className="text-[#555555]">{s.studentEmail}</p>
                      </td>
                      <td className="px-4 py-3 font-semibold text-xs">{s.quizName}</td>
                      <td className="px-4 py-3 text-xs font-bold">{s.autoGradedMarks} + {s.manualMarks} = {s.finalMarks}/{s.totalMarks} ({s.percentage}%)</td>
                      <td className="px-4 py-3 text-xs font-bold text-[#86198F]">{s.attemptStatus}</td>
                      <td className="px-4 py-3 text-xs">{s.resultStatus}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          ) : tab === 'templates' ? (
            <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
              <div className="space-y-3">
                <h3 className="text-sm font-extrabold text-[#171717]">Existing Certificate Templates</h3>
                {templates.map((t) => (
                  <div key={t.id} className="flex items-center justify-between rounded-xl border border-[#E5E7EB] p-4">
                    <div>
                      <p className="font-bold text-[#171717]">
                        {t.name} {t.isDefault && <span className="ml-2 rounded bg-[#86198F]/10 px-2 py-0.5 text-[10px] text-[#86198F]">DEFAULT</span>}
                      </p>
                      <p className="text-xs text-[#555555]">{t.issuerName} · {t.signatureTitle}</p>
                    </div>
                    <button
                      type="button"
                      onClick={() => setTplForm(t)}
                      className="rounded-lg border border-[#E5E7EB] px-3 py-1.5 text-xs font-bold hover:border-[#86198F]"
                    >
                      Edit
                    </button>
                  </div>
                ))}
              </div>

              <form onSubmit={handleSaveTemplate} className="space-y-3 rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-5">
                <h3 className="text-sm font-extrabold text-[#171717]">
                  {tplForm.id ? 'Edit Template' : 'Create Certificate Template'}
                </h3>
                <input
                  required
                  value={tplForm.name}
                  onChange={(e) => setTplForm({ ...tplForm, name: e.target.value })}
                  placeholder="Template Name"
                  className="w-full rounded-xl border border-[#E5E7EB] bg-white px-3.5 py-2 text-sm"
                />
                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="text-xs font-bold text-[#555555]">Primary Color</label>
                    <input
                      value={tplForm.primaryColor}
                      onChange={(e) => setTplForm({ ...tplForm, primaryColor: e.target.value })}
                      className="mt-1 w-full rounded-xl border border-[#E5E7EB] bg-white px-3 py-2 text-xs font-mono"
                    />
                  </div>
                  <div>
                    <label className="text-xs font-bold text-[#555555]">Accent Color</label>
                    <input
                      value={tplForm.accentColor}
                      onChange={(e) => setTplForm({ ...tplForm, accentColor: e.target.value })}
                      className="mt-1 w-full rounded-xl border border-[#E5E7EB] bg-white px-3 py-2 text-xs font-mono"
                    />
                  </div>
                </div>
                <input
                  value={tplForm.issuerName}
                  onChange={(e) => setTplForm({ ...tplForm, issuerName: e.target.value })}
                  placeholder="Issuer Name"
                  className="w-full rounded-xl border border-[#E5E7EB] bg-white px-3.5 py-2 text-sm"
                />
                <input
                  value={tplForm.signatureTitle}
                  onChange={(e) => setTplForm({ ...tplForm, signatureTitle: e.target.value })}
                  placeholder="Signature Role Title"
                  className="w-full rounded-xl border border-[#E5E7EB] bg-white px-3.5 py-2 text-sm"
                />
                <label className="flex items-center gap-2 text-xs font-bold">
                  <input
                    type="checkbox"
                    checked={Boolean(tplForm.isDefault)}
                    onChange={(e) => setTplForm({ ...tplForm, isDefault: e.target.checked })}
                    className="accent-[#86198F]"
                  />
                  Set as Default Template
                </label>
                <button type="submit" className="rounded-xl bg-[#86198F] px-5 py-2.5 text-xs font-bold text-white">
                  Save Template
                </button>
              </form>
            </div>
          ) : tab === 'policies' && policies ? (
            <form onSubmit={handleSavePolicy} className="max-w-xl space-y-4">
              <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
                <div>
                  <label className="block text-xs font-bold text-[#555555]">Default Passing %</label>
                  <input
                    type="number"
                    min={1}
                    max={100}
                    value={policies.defaultPassingPercent ?? 60}
                    onChange={(e) => setPolicies({ ...policies, defaultPassingPercent: e.target.value })}
                    className="mt-1 w-full rounded-xl border border-[#E5E7EB] px-3 py-2 text-sm font-bold"
                  />
                </div>
                <div>
                  <label className="block text-xs font-bold text-[#555555]">Default Max Attempts</label>
                  <input
                    type="number"
                    min={1}
                    value={policies.defaultMaxAttempts ?? 2}
                    onChange={(e) => setPolicies({ ...policies, defaultMaxAttempts: e.target.value })}
                    className="mt-1 w-full rounded-xl border border-[#E5E7EB] px-3 py-2 text-sm font-bold"
                  />
                </div>
                <div>
                  <label className="block text-xs font-bold text-[#555555]">Cert Expiry Days (Optional)</label>
                  <input
                    type="number"
                    min={1}
                    placeholder="Never expires"
                    value={policies.certificateExpiryDays ?? ''}
                    onChange={(e) => setPolicies({ ...policies, certificateExpiryDays: e.target.value || null })}
                    className="mt-1 w-full rounded-xl border border-[#E5E7EB] px-3 py-2 text-sm"
                  />
                </div>
              </div>

              <div className="space-y-2.5 text-xs font-semibold text-[#171717]">
                <label className="flex items-center gap-2">
                  <input
                    type="checkbox"
                    checked={Boolean(policies.autoIssueCertificateOnPublish)}
                    onChange={(e) => setPolicies({ ...policies, autoIssueCertificateOnPublish: e.target.checked })}
                    className="accent-[#86198F]"
                  />
                  Automatically Issue Certificate When Result is Published & Passing Criteria Met
                </label>
                <label className="flex items-center gap-2">
                  <input
                    type="checkbox"
                    checked={Boolean(policies.allowStudentReviewAfterPublish)}
                    onChange={(e) => setPolicies({ ...policies, allowStudentReviewAfterPublish: e.target.checked })}
                    className="accent-[#86198F]"
                  />
                  Allow Students to Inspect Question-wise Feedback After Result Publication
                </label>
                <label className="flex items-center gap-2">
                  <input
                    type="checkbox"
                    checked={Boolean(policies.requireAdminApprovalBeforePublish)}
                    onChange={(e) => setPolicies({ ...policies, requireAdminApprovalBeforePublish: e.target.checked })}
                    className="accent-[#86198F]"
                  />
                  Require Admin Approval Before Publishing Evaluation Results
                </label>
              </div>

              <button type="submit" className="rounded-xl bg-[#FF6B00] px-5 py-2.5 text-xs font-bold text-white hover:bg-[#E65D00]">
                Update Global Policies
              </button>
            </form>
          ) : (
            <div className="overflow-x-auto rounded-xl border border-[#E5E7EB]">
              <table className="w-full min-w-[780px] border-collapse text-left text-xs">
                <thead className="bg-[#F8F9FC] font-bold uppercase text-[#555555]">
                  <tr>
                    <th className="px-4 py-3">Timestamp</th>
                    <th className="px-4 py-3">Actor</th>
                    <th className="px-4 py-3">Action</th>
                    <th className="px-4 py-3">Entity</th>
                    <th className="px-4 py-3">Details</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#E5E7EB]">
                  {auditLogs.map((log) => (
                    <tr key={log.id}>
                      <td className="px-4 py-2.5 text-[#555555]">{log.createdAt ? new Date(log.createdAt).toLocaleString() : '—'}</td>
                      <td className="px-4 py-2.5 font-semibold">{log.actorEmail} ({log.actorRole})</td>
                      <td className="px-4 py-2.5 font-bold text-[#86198F]">{log.action}</td>
                      <td className="px-4 py-2.5">{log.entityType} #{log.entityId}</td>
                      <td className="px-4 py-2.5 text-[#555555]">{log.details}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>

      {/* Revoke Certificate Modal */}
      {revokeTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4 backdrop-blur-xs">
          <div className="w-full max-w-md rounded-2xl border border-[#E5E7EB] bg-white p-6 shadow-2xl space-y-4">
            <div className="flex items-center justify-between border-b border-[#E5E7EB] pb-3">
              <h3 className="text-base font-extrabold text-[#171717]">Revoke Certificate {revokeTarget.certificateId}</h3>
              <button type="button" onClick={() => setRevokeTarget(null)}><X className="h-5 w-5 text-[#555555]" /></button>
            </div>
            <form onSubmit={handleRevoke} className="space-y-4">
              <div>
                <label className="block text-xs font-bold text-[#555555]">Revocation Reason (Logged & Displayed on Public Verification)</label>
                <textarea
                  required
                  rows={3}
                  value={revokeReason}
                  onChange={(e) => setRevokeReason(e.target.value)}
                  placeholder="Specify audit or compliance reason..."
                  className="mt-1.5 w-full rounded-xl border border-[#E5E7EB] p-3 text-sm"
                />
              </div>
              <div className="flex justify-end gap-2">
                <button type="button" onClick={() => setRevokeTarget(null)} className="rounded-xl border border-[#E5E7EB] px-4 py-2 text-xs font-bold">Cancel</button>
                <button type="submit" disabled={submittingRevoke} className="rounded-xl bg-red-600 px-4 py-2 text-xs font-bold text-white">
                  {submittingRevoke ? 'Revoking...' : 'Confirm Revoke'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
