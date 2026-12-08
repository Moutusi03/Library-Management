"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { Suspense, useState, type FormEvent } from "react";
import { AuthShell } from "@/components/auth/auth-shell";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { isSupabaseConfigured } from "@/lib/env";
import { getSupabaseBrowserClient } from "@/lib/supabase/client";

function VerifyEmailContent() {
  const searchParams = useSearchParams();
  const initialEmail = searchParams.get("email") ?? "";

  const [email, setEmail] = useState(initialEmail);
  const [error, setError] = useState<string | null>(null);
  const [statusMessage, setStatusMessage] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const configured = isSupabaseConfigured();

  async function handleResend(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError(null);
    setStatusMessage(null);

    const supabase = getSupabaseBrowserClient();
    if (!supabase) {
      setError(
        "Supabase Auth is not configured yet. Set NEXT_PUBLIC_SUPABASE_URL and NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY.",
      );
      return;
    }

    setLoading(true);
    try {
      const origin = window.location.origin;
      const { error: resendError } = await supabase.auth.resend({
        type: "signup",
        email: email.trim(),
        options: {
          emailRedirectTo: `${origin}/auth/callback?next=/portal`,
        },
      });

      if (resendError) {
        setError(resendError.message);
        return;
      }

      setStatusMessage(
        "Verification email resent. Check your inbox and spam folder, then open the confirmation link.",
      );
    } finally {
      setLoading(false);
    }
  }

  return (
    <AuthShell
      title="Verify your email"
      description="Confirm your university email address to activate your account and provision your library profile."
      footer={
        <p>
          Already verified?{" "}
          <Link
            href="/login"
            className="font-medium text-primary underline-offset-4 hover:underline"
          >
            Sign in
          </Link>
        </p>
      }
    >
      {!configured && (
        <div
          role="status"
          className="rounded-lg border border-warning/30 bg-warning-soft px-3.5 py-2.5 text-xs text-warning"
        >
          Supabase Auth environment variables are not configured yet.
        </div>
      )}

      <div
        role="status"
        className="rounded-lg border border-border bg-surface-muted px-3.5 py-3 text-sm text-foreground-muted"
      >
        {initialEmail ? (
          <>
            We sent a verification link to{" "}
            <span className="font-medium text-foreground">{initialEmail}</span>.
            Open the link in that email to complete sign-up.
          </>
        ) : (
          "Enter your registered email address below if you need us to resend your verification link."
        )}
      </div>

      {error && (
        <div
          role="alert"
          className="rounded-lg border border-danger/30 bg-danger-soft px-3.5 py-2.5 text-sm text-danger"
        >
          {error}
        </div>
      )}

      {statusMessage && (
        <div
          role="status"
          className="rounded-lg border border-success/30 bg-success-soft px-3.5 py-2.5 text-sm text-success"
        >
          {statusMessage}
        </div>
      )}

      <form onSubmit={handleResend} className="space-y-4">
        <Input
          id="verify-email-input"
          type="email"
          label="Email address"
          autoComplete="email"
          placeholder="student@university.edu"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          required
        />

        <Button type="submit" className="w-full" disabled={loading}>
          {loading ? "Sending..." : "Resend verification email"}
        </Button>
      </form>
    </AuthShell>
  );
}

export default function VerifyEmailPage() {
  return (
    <Suspense
      fallback={
        <div className="flex min-h-screen items-center justify-center bg-background text-sm text-foreground-muted">
          Loading verification details...
        </div>
      }
    >
      <VerifyEmailContent />
    </Suspense>
  );
}
