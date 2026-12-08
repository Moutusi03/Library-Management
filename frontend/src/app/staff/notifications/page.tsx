import { PageHeader } from "@/components/layout/page-header";
import { NotificationsCenterClient } from "@/components/notifications/notifications-center";
import { requirePortalRole } from "@/lib/auth/portal-session";

export default async function StaffNotificationsPage() {
  const ctx = await requirePortalRole(
    ["ADMIN", "LIBRARIAN"],
    "/staff/notifications",
  );
  if (ctx.status !== "ready") {
    return null;
  }

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Account Inbox"
        title="Notifications"
        description="In-app notifications scoped to your own staff account."
      />
      <NotificationsCenterClient />
    </div>
  );
}
