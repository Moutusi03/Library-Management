import Link from "next/link";
import { Suspense } from "react";
import { ProfileEditForm } from "@/components/auth/profile-edit-form";
import { SignOutButton } from "@/components/auth/sign-out-button";
import { PageHeader } from "@/components/layout/page-header";
import { Badge } from "@/components/ui/badge";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { getHomeRouteForRole } from "@/lib/api/profile";
import { getAuthenticatedPortalContext } from "@/lib/auth/portal-session";

async function AccountContent() {
  const ctx = await getAuthenticatedPortalContext("/account");

  if (ctx.status === "unconfigured") {
    return (
      <Card>
        <CardHeader>
          <div className="flex items-center justify-between">
            <CardTitle>Portal Setup Required</CardTitle>
            <Badge variant="warning">Pending Configuration</Badge>
          </div>
          <CardDescription>{ctx.reason}</CardDescription>
        </CardHeader>
        <CardContent>
          <Link
            href="/login"
            className="text-sm font-medium text-primary underline-offset-4 hover:underline"
          >
            Go to Sign in
          </Link>
        </CardContent>
      </Card>
    );
  }

  const { user } = ctx;

  const metadata = (user?.user_metadata ?? {}) as {
    full_name?: string;
    student_id?: string | null;
  };
  const emailVerified = Boolean(user?.email_confirmed_at);

  return (
    <div className="grid gap-5 sm:grid-cols-2">
      <Card>
        <CardHeader>
          <div className="flex items-center justify-between gap-2">
            <CardTitle>Supabase Auth Identity</CardTitle>
            <Badge variant={emailVerified ? "success" : "warning"}>
              {emailVerified ? "Email Verified" : "Verification Pending"}
            </Badge>
          </div>
          <CardDescription>
            Verified via Supabase Auth session cookies.
          </CardDescription>
        </CardHeader>
        <CardContent>
          <dl className="divide-y divide-border text-sm">
            <div className="flex justify-between gap-4 py-2.5">
              <dt className="text-foreground-muted">Email</dt>
              <dd className="font-medium text-foreground">{user?.email}</dd>
            </div>
            <div className="flex justify-between gap-4 py-2.5">
              <dt className="text-foreground-muted">Full name</dt>
              <dd className="font-medium text-foreground">
                {metadata.full_name || "Not provided"}
              </dd>
            </div>
            <div className="flex justify-between gap-4 py-2.5">
              <dt className="text-foreground-muted">Institutional ID</dt>
              <dd className="font-mono text-xs text-foreground">
                {metadata.student_id || "Not provided"}
              </dd>
            </div>
            <div className="flex justify-between gap-4 py-2.5">
              <dt className="text-foreground-muted">Auth UUID</dt>
              <dd className="font-mono text-xs text-foreground">{user?.id}</dd>
            </div>
          </dl>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <div className="flex items-center justify-between gap-2">
            <CardTitle>Backend Library Profile</CardTitle>
            {ctx.status === "ready" ? (
              <Badge variant="success">{ctx.profile.role}</Badge>
            ) : ctx.status === "inactive" ? (
              <Badge variant="danger">Inactive</Badge>
            ) : (
              <Badge variant="danger">Unavailable</Badge>
            )}
          </div>
          <CardDescription>
            Library roles (`ADMIN`, `LIBRARIAN`, `STUDENT`) and permissions are
            resolved by the Spring Boot API.
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-4 text-sm text-foreground-muted">
          {ctx.status === "ready" ? (
            <>
              <dl className="divide-y divide-border text-sm">
                <div className="flex justify-between gap-4 py-2">
                  <dt className="text-foreground-muted">Role</dt>
                  <dd className="font-medium text-foreground">
                    {ctx.profile.role}
                  </dd>
                </div>
                <div className="flex justify-between gap-4 py-2">
                  <dt className="text-foreground-muted">Department</dt>
                  <dd className="font-medium text-foreground">
                    {ctx.profile.department ?? "Not set"}
                  </dd>
                </div>
                <div className="flex justify-between gap-4 py-2">
                  <dt className="text-foreground-muted">Account status</dt>
                  <dd className="font-medium text-foreground">
                    {ctx.profile.active ? "Active" : "Inactive"}
                  </dd>
                </div>
              </dl>
              <div className="flex flex-wrap items-center gap-3">
                <Link
                  href={getHomeRouteForRole(ctx.profile.role)}
                  className="inline-flex h-9 items-center justify-center rounded-lg bg-primary px-3.5 text-sm font-medium text-primary-foreground hover:bg-primary-hover focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
                >
                  Open {ctx.profile.role === "STUDENT" ? "Student" : "Staff"} Portal
                </Link>
                <SignOutButton />
              </div>
              <ProfileEditForm profile={ctx.profile} />
            </>
          ) : (
            <>
              <p>
                {ctx.status === "error"
                  ? ctx.message
                  : "Your account is inactive. Contact an administrator."}
              </p>
              <SignOutButton />
            </>
          )}
        </CardContent>
      </Card>
    </div>
  );
}

export default function AccountPage() {
  return (
    <div className="min-h-screen bg-background text-foreground">
      <div className="mx-auto flex max-w-4xl flex-col gap-8 px-4 py-10 sm:px-6 lg:px-8">
        <PageHeader
          eyebrow="Protected Session"
          title="Account & Session"
          description="Protected route verifying Supabase Auth session persistence."
          actions={
            <Link
              href="/"
              className="inline-flex h-10 items-center justify-center rounded-lg border border-border bg-surface px-4 text-sm font-medium text-foreground transition-colors hover:bg-surface-muted"
            >
              Back to Home
            </Link>
          }
        />

        <Suspense
          fallback={
            <Card>
              <CardContent className="py-8 text-sm text-foreground-muted">
                Checking session...
              </CardContent>
            </Card>
          }
        >
          <AccountContent />
        </Suspense>
      </div>
    </div>
  );
}
