"use client";

import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { Suspense, useState, type FormEvent } from "react";
import { AuthShell } from "@/components/auth/auth-shell";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { isApiBaseUrlConfigured } from "@/lib/api/client";
import { ensureProvisionedProfile, getHomeRouteForRole } from "@/lib/api/profile";
import { isSupabaseConfigured } from "@/lib/env";
import { getSupabaseBrowserClient } from "@/lib/supabase/client";

function sanitizeNextPath(rawNext: string | null): string | null {
  if (!rawNext || !rawNext.startsWith("/") || rawNext.startsWith("//")) {
    return null;
  }
  return rawNext;
}

function formatAuthError(rawError: string | null): string | null {
  if (!rawError) return null;
  if (rawError === "session_expired") {
    return "Your session has expired. Please sign in again.";
  }
  if (rawError === "missing_verification_code") {
    return "Verification code was missing. Please request a new link.";
  }
  if (rawError === "auth_not_configured") {
    return "Supabase Auth is not configured yet.";
  }
  return decodeURIComponent(rawError);
}

function LoginForm() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const callbackError = searchParams.get("error");
  const nextPath = sanitizeNextPath(searchParams.get("next"));

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(
    formatAuthError(callbackError),
  );
  const [loading, setLoading] = useState(false);
  const configured = isSupabaseConfigured();

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError(null);

    const supabase = getSupabaseBrowserClient();
    if (!supabase) {
      setError(
        "Supabase Auth is not configured yet. Set NEXT_PUBLIC_SUPABASE_URL and NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY.",
      );
      return;
    }

    setLoading(true);
    try {
      const { data: signInData, error: signInError } =
        await supabase.auth.signInWithPassword({
          email: email.trim(),
          password,
        });

      if (signInError) {
        setError(signInError.message);
        return;
      }

      let targetPath = nextPath ?? "/portal";
      if (signInData.session?.access_token && isApiBaseUrlConfigured()) {
        try {
          const profile = await ensureProvisionedProfile(
            signInData.session.access_token,
          );
          if (!nextPath) {
            targetPath = getHomeRouteForRole(profile.role);
          }
        } catch {
          // Fallback to /portal so server-side guard handles error display cleanly
          targetPath = nextPath ?? "/portal";
        }
      }

      router.push(targetPath);
      router.refresh();
    } finally {
      setLoading(false);
    }
  }

  return (
    <AuthShell
      title="Sign in"
      description="Access your University Library account using your registered email and password."
      footer={
        <p>
          New to the library?{" "}
          <Link
            href="/register"
            className="font-medium text-primary underline-offset-4 hover:underline"
          >
            Create an account
          </Link>
        </p>
      }
    >
      {!configured && (
        <div
          role="status"
          className="rounded-lg border border-warning/30 bg-warning-soft px-3.5 py-2.5 text-xs text-warning"
        >
          Supabase Auth environment variables are not configured yet. Forms are
          ready once{" "}
          <code className="font-mono">NEXT_PUBLIC_SUPABASE_URL</code> and{" "}
          <code className="font-mono">
            NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY
          </code>{" "}
          are set.
        </div>
      )}

      {error && (
        <div
          role="alert"
          className="rounded-lg border border-danger/30 bg-danger-soft px-3.5 py-2.5 text-sm text-danger"
        >
          {error}
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-4">
        <Input
          id="login-email"
          type="email"
          label="Email address"
          autoComplete="email"
          placeholder="student@university.edu"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          required
        />

        <div className="space-y-1.5">
          <Input
            id="login-password"
            type="password"
            label="Password"
            autoComplete="current-password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
          />
          <div className="flex justify-end">
            <Link
              href="/forgot-password"
              className="text-xs font-medium text-foreground-muted hover:text-foreground"
            >
              Forgot password?
            </Link>
          </div>
        </div>

        <Button
          type="submit"
          className="w-full"
          disabled={loading}
          aria-busy={loading}
        >
          {loading ? "Signing in..." : "Sign in"}
        </Button>
      </form>
    </AuthShell>
  );
}

export default function LoginPage() {
  return (
    <Suspense
      fallback={
        <AuthShell
          title="Sign in"
          description="Loading authentication form..."
        >
          <p className="text-sm text-foreground-muted">Loading...</p>
        </AuthShell>
      }
    >
      <LoginForm />
    </Suspense>
  );
}
