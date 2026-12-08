import { Suspense, type ReactNode } from "react";
import { PortalStatusCard } from "@/components/layout/portal-status-card";
import { StudentShell } from "@/components/layout/student-shell";
import { requirePortalRole } from "@/lib/auth/portal-session";

async function StudentLayoutContent({ children }: { children: ReactNode }) {
  const ctx = await requirePortalRole(["STUDENT"], "/student");

  if (ctx.status === "unconfigured") {
    return (
      <PortalStatusCard
        title="Student Portal Not Configured"
        badge="Pending Configuration"
        badgeVariant="warning"
        description={ctx.reason}
      />
    );
  }

  if (ctx.status === "error") {
    return (
      <PortalStatusCard
        title="Unable to Load Student Portal"
        badge="API Error"
        badgeVariant="danger"
        description={ctx.message}
        showSignOut
      />
    );
  }

  if (ctx.status === "inactive") {
    return (
      <PortalStatusCard
        title="Account Deactivated"
        badge="Access Suspended"
        badgeVariant="danger"
        description="Your student library account is currently inactive. Contact an administrator."
        showSignOut
      />
    );
  }

  return <StudentShell profile={ctx.profile}>{children}</StudentShell>;
}

export default function StudentLayout({ children }: { children: ReactNode }) {
  return (
    <Suspense
      fallback={
        <div
          role="status"
          aria-live="polite"
          className="flex min-h-screen items-center justify-center bg-background text-sm text-foreground-muted"
        >
          Loading student portal...
        </div>
      }
    >
      <StudentLayoutContent>{children}</StudentLayoutContent>
    </Suspense>
  );
}
