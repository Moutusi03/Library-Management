import { apiFetch } from "@/lib/api/client";
import type { ProfileResponse, UserRole } from "@/lib/api/profile";
import type { PageResponse } from "@/lib/api/types";

export async function listStaffStudents(
  accessToken: string,
  params: { search?: string; page?: number; size?: number } = {},
): Promise<PageResponse<ProfileResponse>> {
  const qs = new URLSearchParams();
  if (params.search) qs.set("search", params.search);
  if (params.page !== undefined) qs.set("page", String(params.page));
  if (params.size !== undefined) qs.set("size", String(params.size));
  const query = qs.toString();
  return apiFetch<PageResponse<ProfileResponse>>(
    `/api/v1/staff/students${query ? `?${query}` : ""}`,
    { accessToken },
  );
}

export async function listAdminUsers(
  accessToken: string,
  params: { role?: UserRole; search?: string; page?: number; size?: number } = {},
): Promise<PageResponse<ProfileResponse>> {
  const qs = new URLSearchParams();
  if (params.role) qs.set("role", params.role);
  if (params.search) qs.set("search", params.search);
  if (params.page !== undefined) qs.set("page", String(params.page));
  if (params.size !== undefined) qs.set("size", String(params.size));
  const query = qs.toString();
  return apiFetch<PageResponse<ProfileResponse>>(
    `/api/v1/admin/users${query ? `?${query}` : ""}`,
    { accessToken },
  );
}

export async function updateAdminUserRole(
  accessToken: string,
  userId: string,
  role: UserRole,
): Promise<ProfileResponse> {
  return apiFetch<ProfileResponse>(`/api/v1/admin/users/${userId}/role`, {
    method: "PATCH",
    accessToken,
    body: { role },
  });
}

export async function updateAdminUserStatus(
  accessToken: string,
  userId: string,
  active: boolean,
): Promise<ProfileResponse> {
  return apiFetch<ProfileResponse>(`/api/v1/admin/users/${userId}/status`, {
    method: "PATCH",
    accessToken,
    body: { active },
  });
}
