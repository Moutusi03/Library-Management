"use client";

import { useCallback, useEffect, useState } from "react";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import type { ProfileResponse, UserRole } from "@/lib/api/profile";
import {
  listAdminUsers,
  updateAdminUserRole,
  updateAdminUserStatus,
} from "@/lib/api/users";
import { getClientAccessToken } from "@/lib/supabase/client-token";

export function UsersManagerClient({
  currentAdminId,
}: {
  currentAdminId: string;
}) {
  const [users, setUsers] = useState<ProfileResponse[]>([]);
  const [search, setSearch] = useState("");
  const [roleFilter, setRoleFilter] = useState<UserRole | "">("");
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      const data = await listAdminUsers(token, {
        role: roleFilter || undefined,
        search: search.trim() || undefined,
        size: 30,
      });
      setUsers(data.content);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to load users.");
    } finally {
      setLoading(false);
    }
  }, [roleFilter, search]);

  useEffect(() => {
    let cancelled = false;
    Promise.resolve().then(() => {
      if (!cancelled) void load();
    });
    return () => {
      cancelled = true;
    };
  }, [load]);

  async function handleRoleChange(user: ProfileResponse, newRole: UserRole) {
    if (user.role === newRole) return;
    setBusyId(user.id);
    setError(null);
    setNotice(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      await updateAdminUserRole(token, user.id, newRole);
      setNotice(`Updated role for ${user.fullName} to ${newRole}.`);
      await load();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to update role.");
    } finally {
      setBusyId(null);
    }
  }

  async function handleStatusToggle(user: ProfileResponse) {
    setBusyId(user.id);
    setError(null);
    setNotice(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      await updateAdminUserStatus(token, user.id, !user.active);
      setNotice(
        `${user.active ? "Deactivated" : "Activated"} account for ${user.fullName}.`,
      );
      await load();
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to update status.",
      );
    } finally {
      setBusyId(null);
    }
  }

  return (
    <div className="space-y-5">
      {error && (
        <div
          role="alert"
          className="rounded-xl border border-danger/30 bg-danger-soft px-4 py-3 text-sm text-danger"
        >
          {error}
        </div>
      )}

      {notice && (
        <div
          role="status"
          className="rounded-xl border border-success/30 bg-success-soft px-4 py-3 text-sm text-success"
        >
          {notice}
        </div>
      )}

      <Card>
        <CardHeader>
          <CardTitle>User Accounts ({users.length})</CardTitle>
          <CardDescription>
            Assign roles (`ADMIN`, `LIBRARIAN`, `STUDENT`) and manage account
            activation. Admins cannot modify their own role or deactivate
            themselves.
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          <div className="grid gap-3 sm:grid-cols-2">
            <Input
              id="admin-user-search"
              placeholder="Search name, email, or student ID..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
            <select
              aria-label="Filter by role"
              value={roleFilter}
              onChange={(e) => setRoleFilter(e.target.value as UserRole | "")}
              className="h-10 rounded-lg border border-border bg-surface px-3 text-sm text-foreground"
            >
              <option value="">All roles</option>
              <option value="ADMIN">ADMIN</option>
              <option value="LIBRARIAN">LIBRARIAN</option>
              <option value="STUDENT">STUDENT</option>
            </select>
          </div>

          {loading ? (
            <div className="h-28 animate-pulse rounded-lg bg-surface-muted" />
          ) : users.length === 0 ? (
            <p className="rounded-lg border border-dashed border-border p-6 text-center text-sm text-foreground-muted">
              No users match your search.
            </p>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-border text-xs uppercase text-foreground-muted">
                  <tr>
                    <th className="py-2.5 pr-4">User</th>
                    <th className="py-2.5 pr-4">Role</th>
                    <th className="py-2.5 pr-4">Status</th>
                    <th className="py-2.5 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-border">
                  {users.map((u) => {
                    const isSelf = u.id === currentAdminId;
                    return (
                      <tr key={u.id}>
                        <td className="py-3 pr-4">
                          <p className="font-medium text-foreground">
                            {u.fullName} {isSelf && "(You)"}
                          </p>
                          <p className="text-xs text-foreground-muted">
                            {u.email}
                            {u.studentId ? ` · ${u.studentId}` : ""}
                          </p>
                        </td>
                        <td className="py-3 pr-4">
                          <select
                            aria-label={`Role for ${u.fullName}`}
                            value={u.role}
                            disabled={isSelf || busyId === u.id}
                            onChange={(e) =>
                              handleRoleChange(u, e.target.value as UserRole)
                            }
                            className="h-9 rounded-lg border border-border bg-surface px-2.5 text-xs font-medium text-foreground disabled:opacity-50"
                          >
                            <option value="ADMIN">ADMIN</option>
                            <option value="LIBRARIAN">LIBRARIAN</option>
                            <option value="STUDENT">STUDENT</option>
                          </select>
                        </td>
                        <td className="py-3 pr-4">
                          <Badge variant={u.active ? "success" : "danger"}>
                            {u.active ? "Active" : "Inactive"}
                          </Badge>
                        </td>
                        <td className="py-3 text-right">
                          <Button
                            size="sm"
                            variant={u.active ? "danger" : "secondary"}
                            disabled={isSelf || busyId === u.id}
                            onClick={() => handleStatusToggle(u)}
                          >
                            {u.active ? "Deactivate" : "Activate"}
                          </Button>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
