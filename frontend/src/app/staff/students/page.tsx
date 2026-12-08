import { PageHeader } from "@/components/layout/page-header";
import { StudentsLookupClient } from "@/components/staff/students-lookup";
import { requirePortalRole } from "@/lib/auth/portal-session";

export default async function StaffStudentsPage() {
  const ctx = await requirePortalRole(["ADMIN", "LIBRARIAN"], "/staff/students");
  if (ctx.status !== "ready") {
    return null;
  }

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Patron Inspection"
        title="Students"
        description="Search registered students and inspect their active or past borrow records."
      />
      <StudentsLookupClient />
    </div>
  );
}
