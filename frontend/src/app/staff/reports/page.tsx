import { PageHeader } from "@/components/layout/page-header";
import { StaffOverviewClient } from "@/components/staff/staff-overview-client";
import {
  Card,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { requirePortalRole } from "@/lib/auth/portal-session";

export default async function AdminReportsPage() {
  const ctx = await requirePortalRole(["ADMIN"], "/staff/reports");
  if (ctx.status !== "ready") {
    return null;
  }

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Admin Only"
        title="Reports & Operational Summary"
        description="Live catalog, circulation, overdue, and student counts from Spring Boot REST endpoints."
      />

      <StaffOverviewClient isAdmin />

      <Card>
        <CardHeader>
          <CardTitle>Audit Log Persistence</CardTitle>
          <CardDescription>
            All catalog, request, loan, return, user-role, and settings
            mutations are recorded in the PostgreSQL{" "}
            <code className="font-mono text-xs">audit_logs</code> table by the
            backend. A dedicated audit-log query endpoint is not yet exposed in
            the REST API.
          </CardDescription>
        </CardHeader>
      </Card>
    </div>
  );
}
