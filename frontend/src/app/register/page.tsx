"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState, type FormEvent } from "react";
import { AuthShell } from "@/components/auth/auth-shell";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { isApiBaseUrlConfigured } from "@/lib/api/client";
import { ensureProvisionedProfile, getHomeRouteForRole } from "@/lib/api/profile";
import { isSupabaseConfigured } from "@/lib/env";
import { getSupabaseBrowserClient } from "@/lib/supabase/client";

export default function RegisterPage() {
  const router = useRouter();
  const [fullName, setFullName] = useState("");
  const [studentId, setStudentId] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [successMessage, setSuccessMessage] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const configured = isSupabaseConfigured();

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError(null);
    setSuccessMessage(null);

    if (password.length < 8) {
      setError("Password must be at least 8 characters long.");
      return;
    }

    if (password !== confirmPassword) {
      setError("Passwords do not match.");
      return;
    }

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
      const { data, error: signUpError } = await supabase.auth.signUp({
        email: email.trim(),
        password,
        options: {
          emailRedirectTo: `${origin}/auth/callback?next=/portal`,
          data: {
            full_name: fullName.trim(),
            student_id: studentId.trim() || null,
          },
        },
      });

      if (signUpError) {
        setError(signUpError.message);
        return;
      }

      if (data.session) {
        let targetPath = "/portal";
        if (isApiBaseUrlConfigured()) {
          try {
            const profile = await ensureProvisionedProfile(
              data.session.access_token,
              {
                fullName: fullName.trim(),
                studentId: studentId.trim() || null,
              },
            );
            targetPath = getHomeRouteForRole(profile.role);
          } catch {
            targetPath = "/portal";
          }
        }
        router.push(targetPath);
        router.refresh();
      } else {
        router.push(
          `/verify-email?email=${encodeURIComponent(email.trim())}`,
        );
      }
    } finally {
      setLoading(false);
    }
  }

  return (
    <AuthShell
      title="Create an account"
      description="Register with Supabase Auth. Your library profile and role are provisioned on the backend after authentication."
      footer={
        <p>
          Already registered?{" "}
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

      {error && (
        <div
          role="alert"
          className="rounded-lg border border-danger/30 bg-danger-soft px-3.5 py-2.5 text-sm text-danger"
        >
          {error}
        </div>
      )}

      {successMessage && (
        <div
          role="status"
          className="rounded-lg border border-success/30 bg-success-soft px-3.5 py-2.5 text-sm text-success"
        >
          {successMessage}
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-4">
        <Input
          id="register-full-name"
          type="text"
          label="Full name"
          autoComplete="name"
          placeholder="Ayesha Rahman"
          value={fullName}
          onChange={(e) => setFullName(e.target.value)}
          required
        />

        <Input
          id="register-student-id"
          type="text"
          label="Institutional / Student ID"
          hint="Optional for staff; required for student borrowing."
          placeholder="STU-2026-0142"
          value={studentId}
          onChange={(e) => setStudentId(e.target.value)}
        />

        <Input
          id="register-email"
          type="email"
          label="Email address"
          autoComplete="email"
          placeholder="student@university.edu"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          required
        />

        <Input
          id="register-password"
          type="password"
          label="Password"
          autoComplete="new-password"
          hint="Minimum 8 characters."
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          required
        />

        <Input
          id="register-confirm-password"
          type="password"
          label="Confirm password"
          autoComplete="new-password"
          value={confirmPassword}
          onChange={(e) => setConfirmPassword(e.target.value)}
          required
        />

        <Button
          type="submit"
          className="w-full"
          disabled={loading}
          aria-busy={loading}
        >
          {loading ? "Creating account..." : "Create account"}
        </Button>
      </form>
    </AuthShell>
  );
}
