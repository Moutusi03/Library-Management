import { PageHeader } from "@/components/layout/page-header";
import { OverdueManagerClient } from "@/components/staff/overdue-manager";
import { requirePortalRole } from "@/lib/auth/portal-session";

export default async function StaffOverduePage() {
  const ctx = await requirePortalRole(["ADMIN", "LIBRARIAN"], "/staff/overdue");
  if (ctx.status !== "ready") {
    return null;
  }

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Overdue Tracking"
        title="Overdue Loans"
        description="Monitor active overdue loans and idempotently dispatch in-app overdue reminders."
      />
      <OverdueManagerClient />
    </div>
  );
}
