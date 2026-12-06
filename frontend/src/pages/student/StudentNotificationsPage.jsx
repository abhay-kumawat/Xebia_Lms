import React, { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { BellRing, CheckCheck, Trash2, ArrowRight, RefreshCw } from 'lucide-react';
import PageHeader from '@/components/layout/PageHeader';
import { assessmentPlatformService } from '@/services/assessmentPlatformService';
import { useToast } from '@/hooks/useToast';

export default function StudentNotificationsPage() {
  const navigate = useNavigate();
  const { showToast } = useToast();
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await assessmentPlatformService.listNotifications();
      setNotifications(res.notifications || []);
      setUnreadCount(res.unreadCount || 0);
    } catch (err) {
      showToast(err?.response?.data?.message || 'Failed to load notifications', 'error');
    } finally {
      setLoading(false);
    }
  }, [showToast]);

  useEffect(() => {
    load();
  }, [load]);

  const handleMarkRead = async (n) => {
    try {
      if (!n.isRead) {
        await assessmentPlatformService.markNotificationRead(n.id);
      }
      if (n.actionUrl) navigate(n.actionUrl);
      else await load();
    } catch {
      // ignore
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Notifications"
        description={`${unreadCount} unread alert${unreadCount === 1 ? '' : 's'} across quiz assignments, published results, and certificates.`}
        action={
          <div className="flex gap-2">
            <button
              type="button"
              onClick={load}
              className="inline-flex items-center gap-1.5 rounded-xl border border-[#E5E7EB] bg-white px-3.5 py-2 text-xs font-bold text-[#171717]"
            >
              <RefreshCw className="h-3.5 w-3.5" /> Refresh
            </button>
            <button
              type="button"
              onClick={async () => {
                await assessmentPlatformService.markAllNotificationsRead();
                await load();
              }}
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#86198F] px-4 py-2 text-xs font-bold text-white"
            >
              <CheckCheck className="h-3.5 w-3.5" /> Mark All Read
            </button>
          </div>
        }
      />

      <div className="space-y-3">
        {loading ? (
          <div className="py-12 text-center text-sm text-[#555555]">Loading notifications...</div>
        ) : notifications.length === 0 ? (
          <div className="rounded-2xl border border-dashed border-[#E5E7EB] bg-white p-12 text-center text-sm text-[#555555]">
            <BellRing className="mx-auto mb-2 h-8 w-8 text-[#86198F]/40" />
            No notifications yet.
          </div>
        ) : (
          notifications.map((n) => (
            <div
              key={n.id}
              className={`flex items-start justify-between gap-4 rounded-2xl border bg-white p-4 shadow-xs transition-all ${
                n.isRead ? 'border-[#E5E7EB]' : 'border-[#86198F]/35 bg-[#86198F]/[0.02]'
              }`}
            >
              <div className="space-y-1">
                <div className="flex items-center gap-2">
                  {!n.isRead && <span className="h-2 w-2 rounded-full bg-[#FF6B00]" />}
                  <p className="text-sm font-extrabold text-[#171717]">{n.title}</p>
                  <span className="rounded-md bg-[#F8F9FC] px-2 py-0.5 text-[10px] font-bold uppercase text-[#555555]">
                    {n.type}
                  </span>
                </div>
                <p className="text-xs text-[#555555]">{n.message}</p>
                <p className="text-[11px] text-slate-400">
                  {n.createdAt ? new Date(n.createdAt).toLocaleString() : ''}
                </p>
              </div>

              <div className="flex items-center gap-2 shrink-0">
                {n.actionUrl && (
                  <button
                    type="button"
                    onClick={() => handleMarkRead(n)}
                    className="inline-flex items-center gap-1 rounded-xl bg-[#F8F9FC] px-3 py-1.5 text-xs font-bold text-[#86198F] hover:bg-[#86198F]/10"
                  >
                    Open <ArrowRight className="h-3 w-3" />
                  </button>
                )}
                <button
                  type="button"
                  onClick={async () => {
                    await assessmentPlatformService.deleteNotification(n.id);
                    await load();
                  }}
                  className="rounded-lg p-1.5 text-[#555555] hover:bg-red-50 hover:text-red-600"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            </div>
          ))
        )}
      </div>
    </div>
  );
}
