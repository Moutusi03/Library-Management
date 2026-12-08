import { redirect } from "next/navigation";
import { Suspense } from "react";
import { PortalStatusCard } from "@/components/layout/portal-status-card";
import { getHomeRouteForRole } from "@/lib/api/profile";
import { getAuthenticatedPortalContext } from "@/lib/auth/portal-session";

async function PortalContent() {
  const ctx = await getAuthenticatedPortalContext("/portal");

  if (ctx.status === "unconfigured") {
    return (
      <PortalStatusCard
        title="Portal Setup Required"
        badge="Pending Configuration"
        badgeVariant="warning"
        description={ctx.reason}
      />
    );
  }

  if (ctx.status === "error") {
    return (
      <PortalStatusCard
        title="Unable to Verify Profile"
        badge="API Unavailable"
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
        description="Your library account is currently inactive. Contact a library administrator to restore access."
        showSignOut
      />
    );
  }

  redirect(getHomeRouteForRole(ctx.profile.role));
}

export default function PortalRouterPage() {
  return (
    <Suspense
      fallback={
        <div
          role="status"
          aria-live="polite"
          className="flex min-h-screen items-center justify-center bg-background text-sm text-foreground-muted"
        >
          Verifying your library session...
        </div>
      }
    >
      <PortalContent />
    </Suspense>
  );
}
