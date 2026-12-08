import { PageHeader } from "@/components/layout/page-header";
import { UsersManagerClient } from "@/components/staff/users-manager";
import { requirePortalRole } from "@/lib/auth/portal-session";

export default async function AdminUsersPage() {
  const ctx = await requirePortalRole(["ADMIN"], "/staff/users");
  if (ctx.status !== "ready") {
    return null;
  }

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Admin Only"
        title="User Management"
        description="Manage library staff and student roles and account activation status."
      />
      <UsersManagerClient currentAdminId={ctx.profile.id} />
    </div>
  );
}
