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
import { issueLoan } from "@/lib/api/loans";
import {
  approveBookRequest,
  listAllRequests,
  rejectBookRequest,
  type BookRequestResponse,
  type BookRequestStatus,
} from "@/lib/api/requests";
import { formatUtcDateTime } from "@/lib/format";
import { getClientAccessToken } from "@/lib/supabase/client-token";

const STATUS_FILTERS: Array<{ label: string; value: BookRequestStatus | "" }> =
  [
    { label: "Pending", value: "PENDING" },
    { label: "Approved", value: "APPROVED" },
    { label: "Rejected", value: "REJECTED" },
    { label: "Cancelled", value: "CANCELLED" },
    { label: "All", value: "" },
  ];

export function RequestsManagerClient() {
  const [requests, setRequests] = useState<BookRequestResponse[]>([]);
  const [statusFilter, setStatusFilter] = useState<BookRequestStatus | "">(
    "PENDING",
  );
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);

  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const [rejectingReq, setRejectingReq] = useState<BookRequestResponse | null>(
    null,
  );
  const [rejectReason, setRejectReason] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      const data = await listAllRequests(token, {
        status: statusFilter || undefined,
        page,
        size: 15,
      });
      setRequests(data.content);
      setTotalPages(data.totalPages);
      setTotalElements(data.totalElements);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to load borrow requests.",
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

  async function handleApprove(req: BookRequestResponse) {
    setBusyId(req.id);
    setError(null);
    setNotice(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      await approveBookRequest(token, req.id);
      setNotice(
        `Approved request #${req.id} for "${req.bookTitle}". You can now issue the physical copy.`,
      );
      await load();
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to approve request.",
      );
    } finally {
      setBusyId(null);
    }
  }

  async function handleRejectSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!rejectingReq) return;
    setBusyId(rejectingReq.id);
    setError(null);
    setNotice(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      await rejectBookRequest(token, rejectingReq.id, rejectReason.trim());
      setNotice(`Rejected request #${rejectingReq.id}.`);
      setRejectingReq(null);
      setRejectReason("");
      await load();
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to reject request.",
      );
    } finally {
      setBusyId(null);
    }
  }

  async function handleIssue(req: BookRequestResponse) {
    setBusyId(req.id);
    setError(null);
    setNotice(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      const loan = await issueLoan(token, req.id);
      setNotice(
        `Issued "${loan.bookTitle}" to ${loan.studentName} (Loan #${loan.id}).`,
      );
      await load();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to issue book.");
    } finally {
      setBusyId(null);
    }
  }

  function statusBadge(status: BookRequestStatus) {
    switch (status) {
      case "PENDING":
        return <Badge variant="warning">PENDING</Badge>;
      case "APPROVED":
        return <Badge variant="info">APPROVED</Badge>;
      case "REJECTED":
        return <Badge variant="danger">REJECTED</Badge>;
      case "CANCELLED":
        return <Badge variant="neutral">CANCELLED</Badge>;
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
            <CardTitle>Borrow Requests ({totalElements})</CardTitle>
            <CardDescription>
              Approve or reject pending student requests, or issue approved
              copies at the desk.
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
          {rejectingReq && (
            <form
              onSubmit={handleRejectSubmit}
              className="flex flex-wrap items-end gap-3 rounded-xl border border-border bg-surface-muted/40 p-4"
            >
              <div className="min-w-64 flex-1">
                <Input
                  id="reject-reason"
                  label={`Rejection reason for "${rejectingReq.bookTitle}" (${rejectingReq.studentName})`}
                  placeholder="e.g. Copy reserved for faculty"
                  value={rejectReason}
                  onChange={(e) => setRejectReason(e.target.value)}
                  required
                />
              </div>
              <Button
                type="submit"
                size="sm"
                variant="danger"
                disabled={busyId === rejectingReq.id}
              >
                Confirm Reject
              </Button>
              <Button
                size="sm"
                variant="ghost"
                onClick={() => {
                  setRejectingReq(null);
                  setRejectReason("");
                }}
              >
                Cancel
              </Button>
            </form>
          )}

          {loading ? (
            <div className="space-y-2" role="status">
              {Array.from({ length: 4 }).map((_, idx) => (
                <div
                  key={idx}
                  className="h-12 animate-pulse rounded-lg bg-surface-muted"
                />
              ))}
              <span className="sr-only">Loading borrow requests...</span>
            </div>
          ) : requests.length === 0 ? (
            <p className="rounded-lg border border-dashed border-border p-6 text-center text-sm text-foreground-muted">
              No borrow requests found for this filter.
            </p>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-border text-xs uppercase text-foreground-muted">
                  <tr>
                    <th className="py-2.5 pr-4">Book</th>
                    <th className="py-2.5 pr-4">Student</th>
                    <th className="py-2.5 pr-4">Requested</th>
                    <th className="py-2.5 pr-4">Status</th>
                    <th className="py-2.5 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-border">
                  {requests.map((req) => (
                    <tr key={req.id}>
                      <td className="py-3 pr-4">
                        <p className="font-medium text-foreground">
                          {req.bookTitle}
                        </p>
                        <p className="text-xs text-foreground-muted">
                          {req.bookAuthor} · {req.categoryName}
                        </p>
                        {req.notes && (
                          <p className="mt-1 text-xs italic text-foreground-muted">
                            Note: {req.notes}
                          </p>
                        )}
                      </td>
                      <td className="py-3 pr-4">
                        <p className="font-medium text-foreground">
                          {req.studentName}
                        </p>
                        <p className="text-xs text-foreground-muted">
                          {req.studentEmail}
                          {req.studentNumber ? ` · ${req.studentNumber}` : ""}
                        </p>
                      </td>
                      <td className="py-3 pr-4 text-xs text-foreground-muted">
                        {formatUtcDateTime(req.createdAt)}
                      </td>
                      <td className="py-3 pr-4">
                        {statusBadge(req.status)}
                        {req.rejectionReason && (
                          <p className="mt-1 text-xs text-danger">
                            {req.rejectionReason}
                          </p>
                        )}
                      </td>
                      <td className="py-3 text-right">
                        <div className="flex flex-wrap justify-end gap-1.5">
                          {req.status === "PENDING" && (
                            <>
                              <Button
                                size="sm"
                                disabled={busyId === req.id}
                                onClick={() => handleApprove(req)}
                              >
                                Approve
                              </Button>
                              <Button
                                size="sm"
                                variant="danger"
                                disabled={busyId === req.id}
                                onClick={() => {
                                  setRejectingReq(req);
                                  setRejectReason("");
                                }}
                              >
                                Reject
                              </Button>
                            </>
                          )}
                          {req.status === "APPROVED" && (
                            <Button
                              size="sm"
                              variant="secondary"
                              disabled={busyId === req.id}
                              onClick={() => handleIssue(req)}
                            >
                              Issue Book
                            </Button>
                          )}
                        </div>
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
