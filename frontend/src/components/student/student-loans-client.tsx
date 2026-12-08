"use client";

import { useCallback, useEffect, useState, type FormEvent } from "react";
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
import {
  listMyLoans,
  requestLoanReturn,
  type BorrowRecordResponse,
  type BorrowStatus,
} from "@/lib/api/loans";
import { formatUtcDateTime } from "@/lib/format";
import { getClientAccessToken } from "@/lib/supabase/client-token";

const STATUS_FILTERS: Array<{ label: string; value: BorrowStatus | "" }> = [
  { label: "All", value: "" },
  { label: "Active (Issued)", value: "ISSUED" },
  { label: "Return Requested", value: "RETURN_REQUESTED" },
  { label: "Returned History", value: "RETURNED" },
];

export function StudentLoansClient() {
  const [loans, setLoans] = useState<BorrowRecordResponse[]>([]);
  const [statusFilter, setStatusFilter] = useState<BorrowStatus | "">("");
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);

  const [returningLoan, setReturningLoan] =
    useState<BorrowRecordResponse | null>(null);
  const [studentNote, setStudentNote] = useState("");
  const [submitting, setSubmitting] = useState(false);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      const data = await listMyLoans(token, {
        status: statusFilter || undefined,
        page,
        size: 15,
      });
      setLoans(data.content);
      setTotalPages(data.totalPages);
      setTotalElements(data.totalElements);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to load your loans.",
      );
    } finally {
      setLoading(false);
    }
  }, [statusFilter, page]);

  useEffect(() => {
    let cancelled = false;
    Promise.resolve().then(() => {
      if (!cancelled) void load();
    });
    return () => {
      cancelled = true;
    };
  }, [load]);

  async function handleReturnSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!returningLoan) return;
    setSubmitting(true);
    setError(null);
    setNotice(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      await requestLoanReturn(
        token,
        returningLoan.id,
        studentNote.trim() || null,
      );
      setNotice(
        `Return request submitted for "${returningLoan.bookTitle}". Bring the physical copy to the library desk for confirmation.`,
      );
      setReturningLoan(null);
      setStudentNote("");
      await load();
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to request return.",
      );
    } finally {
      setSubmitting(false);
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
        <CardHeader className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <CardTitle>My Loans & Borrowing History ({totalElements})</CardTitle>
            <CardDescription>
              View due dates, overdue indicators, and initiate physical return
              requests.
            </CardDescription>
          </div>
          <div className="flex flex-wrap gap-1.5">
            {STATUS_FILTERS.map((f) => (
              <Button
                key={f.label}
                size="sm"
                variant={statusFilter === f.value ? "primary" : "outline"}
                onClick={() => {
                  setPage(0);
                  setStatusFilter(f.value);
                }}
              >
                {f.label}
              </Button>
            ))}
          </div>
        </CardHeader>
        <CardContent className="space-y-4">
          {returningLoan && (
            <form
              onSubmit={handleReturnSubmit}
              className="flex flex-wrap items-end gap-3 rounded-xl border border-border bg-surface-muted/40 p-4"
            >
              <div className="min-w-64 flex-1">
                <Input
                  id="return-note"
                  label={`Return note for "${returningLoan.bookTitle}" (optional)`}
                  placeholder="e.g. Returning at main desk today"
                  value={studentNote}
                  onChange={(e) => setStudentNote(e.target.value)}
                />
              </div>
              <Button type="submit" size="sm" disabled={submitting}>
                {submitting ? "Submitting..." : "Submit Return Request"}
              </Button>
              <Button
                size="sm"
                variant="ghost"
                onClick={() => {
                  setReturningLoan(null);
                  setStudentNote("");
                }}
              >
                Cancel
              </Button>
            </form>
          )}

          {loading ? (
            <div className="space-y-2" role="status">
              {Array.from({ length: 3 }).map((_, idx) => (
                <div
                  key={idx}
                  className="h-14 animate-pulse rounded-lg bg-surface-muted"
                />
              ))}
              <span className="sr-only">Loading your loans...</span>
            </div>
          ) : loans.length === 0 ? (
            <p className="rounded-lg border border-dashed border-border p-6 text-center text-sm text-foreground-muted">
              No loans found for this filter.
            </p>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-border text-xs uppercase text-foreground-muted">
                  <tr>
                    <th className="py-2.5 pr-4">Book</th>
                    <th className="py-2.5 pr-4">Issued / Due</th>
                    <th className="py-2.5 pr-4">Status</th>
                    <th className="py-2.5 text-right">Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-border">
                  {loans.map((loan) => (
                    <tr key={loan.id}>
                      <td className="py-3 pr-4">
                        <p className="font-medium text-foreground">
                          {loan.bookTitle}
                        </p>
                        <p className="text-xs text-foreground-muted">
                          {loan.bookAuthor} · {loan.categoryName}
                        </p>
                      </td>
                      <td className="py-3 pr-4 text-xs text-foreground-muted">
                        <div>Issued: {formatUtcDateTime(loan.issuedAt)}</div>
                        <div>Due: {formatUtcDateTime(loan.dueAt)}</div>
                        {loan.returnedAt && (
                          <div>
                            Returned: {formatUtcDateTime(loan.returnedAt)}
                          </div>
                        )}
                      </td>
                      <td className="py-3 pr-4">
                        <div className="flex flex-wrap gap-1">
                          <Badge
                            variant={
                              loan.status === "RETURNED"
                                ? "success"
                                : loan.status === "RETURN_REQUESTED"
                                  ? "warning"
                                  : "info"
                            }
                          >
                            {loan.status}
                          </Badge>
                          {loan.overdue && (
                            <Badge variant="danger">
                              {loan.overdueDays}d overdue
                            </Badge>
                          )}
                        </div>
                      </td>
                      <td className="py-3 text-right">
                        {loan.status === "ISSUED" && (
                          <Button
                            size="sm"
                            variant="outline"
                            onClick={() => {
                              setReturningLoan(loan);
                              setStudentNote("");
                            }}
                          >
                            Request Return
                          </Button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}

          {totalPages > 1 && (
            <div className="flex items-center justify-between pt-2 text-sm">
              <span className="text-foreground-muted">
                Page {page + 1} of {totalPages}
              </span>
              <div className="flex gap-2">
                <Button
                  size="sm"
                  variant="outline"
                  disabled={page === 0}
                  onClick={() => setPage((p) => Math.max(0, p - 1))}
                >
                  Previous
                </Button>
                <Button
                  size="sm"
                  variant="outline"
                  disabled={page + 1 >= totalPages}
                  onClick={() => setPage((p) => p + 1)}
                >
                  Next
                </Button>
              </div>
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
