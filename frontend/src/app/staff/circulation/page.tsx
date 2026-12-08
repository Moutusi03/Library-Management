import { PageHeader } from "@/components/layout/page-header";
import { CirculationDeskClient } from "@/components/staff/circulation-desk";
import { requirePortalRole } from "@/lib/auth/portal-session";

export default async function StaffCirculationPage() {
  const ctx = await requirePortalRole(
    ["ADMIN", "LIBRARIAN"],
    "/staff/circulation",
  );
  if (ctx.status !== "ready") {
    return null;
  }

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Circulation Desk"
        title="Issue & Returns"
        description="Issue physical copies for approved requests, confirm physical returns, and inspect active loans."
      />
      <CirculationDeskClient />
    </div>
  );
}
