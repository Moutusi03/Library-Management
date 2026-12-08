import { PageHeader } from "@/components/layout/page-header";
import { StudentLoansClient } from "@/components/student/student-loans-client";
import { requirePortalRole } from "@/lib/auth/portal-session";

export default async function StudentLoansPage() {
  const ctx = await requirePortalRole(["STUDENT"], "/student/loans");
  if (ctx.status !== "ready") {
    return null;
  }

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="My Borrowing"
        title="Loans & Returns"
        description="Track active due dates, overdue indicators, borrowing history, and initiate physical return requests."
      />
      <StudentLoansClient />
    </div>
  );
}
