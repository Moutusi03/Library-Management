import Link from "next/link";
import { PageHeader } from "@/components/layout/page-header";
import { StudentOverviewClient } from "@/components/student/student-overview-client";
import { Badge } from "@/components/ui/badge";
import { requirePortalRole } from "@/lib/auth/portal-session";

export default async function StudentHomePage() {
  const ctx = await requirePortalRole(["STUDENT"], "/student");
  if (ctx.status !== "ready") {
    return null;
  }

  const { profile } = ctx;

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Student Portal"
        title={`Welcome, ${profile.fullName}`}
        description="Browse the university catalog, track borrow requests, manage active loans, and view notifications."
        actions={
          <div className="flex items-center gap-2">
            <Badge variant="info">STUDENT</Badge>
            <Link
              href="/student/catalog"
              className="inline-flex h-9 items-center justify-center rounded-lg bg-primary px-3.5 text-xs font-medium text-primary-foreground hover:bg-primary-hover"
            >
              Browse Catalog
            </Link>
          </div>
        }
      />
      <StudentOverviewClient />
    </div>
  );
}
