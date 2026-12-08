import { PageHeader } from "@/components/layout/page-header";
import { RequestsManagerClient } from "@/components/staff/requests-manager";
import { requirePortalRole } from "@/lib/auth/portal-session";

export default async function StaffRequestsPage() {
  const ctx = await requirePortalRole(["ADMIN", "LIBRARIAN"], "/staff/requests");
  if (ctx.status !== "ready") {
    return null;
  }

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Circulation Queue"
        title="Borrow Requests"
        description="Review student borrow requests, approve or reject with reason, and issue approved copies."
      />
      <RequestsManagerClient />
    </div>
  );
}
