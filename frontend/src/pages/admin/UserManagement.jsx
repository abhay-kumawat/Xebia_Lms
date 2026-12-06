import React, { useCallback, useEffect, useState } from 'react';
import {
  Users,
  GraduationCap,
  Presentation,
  ShieldCheck,
  UserCheck,
  MailCheck,
  UserX,
  UserPlus,
  Search,
  RefreshCw,
  Eye,
  Edit3,
  Shield,
  Power,
  Ban,
  CheckCircle2,
  Send,
  Trash2,
  Copy,
  X,
  ChevronLeft,
  ChevronRight,
  AlertTriangle,
} from 'lucide-react';
import PageHeader from '@/components/layout/PageHeader';
import { adminUserService } from '@/services/adminUserService';
import { useToast } from '@/hooks/useToast';
import { useAuth } from '@/hooks/useAuth';

const ROLE_STYLES = {
  ADMIN: 'bg-[#86198F]/10 text-[#86198F] border-[#86198F]/20',
  TEACHER: 'bg-[#FF6B00]/10 text-[#E65D00] border-[#FF6B00]/20',
  STUDENT: 'bg-[#01AC9F]/10 text-[#01857B] border-[#01AC9F]/20',
};

const STATUS_STYLES = {
  ACTIVE: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  PENDING: 'bg-amber-50 text-amber-700 border-amber-200',
  INACTIVE: 'bg-slate-100 text-slate-700 border-slate-200',
  SUSPENDED: 'bg-red-50 text-red-700 border-red-200',
};

const INVITE_STATUS_STYLES = {
  PENDING: 'bg-amber-50 text-amber-700 border-amber-200',
  ACCEPTED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  EXPIRED: 'bg-slate-100 text-slate-600 border-slate-200',
  REVOKED: 'bg-red-50 text-red-700 border-red-200',
};

function formatDate(iso) {
  if (!iso) return 'Never';
  try {
    return new Date(iso).toLocaleString(undefined, {
      dateStyle: 'medium',
      timeStyle: 'short',
    });
  } catch {
    return iso;
  }
}

