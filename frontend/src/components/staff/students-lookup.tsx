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
import { listAllLoans, type BorrowRecordResponse } from "@/lib/api/loans";
import type { ProfileResponse } from "@/lib/api/profile";
import { listStaffStudents } from "@/lib/api/users";
import { formatUtcDate } from "@/lib/format";
import { getClientAccessToken } from "@/lib/supabase/client-token";

export function StudentsLookupClient() {
  const [students, setStudents] = useState<ProfileResponse[]>([]);
  const [search, setSearch] = useState("");
  const [selected, setSelected] = useState<ProfileResponse | null>(null);
  const [studentLoans, setStudentLoans] = useState<BorrowRecordResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadingLoans, setLoadingLoans] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadStudents = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      const data = await listStaffStudents(token, {
        search: search.trim() || undefined,
        size: 20,
      });
      setStudents(data.content);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to load students.",
      );
    } finally {
      setLoading(false);
    }
  }, [search]);

  useEffect(() => {
    let cancelled = false;
    Promise.resolve().then(() => {
      if (!cancelled) void loadStudents();
    });
    return () => {
      cancelled = true;
    };
  }, [loadStudents]);

  async function handleInspect(student: ProfileResponse) {
    setSelected(student);
    setLoadingLoans(true);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      const loanPage = await listAllLoans(token, {
        studentId: student.id,
        size: 20,
      });
      setStudentLoans(loanPage.content);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to load student loans.",
      );
    } finally {
      setLoadingLoans(false);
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

      <div className="grid gap-5 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle>Student Directory</CardTitle>
            <CardDescription>
              Search by full name, email, or institutional student ID.
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-4">
            <Input
              id="student-search"
              placeholder="Search students..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />

            {loading ? (
              <div className="h-32 animate-pulse rounded-lg bg-surface-muted" />
            ) : students.length === 0 ? (
              <p className="rounded-lg border border-dashed border-border p-6 text-center text-sm text-foreground-muted">
                No students found.
              </p>
            ) : (
              <ul className="divide-y divide-border text-sm">
                {students.map((s) => (
                  <li
                    key={s.id}
                    className="flex items-center justify-between gap-3 py-2.5"
                  >
                    <div className="min-w-0">
                      <p className="truncate font-medium text-foreground">
                        {s.fullName}
                      </p>
                      <p className="truncate text-xs text-foreground-muted">
                        {s.email}
                        {s.studentId ? ` · ${s.studentId}` : ""}
                      </p>
                    </div>
                    <Button
                      size="sm"
                      variant={selected?.id === s.id ? "primary" : "outline"}
                      onClick={() => handleInspect(s)}
                    >
                      Inspect
                    </Button>
                  </li>
                ))}
              </ul>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>
              {selected ? selected.fullName : "Student Details"}
            </CardTitle>
            <CardDescription>
              {selected
                ? selected.email
                : "Select a student from the directory to inspect their profile and loan history."}
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-4">
            {!selected ? (
              <p className="text-sm text-foreground-muted">
                No student selected.
              </p>
            ) : (
              <>
                <dl className="divide-y divide-border text-sm">
                  <div className="flex justify-between py-2">
                    <dt className="text-foreground-muted">Student ID</dt>
                    <dd className="font-mono text-xs text-foreground">
                      {selected.studentId ?? "Not set"}
                    </dd>
                  </div>
                  <div className="flex justify-between py-2">
                    <dt className="text-foreground-muted">Department</dt>
                    <dd className="text-foreground">
                      {selected.department ?? "Not set"}
                    </dd>
                  </div>
                  <div className="flex justify-between py-2">
                    <dt className="text-foreground-muted">Status</dt>
                    <dd>
                      <Badge variant={selected.active ? "success" : "danger"}>
                        {selected.active ? "Active" : "Inactive"}
                      </Badge>
                    </dd>
                  </div>
                </dl>

                <div>
                  <h4 className="mb-2 text-sm font-semibold text-foreground">
                    Borrowing History ({studentLoans.length})
                  </h4>
                  {loadingLoans ? (
                    <div className="h-20 animate-pulse rounded-lg bg-surface-muted" />
                  ) : studentLoans.length === 0 ? (
                    <p className="text-sm text-foreground-muted">
                      No borrow records for this student.
                    </p>
                  ) : (
                    <ul className="divide-y divide-border text-sm">
                      {studentLoans.map((loan) => (
                        <li
                          key={loan.id}
                          className="flex items-center justify-between gap-2 py-2"
                        >
                          <div className="min-w-0">
                            <p className="truncate font-medium text-foreground">
                              {loan.bookTitle}
                            </p>
                            <p className="text-xs text-foreground-muted">
                              Due {formatUtcDate(loan.dueAt)}
                            </p>
                          </div>
                          <Badge
                            variant={
                              loan.overdue
                                ? "danger"
                                : loan.status === "RETURNED"
                                  ? "success"
                                  : "info"
                            }
                          >
                            {loan.overdue ? "OVERDUE" : loan.status}
                          </Badge>
                        </li>
                      ))}
                    </ul>
                  )}
                </div>
              </>
            )}
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
