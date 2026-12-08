import { Suspense, type ReactNode } from "react";
import { PortalStatusCard } from "@/components/layout/portal-status-card";
import { StaffShell } from "@/components/layout/staff-shell";
import { requirePortalRole } from "@/lib/auth/portal-session";

async function StaffLayoutContent({ children }: { children: ReactNode }) {
  const ctx = await requirePortalRole(["ADMIN", "LIBRARIAN"], "/staff");

  if (ctx.status === "unconfigured") {
    return (
      <PortalStatusCard
        title="Staff Portal Not Configured"
        badge="Pending Configuration"
        badgeVariant="warning"
        description={ctx.reason}
      />
    );
  }

  if (ctx.status === "error") {
    return (
      <PortalStatusCard
        title="Unable to Load Staff Portal"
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
        description="Your staff account is currently inactive. Contact an administrator."
        showSignOut
      />
    );
  }

  return <StaffShell profile={ctx.profile}>{children}</StaffShell>;
}

export default function StaffLayout({ children }: { children: ReactNode }) {
  return (
    <Suspense
      fallback={
        <div
          role="status"
          aria-live="polite"
          className="flex min-h-screen items-center justify-center bg-background text-sm text-foreground-muted"
        >
          Loading staff portal...
        </div>
      }
    >
      <StaffLayoutContent>{children}</StaffLayoutContent>
    </Suspense>
  );
}
