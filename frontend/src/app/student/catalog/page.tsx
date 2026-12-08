import { PageHeader } from "@/components/layout/page-header";
import { StudentCatalogClient } from "@/components/student/student-catalog-client";
import { requirePortalRole } from "@/lib/auth/portal-session";

export default async function StudentCatalogPage() {
  const ctx = await requirePortalRole(["STUDENT"], "/student/catalog");
  if (ctx.status !== "ready") {
    return null;
  }

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Library Catalog"
        title="Browse & Search Books"
        description="Search published university titles, inspect availability, and submit borrow requests."
      />
      <StudentCatalogClient />
    </div>
  );
}
