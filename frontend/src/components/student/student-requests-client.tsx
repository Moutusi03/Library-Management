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
import {
  cancelBookRequest,
  listMyRequests,
  type BookRequestResponse,
  type BookRequestStatus,
} from "@/lib/api/requests";
import { formatUtcDateTime } from "@/lib/format";
import { getClientAccessToken } from "@/lib/supabase/client-token";

const STATUS_FILTERS: Array<{ label: string; value: BookRequestStatus | "" }> =
  [
    { label: "All", value: "" },
    { label: "Pending", value: "PENDING" },
    { label: "Approved", value: "APPROVED" },
    { label: "Rejected", value: "REJECTED" },
    { label: "Cancelled", value: "CANCELLED" },
  ];

export function StudentRequestsClient() {
  const [requests, setRequests] = useState<BookRequestResponse[]>([]);
  const [statusFilter, setStatusFilter] = useState<BookRequestStatus | "">("");
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);

  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      const data = await listMyRequests(token, {
        status: statusFilter || undefined,
        page,
        size: 15,
      });
      setRequests(data.content);
      setTotalPages(data.totalPages);
      setTotalElements(data.totalElements);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to load your requests.",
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

  async function handleCancel(req: BookRequestResponse) {
    setBusyId(req.id);
    setError(null);
    setNotice(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      await cancelBookRequest(token, req.id);
      setNotice(`Cancelled borrow request for "${req.bookTitle}".`);
      await load();
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to cancel request.",
      );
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
            <CardTitle>My Borrow Requests ({totalElements})</CardTitle>
            <CardDescription>
              Track approval status or cancel pending requests before they are
              reviewed.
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
        <CardContent>
          {loading ? (
            <div className="space-y-2" role="status">
              {Array.from({ length: 3 }).map((_, idx) => (
                <div
                  key={idx}
                  className="h-14 animate-pulse rounded-lg bg-surface-muted"
                />
              ))}
              <span className="sr-only">Loading your requests...</span>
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
                    <th className="py-2.5 pr-4">Submitted</th>
                    <th className="py-2.5 pr-4">Status</th>
                    <th className="py-2.5 text-right">Action</th>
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
                            Your note: {req.notes}
                          </p>
                        )}
                      </td>
                      <td className="py-3 pr-4 text-xs text-foreground-muted">
                        {formatUtcDateTime(req.createdAt)}
                      </td>
                      <td className="py-3 pr-4">
                        {statusBadge(req.status)}
                        {req.status === "APPROVED" && (
                          <p className="mt-1 text-xs text-foreground-muted">
                            Approved — visit the library desk to collect your
                            copy.
                          </p>
                        )}
                        {req.rejectionReason && (
                          <p className="mt-1 text-xs text-danger">
                            Reason: {req.rejectionReason}
                          </p>
                        )}
                      </td>
                      <td className="py-3 text-right">
                        {req.status === "PENDING" && (
                          <Button
                            size="sm"
                            variant="danger"
                            disabled={busyId === req.id}
                            onClick={() => handleCancel(req)}
                          >
                            Cancel Request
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
            <div className="flex items-center justify-between pt-4 text-sm">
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
