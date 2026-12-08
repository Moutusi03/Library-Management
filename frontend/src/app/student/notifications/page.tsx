import { PageHeader } from "@/components/layout/page-header";
import { NotificationsCenterClient } from "@/components/notifications/notifications-center";
import { requirePortalRole } from "@/lib/auth/portal-session";

export default async function StudentNotificationsPage() {
  const ctx = await requirePortalRole(["STUDENT"], "/student/notifications");
  if (ctx.status !== "ready") {
    return null;
  }

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="My Inbox"
        title="Notifications"
        description="Updates on your borrow requests, issued books, overdue reminders, and confirmed returns."
      />
      <NotificationsCenterClient />
    </div>
  );
}
