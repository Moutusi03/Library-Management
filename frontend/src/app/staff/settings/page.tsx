import { PageHeader } from "@/components/layout/page-header";
import { SettingsManagerClient } from "@/components/staff/settings-manager";
import { requirePortalRole } from "@/lib/auth/portal-session";

export default async function AdminSettingsPage() {
  const ctx = await requirePortalRole(["ADMIN"], "/staff/settings");
  if (ctx.status !== "ready") {
    return null;
  }

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Admin Only"
        title="System Settings"
        description="Configure global borrowing duration, active-loan limits, and self-registration policy."
      />
      <SettingsManagerClient />
    </div>
  );
}