export default function UserManagement() {
  const { showToast } = useToast();
  const { user: currentUser } = useAuth();

  const [activeTab, setActiveTab] = useState('users'); // 'users' | 'invitations'
  const [stats, setStats] = useState(null);
  const [loadingStats, setLoadingStats] = useState(true);

  // Users state
  const [usersData, setUsersData] = useState({ content: [], totalElements: 0, totalPages: 1, number: 0 });
  const [loadingUsers, setLoadingUsers] = useState(true);
  const [userSearch, setUserSearch] = useState('');
  const [roleFilter, setRoleFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [portalFilter, setPortalFilter] = useState('');
  const [userPage, setUserPage] = useState(0);

  // Invitations state
  const [invitesData, setInvitesData] = useState({ content: [], totalElements: 0, totalPages: 1, number: 0 });
  const [loadingInvites, setLoadingInvites] = useState(false);
  const [inviteSearch, setInviteSearch] = useState('');
  const [inviteStatusFilter, setInviteStatusFilter] = useState('');
  const [invitePage, setInvitePage] = useState(0);

  // Modals state
  const [inviteModalOpen, setInviteModalOpen] = useState(false);
  const [inviteForm, setInviteForm] = useState({
    fullName: '',
    email: '',
    role: 'TEACHER',
    assignedPortal: 'TEACHER',
  });
  const [submittingInvite, setSubmittingInvite] = useState(false);
  const [generatedInviteResult, setGeneratedInviteResult] = useState(null);

  const [viewUser, setViewUser] = useState(null);
  const [editUser, setEditUser] = useState(null);
  const [editForm, setEditForm] = useState({ fullName: '', role: 'STUDENT', assignedPortal: 'STUDENT', accountStatus: 'ACTIVE' });
  const [savingEdit, setSavingEdit] = useState(false);

  const [confirmDialog, setConfirmDialog] = useState(null);
  const [confirmLoading, setConfirmLoading] = useState(false);

  const loadStats = useCallback(async () => {
    setLoadingStats(true);
    try {
      const data = await adminUserService.getStats();
      setStats(data);
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to load user statistics', 'error');
    } finally {
      setLoadingStats(false);
    }
  }, [showToast]);

  const loadUsers = useCallback(async () => {
    setLoadingUsers(true);
    try {
      const data = await adminUserService.listUsers({
        search: userSearch,
        role: roleFilter,
        status: statusFilter,
        portal: portalFilter,
        page: userPage,
        size: 10,
      });
      setUsersData(data || { content: [], totalElements: 0, totalPages: 1, number: 0 });
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to load users directory', 'error');
    } finally {
      setLoadingUsers(false);
    }
  }, [userSearch, roleFilter, statusFilter, portalFilter, userPage, showToast]);

  const loadInvitations = useCallback(async () => {
    setLoadingInvites(true);
    try {
      const data = await adminUserService.listInvitations({
        search: inviteSearch,
        status: inviteStatusFilter,
        page: invitePage,
        size: 10,
      });
      setInvitesData(data || { content: [], totalElements: 0, totalPages: 1, number: 0 });
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to load invitations', 'error');
    } finally {
      setLoadingInvites(false);
    }
  }, [inviteSearch, inviteStatusFilter, invitePage, showToast]);

  useEffect(() => {
    loadStats();
  }, [loadStats]);

  useEffect(() => {
    loadUsers();
  }, [loadUsers]);

  useEffect(() => {
    if (activeTab === 'invitations') {
      loadInvitations();
    }
  }, [activeTab, loadInvitations]);

  const refreshAll = async () => {
    await Promise.all([loadStats(), loadUsers(), activeTab === 'invitations' ? loadInvitations() : Promise.resolve()]);
  };

  const handleOpenInviteModal = (defaultRole = 'TEACHER') => {
    setGeneratedInviteResult(null);
    setInviteForm({
      fullName: '',
      email: '',
      role: defaultRole,
      assignedPortal: defaultRole,
    });
    setInviteModalOpen(true);
  };

  const handleCreateInvitation = async (e) => {
    e.preventDefault();
    if (!inviteForm.fullName.trim() || !inviteForm.email.trim()) return;
    setSubmittingInvite(true);
    try {
      const result = await adminUserService.createInvitation(inviteForm);
      setGeneratedInviteResult(result);
      showToast(
        result.emailSent
          ? `Invitation email sent to ${inviteForm.email}`
          : 'Invitation generated! Share the invite link below.',
        'success'
      );
      await loadStats();
      await loadInvitations();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to create invitation', 'error');
    } finally {
      setSubmittingInvite(false);
    }
  };

  const handleOpenEdit = (user) => {
    setEditUser(user);
    setEditForm({
      fullName: user.fullName || '',
      role: user.role || 'STUDENT',
      assignedPortal: user.assignedPortal || 'STUDENT',
      accountStatus: user.accountStatus || 'ACTIVE',
    });
  };

  const handleSaveEdit = async (e) => {
    e.preventDefault();
    if (!editUser) return;
    setSavingEdit(true);
    try {
      await adminUserService.updateUser(editUser.id, editForm);
      showToast(`Updated ${editForm.fullName}'s profile and role`, 'success');
      setEditUser(null);
      await refreshAll();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to update user', 'error');
    } finally {
      setSavingEdit(false);
    }
  };

  const requestConfirmAction = ({ title, description, confirmLabel, tone = 'danger', onConfirm }) => {
    setConfirmDialog({ title, description, confirmLabel, tone, onConfirm });
  };

  const executeConfirmAction = async () => {
    if (!confirmDialog?.onConfirm) return;
    setConfirmLoading(true);
    try {
      await confirmDialog.onConfirm();
      setConfirmDialog(null);
      await refreshAll();
    } catch (err) {
      showToast(err?.response?.data?.message || 'Action failed', 'error');
    } finally {
      setConfirmLoading(false);
    }
  };

  const copyText = async (text) => {
    try {
      await navigator.clipboard.writeText(text);
      showToast('Invitation link copied to clipboard', 'success');
    } catch {
      showToast('Could not copy automatically. Please copy the link manually.', 'info');
    }
  };

  const statCards = [
    { label: 'Total Users', value: stats?.totalUsers ?? 0, icon: Users, color: '#86198F', bg: 'rgba(134, 25, 143, 0.10)' },
    { label: 'Total Students', value: stats?.totalStudents ?? 0, icon: GraduationCap, color: '#01AC9F', bg: 'rgba(1, 172, 159, 0.10)' },
    { label: 'Total Teachers', value: stats?.totalTeachers ?? 0, icon: Presentation, color: '#FF6B00', bg: 'rgba(255, 107, 0, 0.10)' },
    { label: 'Total Admins', value: stats?.totalAdmins ?? 0, icon: ShieldCheck, color: '#86198F', bg: 'rgba(134, 25, 143, 0.10)' },
    { label: 'Active Users', value: stats?.activeUsers ?? 0, icon: UserCheck, color: '#10B981', bg: 'rgba(16, 185, 129, 0.10)' },
    { label: 'Pending Invites', value: stats?.pendingInvitations ?? 0, icon: MailCheck, color: '#F59E0B', bg: 'rgba(245, 158, 11, 0.12)' },
    { label: 'Inactive Users', value: stats?.inactiveUsers ?? 0, icon: UserX, color: '#EF4444', bg: 'rgba(239, 68, 68, 0.10)' },
  ];

  return (
    <div className="space-y-6">
      <PageHeader
        title="User Management & Access Control"
        description="Manage Google OAuth accounts, send Teacher & Admin invitations, assign roles, and enforce portal permissions."
        action={
          <div className="flex flex-wrap items-center gap-2.5">
            <button
              type="button"
              onClick={refreshAll}
              className="inline-flex items-center gap-2 rounded-xl border border-[#E5E7EB] bg-white px-3.5 py-2.5 text-xs font-bold text-[#252525] transition-all hover:border-[#86198F]/40 hover:text-[#86198F]"
            >
              <RefreshCw className="h-3.5 w-3.5" />
              <span>Refresh</span>
            </button>
            <button
              type="button"
              onClick={() => handleOpenInviteModal('TEACHER')}
              className="inline-flex items-center gap-2 rounded-xl bg-[#FF6B00] px-4 py-2.5 text-xs font-bold text-white shadow-sm transition-all hover:bg-[#E65D00]"
            >
              <UserPlus className="h-4 w-4" />
              <span>Invite Teacher / Add User</span>
            </button>
          </div>
        }
      />

      {/* A. 7 KPI Statistics Cards */}
      <div className="grid grid-cols-2 gap-3 sm:grid-cols-4 xl:grid-cols-7">
        {statCards.map((card) => {
          const Icon = card.icon;
          return (
            <div
              key={card.label}
              className="rounded-2xl border border-[#E5E7EB] bg-white p-4 shadow-xs transition-all hover:border-[#86198F]/25"
            >
              <div className="flex items-center justify-between">
                <div
                  className="flex h-9 w-9 items-center justify-center rounded-xl"
                  style={{ backgroundColor: card.bg, color: card.color }}
                >
                  <Icon className="h-4 w-4" />
                </div>
              </div>
              <p className="mt-3 text-2xl font-extrabold tracking-tight text-[#171717]">
                {loadingStats ? '—' : card.value}
              </p>
              <p className="mt-0.5 text-xs font-semibold text-[#555555]">{card.label}</p>
            </div>
          );
        })}
      </div>

      {/* Tabs: Users Directory & Invitations */}
      <div className="rounded-2xl border border-[#E5E7EB] bg-white shadow-card">
        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-[#E5E7EB] px-6 py-4">
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => setActiveTab('users')}
              className={`rounded-xl px-4 py-2 text-xs font-bold transition-all ${
                activeTab === 'users'
                  ? 'bg-[#86198F] text-white shadow-xs'
                  : 'bg-[#F8F9FC] text-[#555555] hover:text-[#171717]'
              }`}
            >
              Users Directory ({usersData.totalElements ?? 0})
            </button>
            <button
              type="button"
              onClick={() => setActiveTab('invitations')}
              className={`rounded-xl px-4 py-2 text-xs font-bold transition-all ${
                activeTab === 'invitations'
                  ? 'bg-[#86198F] text-white shadow-xs'
                  : 'bg-[#F8F9FC] text-[#555555] hover:text-[#171717]'
              }`}
            >
              Invitations ({stats?.pendingInvitations ?? 0} Pending)
            </button>
          </div>
        </div>

        {activeTab === 'users' ? (
          <div className="p-6 space-y-5">
            {/* Search & Filters */}
            <div className="grid grid-cols-1 gap-3 md:grid-cols-5">
              <div className="relative md:col-span-2">
                <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#555555]" />
                <input
                  type="text"
                  value={userSearch}
                  onChange={(e) => {
                    setUserSearch(e.target.value);
                    setUserPage(0);
                  }}
                  placeholder="Search by full name or email..."
                  className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] py-2.5 pl-10 pr-4 text-sm text-[#171717] outline-none transition-all focus:border-[#86198F] focus:bg-white"
                />
              </div>

              <select
                value={roleFilter}
                onChange={(e) => {
                  setRoleFilter(e.target.value);
                  setUserPage(0);
                }}
                className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2.5 text-sm font-medium text-[#171717] outline-none focus:border-[#86198F]"
              >
                <option value="">All Roles</option>
                <option value="STUDENT">Student</option>
                <option value="TEACHER">Teacher</option>
                <option value="ADMIN">Admin</option>
              </select>

              <select
                value={statusFilter}
                onChange={(e) => {
                  setStatusFilter(e.target.value);
                  setUserPage(0);
                }}
                className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2.5 text-sm font-medium text-[#171717] outline-none focus:border-[#86198F]"
              >
                <option value="">All Statuses</option>
                <option value="ACTIVE">Active</option>
                <option value="PENDING">Pending</option>
                <option value="INACTIVE">Inactive</option>
                <option value="SUSPENDED">Suspended</option>
              </select>

              <select
                value={portalFilter}
                onChange={(e) => {
                  setPortalFilter(e.target.value);
                  setUserPage(0);
                }}
                className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2.5 text-sm font-medium text-[#171717] outline-none focus:border-[#86198F]"
              >
                <option value="">All Portals</option>
                <option value="STUDENT">Student Portal</option>
                <option value="TEACHER">Teacher Portal</option>
                <option value="ADMIN">Admin Dashboard</option>
              </select>
            </div>

            {/* Users Table */}
            <div className="overflow-x-auto rounded-xl border border-[#E5E7EB]">
              <table className="w-full min-w-[920px] border-collapse text-left text-sm">
                <thead className="bg-[#F8F9FC] text-xs font-bold uppercase tracking-wider text-[#555555]">
                  <tr>
                    <th className="px-4 py-3.5">User</th>
                    <th className="px-4 py-3.5">Role</th>
                    <th className="px-4 py-3.5">Assigned Portal</th>
                    <th className="px-4 py-3.5">Status</th>
                    <th className="px-4 py-3.5">Registered</th>
                    <th className="px-4 py-3.5">Last Login</th>
                    <th className="px-4 py-3.5 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#E5E7EB] bg-white">
                  {loadingUsers ? (
                    <tr>
                      <td colSpan={7} className="px-4 py-12 text-center text-sm text-[#555555]">
                        Loading users...
                      </td>
                    </tr>
                  ) : usersData.content?.length === 0 ? (
                    <tr>
                      <td colSpan={7} className="px-4 py-12 text-center text-sm text-[#555555]">
                        No users match your search and filters.
                      </td>
                    </tr>
                  ) : (
                    usersData.content.map((u) => {
                      const isSelf = currentUser?.email?.toLowerCase() === u.email?.toLowerCase();
                      const isActive = u.accountStatus === 'ACTIVE';
                      return (
                        <tr key={u.id} className="transition-colors hover:bg-[#F8F9FC]/70">
                          <td className="px-4 py-3.5">
                            <div className="flex items-center gap-3">
                              <img
                                src={
                                  u.profilePicture ||
                                  `https://api.dicebear.com/7.x/initials/svg?seed=${encodeURIComponent(u.fullName || u.email)}`
                                }
                                alt={u.fullName}
                                className="h-9 w-9 rounded-full border border-[#E5E7EB] object-cover"
                              />
                              <div className="min-w-0">
                                <p className="truncate font-bold text-[#171717]">
                                  {u.fullName} {isSelf && <span className="ml-1 text-[10px] font-bold text-[#86198F]">(You)</span>}
                                </p>
                                <p className="truncate text-xs text-[#555555]">{u.email}</p>
                              </div>
                            </div>
                          </td>
                          <td className="px-4 py-3.5">
                            <span className={`inline-flex rounded-lg border px-2.5 py-0.5 text-xs font-bold ${ROLE_STYLES[u.role] || ''}`}>
                              {u.role}
                            </span>
                          </td>
                          <td className="px-4 py-3.5">
                            <div className="flex flex-col gap-0.5">
                              <span className="text-xs font-semibold text-[#171717]">{u.assignedPortal}</span>
                              {u.portalAccessRevoked && (
                                <span className="text-[11px] font-bold text-red-600">Access Revoked</span>
                              )}
                            </div>
                          </td>
                          <td className="px-4 py-3.5">
                            <span className={`inline-flex rounded-lg border px-2.5 py-0.5 text-xs font-bold ${STATUS_STYLES[u.accountStatus] || ''}`}>
                              {u.accountStatus}
                            </span>
                          </td>
                          <td className="px-4 py-3.5 text-xs text-[#555555]">{formatDate(u.createdAt)}</td>
                          <td className="px-4 py-3.5 text-xs text-[#555555]">{formatDate(u.lastLoginAt)}</td>
                          <td className="px-4 py-3.5">
                            <div className="flex items-center justify-end gap-1.5">
                              <button
                                type="button"
                                title="View User Details"
                                onClick={() => setViewUser(u)}
                                className="rounded-lg border border-[#E5E7EB] p-1.5 text-[#555555] hover:border-[#86198F]/40 hover:text-[#86198F]"
                              >
                                <Eye className="h-3.5 w-3.5" />
                              </button>
                              <button
                                type="button"
                                title="Edit User / Change Role"
                                onClick={() => handleOpenEdit(u)}
                                className="rounded-lg border border-[#E5E7EB] p-1.5 text-[#555555] hover:border-[#86198F]/40 hover:text-[#86198F]"
                              >
                                <Edit3 className="h-3.5 w-3.5" />
                              </button>
                              <button
                                type="button"
                                disabled={isSelf}
                                title={isActive ? 'Deactivate Account' : 'Activate Account'}
                                onClick={() =>
                                  requestConfirmAction({
                                    title: isActive ? 'Deactivate User Account?' : 'Activate User Account?',
                                    description: isActive
                                      ? `${u.fullName} (${u.email}) will immediately lose access and active sessions will be revoked.`
                                      : `${u.fullName} (${u.email}) will regain access to the ${u.assignedPortal} portal.`,
                                    confirmLabel: isActive ? 'Deactivate' : 'Activate',
                                    tone: isActive ? 'danger' : 'primary',
                                    onConfirm: () =>
                                      adminUserService.updateUserStatus(u.id, isActive ? 'INACTIVE' : 'ACTIVE'),
                                  })
                                }
                                className="rounded-lg border border-[#E5E7EB] p-1.5 text-[#555555] hover:border-amber-300 hover:text-amber-700 disabled:cursor-not-allowed disabled:opacity-40"
                              >
                                <Power className="h-3.5 w-3.5" />
                              </button>
                              <button
                                type="button"
                                disabled={isSelf}
                                title={u.portalAccessRevoked ? 'Restore Portal Access' : 'Revoke Portal Access'}
                                onClick={() =>
                                  requestConfirmAction({
                                    title: u.portalAccessRevoked ? 'Restore Portal Access?' : 'Revoke Portal Access?',
                                    description: u.portalAccessRevoked
                                      ? `Restore ${u.assignedPortal} access for ${u.fullName}?`
                                      : `Block ${u.fullName} from entering the ${u.assignedPortal} portal immediately?`,
                                    confirmLabel: u.portalAccessRevoked ? 'Restore Access' : 'Revoke Access',
                                    tone: u.portalAccessRevoked ? 'primary' : 'danger',
                                    onConfirm: () =>
                                      adminUserService.updatePortalAccess(u.id, !u.portalAccessRevoked),
                                  })
                                }
                                className="rounded-lg border border-[#E5E7EB] p-1.5 text-[#555555] hover:border-red-300 hover:text-red-600 disabled:cursor-not-allowed disabled:opacity-40"
                              >
                                <Ban className="h-3.5 w-3.5" />
                              </button>
                            </div>
                          </td>
                        </tr>
                      );
                    })
                  )}
                </tbody>
              </table>
            </div>

            {/* Pagination */}
            <div className="flex items-center justify-between text-xs text-[#555555]">
              <span>
                Page {(usersData.number ?? 0) + 1} of {Math.max(1, usersData.totalPages ?? 1)} ·{' '}
                {usersData.totalElements ?? 0} total users
              </span>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  disabled={(usersData.number ?? 0) <= 0}
                  onClick={() => setUserPage((p) => Math.max(0, p - 1))}
                  className="inline-flex items-center gap-1 rounded-lg border border-[#E5E7EB] px-3 py-1.5 font-semibold text-[#171717] disabled:opacity-40"
                >
                  <ChevronLeft className="h-3.5 w-3.5" /> Prev
                </button>
                <button
                  type="button"
                  disabled={(usersData.number ?? 0) + 1 >= (usersData.totalPages ?? 1)}
                  onClick={() => setUserPage((p) => p + 1)}
                  className="inline-flex items-center gap-1 rounded-lg border border-[#E5E7EB] px-3 py-1.5 font-semibold text-[#171717] disabled:opacity-40"
                >
                  Next <ChevronRight className="h-3.5 w-3.5" />
                </button>
              </div>
            </div>
          </div>
        ) : (
          <div className="p-6 space-y-5">
            {/* Invitations Filter Bar */}
            <div className="grid grid-cols-1 gap-3 md:grid-cols-3">
              <div className="relative md:col-span-2">
                <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#555555]" />
                <input
                  type="text"
                  value={inviteSearch}
                  onChange={(e) => {
                    setInviteSearch(e.target.value);
                    setInvitePage(0);
                  }}
                  placeholder="Search invitations by name or email..."
                  className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] py-2.5 pl-10 pr-4 text-sm text-[#171717] outline-none focus:border-[#86198F] focus:bg-white"
                />
              </div>
              <select
                value={inviteStatusFilter}
                onChange={(e) => {
                  setInviteStatusFilter(e.target.value);
                  setInvitePage(0);
                }}
                className="rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2.5 text-sm font-medium text-[#171717] outline-none focus:border-[#86198F]"
              >
                <option value="">All Invitation Statuses</option>
                <option value="PENDING">Pending</option>
                <option value="ACCEPTED">Accepted</option>
                <option value="EXPIRED">Expired</option>
                <option value="REVOKED">Revoked</option>
              </select>
            </div>

            <div className="overflow-x-auto rounded-xl border border-[#E5E7EB]">
              <table className="w-full min-w-[820px] border-collapse text-left text-sm">
                <thead className="bg-[#F8F9FC] text-xs font-bold uppercase tracking-wider text-[#555555]">
                  <tr>
                    <th className="px-4 py-3.5">Invitee</th>
                    <th className="px-4 py-3.5">Role & Portal</th>
                    <th className="px-4 py-3.5">Status</th>
                    <th className="px-4 py-3.5">Expires</th>
                    <th className="px-4 py-3.5">Invited By</th>
                    <th className="px-4 py-3.5 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#E5E7EB] bg-white">
                  {loadingInvites ? (
                    <tr>
                      <td colSpan={6} className="px-4 py-12 text-center text-sm text-[#555555]">
                        Loading invitations...
                      </td>
                    </tr>
                  ) : invitesData.content?.length === 0 ? (
                    <tr>
                      <td colSpan={6} className="px-4 py-12 text-center text-sm text-[#555555]">
                        No invitations found.
                      </td>
                    </tr>
                  ) : (
                    invitesData.content.map((inv) => (
                      <tr key={inv.id} className="hover:bg-[#F8F9FC]/70">
                        <td className="px-4 py-3.5">
                          <p className="font-bold text-[#171717]">{inv.fullName}</p>
                          <p className="text-xs text-[#555555]">{inv.email}</p>
                        </td>
                        <td className="px-4 py-3.5">
                          <span className={`inline-flex rounded-lg border px-2.5 py-0.5 text-xs font-bold ${ROLE_STYLES[inv.role] || ''}`}>
                            {inv.role} · {inv.assignedPortal}
                          </span>
                        </td>
                        <td className="px-4 py-3.5">
                          <span className={`inline-flex rounded-lg border px-2.5 py-0.5 text-xs font-bold ${INVITE_STATUS_STYLES[inv.status] || ''}`}>
                            {inv.status}
                          </span>
                        </td>
                        <td className="px-4 py-3.5 text-xs text-[#555555]">{formatDate(inv.expiresAt)}</td>
                        <td className="px-4 py-3.5 text-xs text-[#555555]">{inv.invitedByEmail || 'Admin'}</td>
                        <td className="px-4 py-3.5">
                          <div className="flex items-center justify-end gap-1.5">
                            {inv.status !== 'ACCEPTED' && (
                              <>
                                <button
                                  type="button"
                                  title="Resend Invitation"
                                  onClick={async () => {
                                    try {
                                      const res = await adminUserService.resendInvitation(inv.id);
                                      if (res?.inviteLink) {
                                        setGeneratedInviteResult(res);
                                        setInviteModalOpen(true);
                                      }
                                      showToast('Invitation regenerated and resent', 'success');
                                      await refreshAll();
                                    } catch (err) {
                                      showToast(err?.response?.data?.message || 'Failed to resend invitation', 'error');
                                    }
                                  }}
                                  className="inline-flex items-center gap-1 rounded-lg border border-[#E5E7EB] px-2.5 py-1.5 text-xs font-semibold text-[#171717] hover:border-[#86198F]/40 hover:text-[#86198F]"
                                >
                                  <Send className="h-3 w-3" /> Resend
                                </button>
                                <button
                                  type="button"
                                  title="Revoke Invitation"
                                  onClick={() =>
                                    requestConfirmAction({
                                      title: 'Revoke Invitation?',
                                      description: `The invitation link for ${inv.email} will stop working immediately.`,
                                      confirmLabel: 'Revoke Invitation',
                                      tone: 'danger',
                                      onConfirm: () => adminUserService.revokeInvitation(inv.id),
                                    })
                                  }
                                  className="inline-flex items-center gap-1 rounded-lg border border-[#E5E7EB] px-2.5 py-1.5 text-xs font-semibold text-red-600 hover:border-red-300 hover:bg-red-50"
                                >
                                  <Trash2 className="h-3 w-3" /> Revoke
                                </button>
                              </>
                            )}
                          </div>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>
        )}
      </div>

      {/* Add User / Invite Modal */}
      {inviteModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4 backdrop-blur-xs">
          <div className="w-full max-w-md rounded-2xl border border-[#E5E7EB] bg-white p-6 shadow-2xl">
            <div className="flex items-center justify-between border-b border-[#E5E7EB] pb-4">
              <div>
                <h2 className="text-lg font-extrabold text-[#171717]">Invite User via Google OAuth</h2>
                <p className="text-xs text-[#555555]">Send a secure, single-use invitation email</p>
              </div>
              <button type="button" onClick={() => setInviteModalOpen(false)} className="rounded-lg p-1 text-[#555555] hover:bg-slate-100">
                <X className="h-5 w-5" />
              </button>
            </div>

            {generatedInviteResult ? (
              <div className="mt-5 space-y-4">
                <div className="flex items-start gap-3 rounded-xl border border-emerald-200 bg-emerald-50 p-3.5 text-xs text-emerald-900">
                  <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600" />
                  <div>
                    <p className="font-bold">Invitation Ready for {generatedInviteResult.invitation?.email}</p>
                    <p className="mt-0.5">
                      {generatedInviteResult.emailSent
                        ? 'An invitation email has been dispatched via SMTP.'
                        : 'SMTP is in local dev mode — copy and share the invitation link below directly.'}
                    </p>
                  </div>
                </div>

                <div className="space-y-1.5">
                  <label className="text-xs font-bold uppercase tracking-wider text-[#555555]">
                    Direct Invitation Link
                  </label>
                  <div className="flex items-center gap-2">
                    <input
                      readOnly
                      value={generatedInviteResult.inviteLink || ''}
                      className="w-full rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] px-3 py-2 font-mono text-xs text-[#171717]"
                    />
                    <button
                      type="button"
                      onClick={() => copyText(generatedInviteResult.inviteLink)}
                      className="inline-flex shrink-0 items-center gap-1 rounded-xl bg-[#86198F] px-3 py-2 text-xs font-bold text-white hover:bg-[#701a75]"
                    >
                      <Copy className="h-3.5 w-3.5" /> Copy
                    </button>
                  </div>
                </div>

                <button
                  type="button"
                  onClick={() => setInviteModalOpen(false)}
                  className="w-full rounded-xl border border-[#E5E7EB] py-2.5 text-sm font-bold text-[#171717] hover:bg-slate-50"
                >
                  Done
                </button>
              </div>
            ) : (
              <form onSubmit={handleCreateInvitation} className="mt-5 space-y-4">
                <div>
                  <label className="block text-xs font-bold uppercase tracking-wider text-[#555555]">Full Name</label>
                  <input
                    required
                    value={inviteForm.fullName}
                    onChange={(e) => setInviteForm({ ...inviteForm, fullName: e.target.value })}
                    placeholder="Dr. Priya Sharma"
                    className="mt-1.5 w-full rounded-xl border border-[#E5E7EB] px-3.5 py-2.5 text-sm text-[#171717] outline-none focus:border-[#86198F]"
                  />
                </div>

                <div>
                  <label className="block text-xs font-bold uppercase tracking-wider text-[#555555]">Gmail / Google Email Address</label>
                  <input
                    type="email"
                    required
                    value={inviteForm.email}
                    onChange={(e) => setInviteForm({ ...inviteForm, email: e.target.value })}
                    placeholder="instructor@gmail.com"
                    className="mt-1.5 w-full rounded-xl border border-[#E5E7EB] px-3.5 py-2.5 text-sm text-[#171717] outline-none focus:border-[#86198F]"
                  />
                </div>

                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="block text-xs font-bold uppercase tracking-wider text-[#555555]">Role</label>
                    <select
                      value={inviteForm.role}
                      onChange={(e) =>
                        setInviteForm({ ...inviteForm, role: e.target.value, assignedPortal: e.target.value })
                      }
                      className="mt-1.5 w-full rounded-xl border border-[#E5E7EB] bg-white px-3 py-2.5 text-sm font-semibold text-[#171717] outline-none focus:border-[#86198F]"
                    >
                      <option value="TEACHER">Teacher</option>
                      <option value="STUDENT">Student</option>
                      <option value="ADMIN">Admin</option>
                    </select>
                  </div>

                  <div>
                    <label className="block text-xs font-bold uppercase tracking-wider text-[#555555]">Assigned Portal</label>
                    <select
                      value={inviteForm.assignedPortal}
                      onChange={(e) => setInviteForm({ ...inviteForm, assignedPortal: e.target.value })}
                      className="mt-1.5 w-full rounded-xl border border-[#E5E7EB] bg-white px-3 py-2.5 text-sm font-semibold text-[#171717] outline-none focus:border-[#86198F]"
                    >
                      <option value="TEACHER">Teacher Portal</option>
                      <option value="STUDENT">Student Portal</option>
                      <option value="ADMIN">Admin Dashboard</option>
                    </select>
                  </div>
                </div>

                <div className="flex items-center justify-end gap-2.5 pt-2">
                  <button
                    type="button"
                    onClick={() => setInviteModalOpen(false)}
                    className="rounded-xl border border-[#E5E7EB] px-4 py-2.5 text-xs font-bold text-[#555555] hover:bg-slate-50"
                  >
                    Cancel
                  </button>
                  <button
                    type="submit"
                    disabled={submittingInvite}
                    className="inline-flex items-center gap-2 rounded-xl bg-[#FF6B00] px-5 py-2.5 text-xs font-bold text-white shadow-sm hover:bg-[#E65D00] disabled:opacity-50"
                  >
                    <Send className="h-3.5 w-3.5" />
                    <span>{submittingInvite ? 'Sending...' : 'Send Invitation'}</span>
                  </button>
                </div>
              </form>
            )}
          </div>
        </div>
      )}

      {/* View User Modal */}
      {viewUser && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4 backdrop-blur-xs">
          <div className="w-full max-w-md rounded-2xl border border-[#E5E7EB] bg-white p-6 shadow-2xl">
            <div className="flex items-center justify-between border-b border-[#E5E7EB] pb-4">
              <h2 className="text-lg font-extrabold text-[#171717]">User Account Profile</h2>
              <button type="button" onClick={() => setViewUser(null)} className="rounded-lg p-1 text-[#555555] hover:bg-slate-100">
                <X className="h-5 w-5" />
              </button>
            </div>
            <div className="mt-5 space-y-4">
              <div className="flex items-center gap-3.5">
                <img
                  src={viewUser.profilePicture || `https://api.dicebear.com/7.x/initials/svg?seed=${encodeURIComponent(viewUser.fullName)}`}
                  alt={viewUser.fullName}
                  className="h-14 w-14 rounded-full border border-[#E5E7EB] object-cover"
                />
                <div>
                  <h3 className="text-base font-bold text-[#171717]">{viewUser.fullName}</h3>
                  <p className="text-xs text-[#555555]">{viewUser.email}</p>
                </div>
              </div>

              <div className="space-y-2 rounded-xl border border-[#E5E7EB] bg-[#F8F9FC] p-4 text-xs">
                <div className="flex justify-between"><span className="text-[#555555]">Google ID:</span><span className="font-mono font-semibold text-[#171717]">{viewUser.googleId || 'Password Seeded'}</span></div>
                <div className="flex justify-between"><span className="text-[#555555]">Role:</span><span className="font-bold text-[#86198F]">{viewUser.role}</span></div>
                <div className="flex justify-between"><span className="text-[#555555]">Assigned Portal:</span><span className="font-semibold text-[#171717]">{viewUser.assignedPortal}</span></div>
                <div className="flex justify-between"><span className="text-[#555555]">Status:</span><span className="font-semibold text-[#171717]">{viewUser.accountStatus}</span></div>
                <div className="flex justify-between"><span className="text-[#555555]">Email Verified:</span><span className="font-semibold text-[#171717]">{viewUser.emailVerified ? 'Verified' : 'Unverified'}</span></div>
                <div className="flex justify-between"><span className="text-[#555555]">Registered At:</span><span className="font-medium text-[#171717]">{formatDate(viewUser.createdAt)}</span></div>
                <div className="flex justify-between"><span className="text-[#555555]">Last Login:</span><span className="font-medium text-[#171717]">{formatDate(viewUser.lastLoginAt)}</span></div>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Edit User & Role Modal */}
      {editUser && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4 backdrop-blur-xs">
          <div className="w-full max-w-md rounded-2xl border border-[#E5E7EB] bg-white p-6 shadow-2xl">
            <div className="flex items-center justify-between border-b border-[#E5E7EB] pb-4">
              <div>
                <h2 className="text-lg font-extrabold text-[#171717]">Edit User & Role</h2>
                <p className="text-xs text-[#555555]">{editUser.email}</p>
              </div>
              <button type="button" onClick={() => setEditUser(null)} className="rounded-lg p-1 text-[#555555] hover:bg-slate-100">
                <X className="h-5 w-5" />
              </button>
            </div>

            <form onSubmit={handleSaveEdit} className="mt-5 space-y-4">
              <div>
                <label className="block text-xs font-bold uppercase tracking-wider text-[#555555]">Full Name</label>
                <input
                  required
                  value={editForm.fullName}
                  onChange={(e) => setEditForm({ ...editForm, fullName: e.target.value })}
                  className="mt-1.5 w-full rounded-xl border border-[#E5E7EB] px-3.5 py-2.5 text-sm text-[#171717] outline-none focus:border-[#86198F]"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-bold uppercase tracking-wider text-[#555555]">Role</label>
                  <select
                    value={editForm.role}
                    onChange={(e) => setEditForm({ ...editForm, role: e.target.value, assignedPortal: e.target.value })}
                    className="mt-1.5 w-full rounded-xl border border-[#E5E7EB] bg-white px-3 py-2.5 text-sm font-semibold text-[#171717] outline-none focus:border-[#86198F]"
                  >
                    <option value="STUDENT">Student</option>
                    <option value="TEACHER">Teacher</option>
                    <option value="ADMIN">Admin</option>
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-bold uppercase tracking-wider text-[#555555]">Assigned Portal</label>
                  <select
                    value={editForm.assignedPortal}
                    onChange={(e) => setEditForm({ ...editForm, assignedPortal: e.target.value })}
                    className="mt-1.5 w-full rounded-xl border border-[#E5E7EB] bg-white px-3 py-2.5 text-sm font-semibold text-[#171717] outline-none focus:border-[#86198F]"
                  >
                    <option value="STUDENT">Student Portal</option>
                    <option value="TEACHER">Teacher Portal</option>
                    <option value="ADMIN">Admin Dashboard</option>
                  </select>
                </div>
              </div>

              <div>
                <label className="block text-xs font-bold uppercase tracking-wider text-[#555555]">Account Status</label>
                <select
                  value={editForm.accountStatus}
                  onChange={(e) => setEditForm({ ...editForm, accountStatus: e.target.value })}
                  className="mt-1.5 w-full rounded-xl border border-[#E5E7EB] bg-white px-3 py-2.5 text-sm font-semibold text-[#171717] outline-none focus:border-[#86198F]"
                >
                  <option value="ACTIVE">Active</option>
                  <option value="PENDING">Pending</option>
                  <option value="INACTIVE">Inactive</option>
                  <option value="SUSPENDED">Suspended</option>
                </select>
              </div>

              <div className="flex items-center justify-end gap-2.5 pt-2">
                <button
                  type="button"
                  onClick={() => setEditUser(null)}
                  className="rounded-xl border border-[#E5E7EB] px-4 py-2.5 text-xs font-bold text-[#555555]"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={savingEdit}
                  className="inline-flex items-center gap-2 rounded-xl bg-[#86198F] px-5 py-2.5 text-xs font-bold text-white hover:bg-[#701a75] disabled:opacity-50"
                >
                  <Shield className="h-3.5 w-3.5" />
                  <span>{savingEdit ? 'Saving...' : 'Save Changes'}</span>
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Confirmation Dialog */}
      {confirmDialog && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4 backdrop-blur-xs">
          <div className="w-full max-w-sm rounded-2xl border border-[#E5E7EB] bg-white p-6 shadow-2xl">
            <div className="flex items-start gap-3">
              <div className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-xl ${confirmDialog.tone === 'danger' ? 'bg-red-50 text-red-600' : 'bg-[#86198F]/10 text-[#86198F]'}`}>
                <AlertTriangle className="h-5 w-5" />
              </div>
              <div>
                <h3 className="text-base font-extrabold text-[#171717]">{confirmDialog.title}</h3>
                <p className="mt-1.5 text-xs leading-relaxed text-[#555555]">{confirmDialog.description}</p>
              </div>
            </div>
            <div className="mt-6 flex justify-end gap-2.5">
              <button
                type="button"
                disabled={confirmLoading}
                onClick={() => setConfirmDialog(null)}
                className="rounded-xl border border-[#E5E7EB] px-4 py-2 text-xs font-bold text-[#555555]"
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={confirmLoading}
                onClick={executeConfirmAction}
                className={`rounded-xl px-4 py-2 text-xs font-bold text-white disabled:opacity-50 ${
                  confirmDialog.tone === 'danger' ? 'bg-red-600 hover:bg-red-700' : 'bg-[#86198F] hover:bg-[#701a75]'
                }`}
              >
                {confirmLoading ? 'Processing...' : confirmDialog.confirmLabel}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
