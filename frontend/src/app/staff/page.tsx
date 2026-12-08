import { PageHeader } from "@/components/layout/page-header";
import { StaffOverviewClient } from "@/components/staff/staff-overview-client";
import { Badge } from "@/components/ui/badge";
import { requirePortalRole } from "@/lib/auth/portal-session";

export default async function StaffHomePage() {
  const ctx = await requirePortalRole(["ADMIN", "LIBRARIAN"], "/staff");
  if (ctx.status !== "ready") {
    return null;
  }

  const { profile } = ctx;
  const isAdmin = profile.role === "ADMIN";

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow={isAdmin ? "Admin Oversight" : "Librarian Desk"}
        title={`Welcome, ${profile.fullName}`}
        description="Live catalog, circulation, and borrowing metrics from the Spring Boot API."
        actions={
          <Badge variant={isAdmin ? "warning" : "info"}>{profile.role}</Badge>
        }
      />
      <StaffOverviewClient isAdmin={isAdmin} />
    </div>
  );
}
