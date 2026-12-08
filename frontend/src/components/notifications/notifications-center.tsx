"use client";

import { useCallback, useEffect, useState } from "react";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import {
  getUnreadNotificationCount,
  listMyNotifications,
  markAllNotificationsRead,
  markNotificationRead,
  type NotificationResponse,
} from "@/lib/api/notifications";
import { formatUtcDateTime } from "@/lib/format";
import { getClientAccessToken } from "@/lib/supabase/client-token";

export function NotificationsCenterClient() {
  const [items, setItems] = useState<NotificationResponse[]>([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [unreadOnly, setUnreadOnly] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      const [page, count] = await Promise.all([
        listMyNotifications(token, { unreadOnly, size: 30 }),
        getUnreadNotificationCount(token),
      ]);
      setItems(page.content);
      setUnreadCount(count);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to load notifications.",
      );
    } finally {
      setLoading(false);
    }
  }, [unreadOnly]);

  useEffect(() => {
    let cancelled = false;
    Promise.resolve().then(() => {
      if (!cancelled) void load();
    });
    return () => {
      cancelled = true;
    };
  }, [load]);

  async function handleMarkRead(id: number) {
    try {
      const token = await getClientAccessToken();
      if (!token) return;
      await markNotificationRead(token, id);
      await load();
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to mark as read.",
      );
    }
  }

  async function handleMarkAllRead() {
    try {
      const token = await getClientAccessToken();
      if (!token) return;
      await markAllNotificationsRead(token);
      await load();
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to mark all as read.",
      );
    }
  }

  return (
    <div className="space-y-5">
      {error && (
        <div
          role="alert"
          className="rounded-xl border border-danger/30 bg-danger-soft px-4 py-3 text-sm text-danger"
        >
          {error}
        </div>
      )}

      <Card>
        <CardHeader className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <CardTitle>Your Notifications ({unreadCount} unread)</CardTitle>
            <CardDescription>
              Private to your authenticated account.
            </CardDescription>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <Button
              size="sm"
              variant={unreadOnly ? "primary" : "outline"}
              onClick={() => setUnreadOnly((prev) => !prev)}
            >
              {unreadOnly ? "Showing Unread" : "Show Unread Only"}
            </Button>
            {unreadCount > 0 && (
              <Button size="sm" variant="secondary" onClick={handleMarkAllRead}>
                Mark all read
              </Button>
            )}
          </div>
        </CardHeader>
        <CardContent>
          {loading ? (
            <div className="h-28 animate-pulse rounded-lg bg-surface-muted" />
          ) : items.length === 0 ? (
            <p className="rounded-lg border border-dashed border-border p-6 text-center text-sm text-foreground-muted">
              No notifications to display.
            </p>
          ) : (
            <ul className="divide-y divide-border text-sm">
              {items.map((n) => (
                <li
                  key={n.id}
                  className="flex flex-wrap items-start justify-between gap-3 py-3"
                >
                  <div className="min-w-0 flex-1 space-y-1">
                    <div className="flex items-center gap-2">
                      <span className="font-medium text-foreground">
                        {n.title}
                      </span>
                      {!n.read && <Badge variant="info">Unread</Badge>}
                    </div>
                    <p className="text-foreground-muted">{n.message}</p>
                    <p className="text-xs text-foreground-muted">
                      {formatUtcDateTime(n.createdAt)}
                    </p>
                  </div>
                  {!n.read && (
                    <Button
                      size="sm"
                      variant="outline"
                      onClick={() => handleMarkRead(n.id)}
                    >
                      Mark read
                    </Button>
                  )}
                </li>
              ))}
            </ul>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
