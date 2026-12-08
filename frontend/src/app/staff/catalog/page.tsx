import { PageHeader } from "@/components/layout/page-header";
import { CatalogManagerClient } from "@/components/staff/catalog-manager";
import { requirePortalRole } from "@/lib/auth/portal-session";

export default async function StaffCatalogPage() {
  const ctx = await requirePortalRole(["ADMIN", "LIBRARIAN"], "/staff/catalog");
  if (ctx.status !== "ready") {
    return null;
  }

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Catalog Management"
        title="Books & Categories"
        description="Manage library titles, ISBNs, stock levels, archival status, and academic categories."
      />
      <CatalogManagerClient />
    </div>
  );
}
