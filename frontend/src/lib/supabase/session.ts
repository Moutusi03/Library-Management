import { redirect } from "next/navigation";
import type { Session, User } from "@supabase/supabase-js";
import { getSupabaseServerClient } from "@/lib/supabase/server";

export interface AuthSessionState {
  configured: boolean;
  user: User | null;
  session: Session | null;
}

/**
 * Reads the current Supabase Auth user on the server.
 * Note: This verifies Supabase Auth identity only; backend PostgreSQL profile
 * provisioning (`profiles`) is handled by Spring Boot in Phase 02/03.
 */
export async function getServerAuthState(): Promise<AuthSessionState> {
  const supabase = await getSupabaseServerClient();
  if (!supabase) {
    return { configured: false, user: null, session: null };
  }

  const {
    data: { user },
  } = await supabase.auth.getUser();

  if (!user) {
    return { configured: true, user: null, session: null };
  }

  const {
    data: { session },
  } = await supabase.auth.getSession();

  return { configured: true, user, session };
}

/**
 * Protects a Server Component route by redirecting unauthenticated visitors to /login.
 */
export async function requireAuthenticatedUser(nextPath = "/account") {
  const state = await getServerAuthState();

  if (!state.configured) {
    return state;
  }

  if (!state.user) {
    redirect(`/login?next=${encodeURIComponent(nextPath)}`);
  }

  return state;
}
