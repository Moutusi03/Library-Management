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
  confirmLoanReturn,
  issueLoan,
  listAllLoans,
  listAllReturnRequests,
  rejectLoanReturn,
  type BorrowRecordResponse,
  type BorrowStatus,
  type ReturnRequestResponse,
} from "@/lib/api/loans";
import { listAllRequests, type BookRequestResponse } from "@/lib/api/requests";
import { formatUtcDate, formatUtcDateTime } from "@/lib/format";
import { getClientAccessToken } from "@/lib/supabase/client-token";

export function CirculationDeskClient() {
  const [approvedRequests, setApprovedRequests] = useState<
    BookRequestResponse[]
  >([]);
  const [pendingReturns, setPendingReturns] = useState<ReturnRequestResponse[]>(
    [],
  );
  const [loans, setLoans] = useState<BorrowRecordResponse[]>([]);
  const [loanStatusFilter, setLoanStatusFilter] = useState<BorrowStatus | "">(
    "",
  );
  const [loading, setLoading] = useState(true);
  const [busyKey, setBusyKey] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const [rejectingReturn, setRejectingReturn] =
    useState<ReturnRequestResponse | null>(null);
  const [rejectReason, setRejectReason] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");

      const [reqPage, retPage, loanPage] = await Promise.all([
        listAllRequests(token, { status: "APPROVED", size: 20 }),
        listAllReturnRequests(token, { status: "PENDING", size: 20 }),
        listAllLoans(token, {
          status: loanStatusFilter || undefined,
          size: 20,
        }),
      ]);

      setApprovedRequests(reqPage.content);
      setPendingReturns(retPage.content);
      setLoans(loanPage.content);
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : "Failed to load circulation desk data.",
      );
    } finally {
      setLoading(false);
    }
  }, [loanStatusFilter]);

  useEffect(() => {
    let cancelled = false;
    Promise.resolve().then(() => {
      if (!cancelled) void load();
    });
    return () => {
      cancelled = true;
    };
  }, [load]);

  async function handleIssue(req: BookRequestResponse) {
    setBusyKey(`issue-${req.id}`);
    setError(null);
    setNotice(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      const loan = await issueLoan(token, req.id);
      setNotice(
        `Issued "${loan.bookTitle}" to ${loan.studentName}. Due ${formatUtcDate(loan.dueAt)}.`,
      );
      await load();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to issue book.");
    } finally {
      setBusyKey(null);
    }
  }

  async function handleConfirmReturn(borrowRecordId: number, title: string) {
    setBusyKey(`confirm-${borrowRecordId}`);
    setError(null);
    setNotice(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      await confirmLoanReturn(token, borrowRecordId);
      setNotice(`Confirmed physical return for "${title}". Stock restored.`);
      await load();
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to confirm return.",
      );
    } finally {
      setBusyKey(null);
    }
  }

  async function handleRejectReturnSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!rejectingReturn) return;
    setBusyKey(`reject-${rejectingReturn.borrowRecordId}`);
    setError(null);
    setNotice(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      await rejectLoanReturn(
        token,
        rejectingReturn.borrowRecordId,
        rejectReason.trim(),
      );
      setNotice(
        `Cancelled return request for "${rejectingReturn.bookTitle}". Loan reverted to ISSUED.`,
      );
      setRejectingReturn(null);
      setRejectReason("");
      await load();
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to reject return request.",
      );
    } finally {
      setBusyKey(null);
    }
  }

  return (
    <div className="space-y-6">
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

      <div className="grid gap-5 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle>
              Approved Requests Ready to Issue ({approvedRequests.length})
            </CardTitle>
            <CardDescription>
              Atomically allocates 1 copy and creates a BorrowRecord.
            </CardDescription>
          </CardHeader>
          <CardContent>
            {loading ? (
              <div className="h-24 animate-pulse rounded-lg bg-surface-muted" />
            ) : approvedRequests.length === 0 ? (
              <p className="text-sm text-foreground-muted">
                No approved requests waiting for physical pickup.
              </p>
            ) : (
              <ul className="divide-y divide-border text-sm">
                {approvedRequests.map((req) => (
                  <li
                    key={req.id}
                    className="flex items-center justify-between gap-3 py-3"
                  >
                    <div className="min-w-0">
                      <p className="truncate font-medium text-foreground">
                        {req.bookTitle}
                      </p>
                      <p className="truncate text-xs text-foreground-muted">
                        {req.studentName} · Request #{req.id}
                      </p>
                    </div>
                    <Button
                      size="sm"
                      disabled={busyKey === `issue-${req.id}`}
                      onClick={() => handleIssue(req)}
                    >
                      Issue Copy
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
              Pending Return Requests ({pendingReturns.length})
            </CardTitle>
            <CardDescription>
              Confirm physical receipt to restore stock, or reject if not
              received.
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-3">
            {rejectingReturn && (
              <form
                onSubmit={handleRejectReturnSubmit}
                className="space-y-3 rounded-xl border border-border bg-surface-muted/40 p-3"
              >
                <Input
                  id="reject-return-reason"
                  label={`Reason for rejecting return of "${rejectingReturn.bookTitle}"`}
                  value={rejectReason}
                  onChange={(e) => setRejectReason(e.target.value)}
                  required
                />
                <div className="flex gap-2">
                  <Button type="submit" size="sm" variant="danger">
                    Confirm Reject
                  </Button>
                  <Button
                    size="sm"
                    variant="ghost"
                    onClick={() => {
                      setRejectingReturn(null);
                      setRejectReason("");
                    }}
                  >
                    Cancel
                  </Button>
                </div>
              </form>
            )}

            {loading ? (
              <div className="h-24 animate-pulse rounded-lg bg-surface-muted" />
            ) : pendingReturns.length === 0 ? (
              <p className="text-sm text-foreground-muted">
                No pending return requests in the queue.
              </p>
            ) : (
              <ul className="divide-y divide-border text-sm">
                {pendingReturns.map((rr) => (
                  <li
                    key={rr.id}
                    className="flex flex-wrap items-center justify-between gap-3 py-3"
                  >
                    <div className="min-w-0">
                      <p className="truncate font-medium text-foreground">
                        {rr.bookTitle}
                      </p>
                      <p className="truncate text-xs text-foreground-muted">
                        {rr.requestedByName} · Due {formatUtcDate(rr.dueAt)}
                        {rr.overdue ? " (Overdue)" : ""}
                      </p>
                      {rr.studentNote && (
                        <p className="text-xs italic text-foreground-muted">
                          Note: {rr.studentNote}
                        </p>
                      )}
                    </div>
                    <div className="flex gap-1.5">
                      <Button
                        size="sm"
                        disabled={busyKey === `confirm-${rr.borrowRecordId}`}
                        onClick={() =>
                          handleConfirmReturn(rr.borrowRecordId, rr.bookTitle)
                        }
                      >
                        Confirm Receipt
                      </Button>
                      <Button
                        size="sm"
                        variant="danger"
                        onClick={() => {
                          setRejectingReturn(rr);
                          setRejectReason("");
                        }}
                      >
                        Reject
                      </Button>
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <CardTitle>Borrow Records</CardTitle>
            <CardDescription>
              Inspect issued, return-requested, and returned loans.
            </CardDescription>
          </div>
          <div className="flex flex-wrap gap-1.5">
            {(
              [
                { label: "All", value: "" },
                { label: "Issued", value: "ISSUED" },
                { label: "Return Requested", value: "RETURN_REQUESTED" },
                { label: "Returned", value: "RETURNED" },
              ] as const
            ).map((f) => (
              <Button
                key={f.label}
                size="sm"
                variant={loanStatusFilter === f.value ? "primary" : "outline"}
                onClick={() => setLoanStatusFilter(f.value)}
              >
                {f.label}
              </Button>
            ))}
          </div>
        </CardHeader>
        <CardContent>
          {loading ? (
            <div className="h-28 animate-pulse rounded-lg bg-surface-muted" />
          ) : loans.length === 0 ? (
            <p className="rounded-lg border border-dashed border-border p-6 text-center text-sm text-foreground-muted">
              No borrow records match this filter.
            </p>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-border text-xs uppercase text-foreground-muted">
                  <tr>
                    <th className="py-2.5 pr-4">Book</th>
                    <th className="py-2.5 pr-4">Student</th>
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
                          Loan #{loan.id}
                        </p>
                      </td>
                      <td className="py-3 pr-4">
                        <p className="font-medium text-foreground">
                          {loan.studentName}
                        </p>
                        <p className="text-xs text-foreground-muted">
                          {loan.studentEmail}
                        </p>
                      </td>
                      <td className="py-3 pr-4 text-xs text-foreground-muted">
                        <div>Issued: {formatUtcDateTime(loan.issuedAt)}</div>
                        <div>Due: {formatUtcDateTime(loan.dueAt)}</div>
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
                        {loan.status !== "RETURNED" && (
                          <Button
                            size="sm"
                            variant="outline"
                            disabled={busyKey === `confirm-${loan.id}`}
                            onClick={() =>
                              handleConfirmReturn(loan.id, loan.bookTitle)
                            }
                          >
                            Confirm Return
                          </Button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
