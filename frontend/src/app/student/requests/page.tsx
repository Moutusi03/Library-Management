import { PageHeader } from "@/components/layout/page-header";
import { StudentRequestsClient } from "@/components/student/student-requests-client";
import { requirePortalRole } from "@/lib/auth/portal-session";

export default async function StudentRequestsPage() {
  const ctx = await requirePortalRole(["STUDENT"], "/student/requests");
  if (ctx.status !== "ready") {
    return null;
  }

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="My Requests"
        title="Borrow Request History"
        description="View your pending, approved, rejected, and cancelled book requests."
      />
      <StudentRequestsClient />
    </div>
  );
}
