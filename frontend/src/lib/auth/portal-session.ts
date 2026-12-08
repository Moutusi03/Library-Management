import { redirect } from "next/navigation";
import { connection } from "next/server";
import type { User } from "@supabase/supabase-js";
import { ApiError, isApiBaseUrlConfigured } from "@/lib/api/client";
import {
  ensureProvisionedProfile,
  getHomeRouteForRole,
  type ProfileResponse,
  type UserRole,
} from "@/lib/api/profile";
import { requireAuthenticatedUser } from "@/lib/supabase/session";

export type PortalContextResult =
  | { status: "unconfigured"; reason: string }
  | { status: "error"; message: string; user: User }
  | { status: "inactive"; profile: ProfileResponse; user: User }
  | { status: "ready"; profile: ProfileResponse; user: User };

export async function getAuthenticatedPortalContext(
  nextPath = "/portal",
): Promise<PortalContextResult> {
  await connection();
  const authState = await requireAuthenticatedUser(nextPath);

  if (!authState.configured || !authState.user || !authState.session) {
    return {
      status: "unconfigured",
      reason:
        "Supabase Auth environment variables are not configured yet (NEXT_PUBLIC_SUPABASE_URL and NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY).",
    };
  }

  if (!isApiBaseUrlConfigured()) {
    return {
      status: "unconfigured",
      reason:
        "Backend API base URL is not configured yet (NEXT_PUBLIC_API_BASE_URL).",
    };
  }

  const metadata = (authState.user.user_metadata ?? {}) as {
    full_name?: string;
    student_id?: string | null;
  };

  try {
    const profile = await ensureProvisionedProfile(
      authState.session.access_token,
      {
        fullName: metadata.full_name,
        studentId: metadata.student_id ?? null,
      },
    );

    if (!profile.active) {
      return { status: "inactive", profile, user: authState.user };
    }

    return { status: "ready", profile, user: authState.user };
  } catch (err) {
    const message =
      err instanceof ApiError
        ? err.message
        : "Unable to reach the library backend API to verify your profile.";
    return { status: "error", message, user: authState.user };
  }
}

export async function requirePortalRole(
  allowedRoles: UserRole[],
  nextPath: string,
): Promise<PortalContextResult> {
  const result = await getAuthenticatedPortalContext(nextPath);

  if (result.status === "ready" && !allowedRoles.includes(result.profile.role)) {
    redirect(getHomeRouteForRole(result.profile.role));
  }

  return result;
}
