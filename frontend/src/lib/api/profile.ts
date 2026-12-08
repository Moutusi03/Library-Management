import { ApiError, apiFetch } from "@/lib/api/client";

export type UserRole = "ADMIN" | "LIBRARIAN" | "STUDENT";

export interface ProfileResponse {
  id: string;
  email: string;
  fullName: string;
  studentId: string | null;
  department: string | null;
  phone: string | null;
  role: UserRole;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface ProvisionProfilePayload {
  fullName?: string;
  studentId?: string | null;
  department?: string | null;
  phone?: string | null;
}

export async function fetchMyProfile(
  accessToken: string,
): Promise<ProfileResponse> {
  return apiFetch<ProfileResponse>("/api/v1/me", {
    accessToken,
  });
}

export interface UpdateMyProfilePayload {
  fullName: string;
  studentId?: string | null;
  department?: string | null;
  phone?: string | null;
}

export async function updateMyProfile(
  accessToken: string,
  payload: UpdateMyProfilePayload,
): Promise<ProfileResponse> {
  return apiFetch<ProfileResponse>("/api/v1/me", {
    method: "PATCH",
    accessToken,
    body: payload,
  });
}

export async function provisionMyProfile(
  accessToken: string,
  payload: ProvisionProfilePayload = {},
): Promise<ProfileResponse> {
  return apiFetch<ProfileResponse>("/api/v1/me/provision", {
    method: "POST",
    accessToken,
    body: payload,
  });
}

/**
 * Resolves the authenticated user's backend profile from Spring Boot.
 * If the user has a valid Supabase JWT but has not yet been provisioned in `profiles`,
 * idempotently calls `/api/v1/me/provision`.
 */
export async function ensureProvisionedProfile(
  accessToken: string,
  fallbackPayload: ProvisionProfilePayload = {},
): Promise<ProfileResponse> {
  try {
    return await fetchMyProfile(accessToken);
  } catch (err) {
    if (err instanceof ApiError && (err.status === 403 || err.status === 404)) {
      return await provisionMyProfile(accessToken, fallbackPayload);
    }
    throw err;
  }
}

export function getHomeRouteForRole(role: UserRole): "/staff" | "/student" {
  return role === "STUDENT" ? "/student" : "/staff";
}
