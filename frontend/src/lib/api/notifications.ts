import { apiFetch } from "@/lib/api/client";
import type { PageResponse } from "@/lib/api/types";

export interface NotificationResponse {
  id: number;
  type: string;
  title: string;
  message: string;
  read: boolean;
  readAt: string | null;
  referenceType: string | null;
  referenceId: number | null;
  createdAt: string;
}

export async function listMyNotifications(
  accessToken: string,
  params: { unreadOnly?: boolean; page?: number; size?: number } = {},
): Promise<PageResponse<NotificationResponse>> {
  const qs = new URLSearchParams();
  if (params.unreadOnly !== undefined)
    qs.set("unreadOnly", String(params.unreadOnly));
  if (params.page !== undefined) qs.set("page", String(params.page));
  if (params.size !== undefined) qs.set("size", String(params.size));
  const query = qs.toString();
  return apiFetch<PageResponse<NotificationResponse>>(
    `/api/v1/notifications${query ? `?${query}` : ""}`,
    { accessToken },
  );
}

export async function getUnreadNotificationCount(
  accessToken: string,
): Promise<number> {
  const data = await apiFetch<{ unreadCount: number }>(
    "/api/v1/notifications/unread-count",
    { accessToken },
  );
  return data.unreadCount;
}

export async function markNotificationRead(
  accessToken: string,
  id: number,
): Promise<NotificationResponse> {
  return apiFetch<NotificationResponse>(`/api/v1/notifications/${id}/read`, {
    method: "PATCH",
    accessToken,
  });
}

export async function markAllNotificationsRead(
  accessToken: string,
): Promise<number> {
  const data = await apiFetch<{ count: number }>(
    "/api/v1/notifications/read-all",
    {
      method: "PATCH",
      accessToken,
    },
  );
  return data.count;
}

export async function dispatchOverdueNotifications(
  accessToken: string,
): Promise<number> {
  const data = await apiFetch<{ count: number }>(
    "/api/v1/notifications/overdue/dispatch",
    {
      method: "POST",
      accessToken,
    },
  );
  return data.count;
}
