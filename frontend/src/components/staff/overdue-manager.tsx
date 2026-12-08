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
  confirmLoanReturn,
  listOverdueLoans,
  type BorrowRecordResponse,
} from "@/lib/api/loans";
import { dispatchOverdueNotifications } from "@/lib/api/notifications";
import { formatUtcDateTime } from "@/lib/format";
import { getClientAccessToken } from "@/lib/supabase/client-token";

export function OverdueManagerClient() {
  const [loans, setLoans] = useState<BorrowRecordResponse[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [dispatching, setDispatching] = useState(false);
  const [busyId, setBusyId] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      const data = await listOverdueLoans(token, { size: 30 });
      setLoans(data.content);
      setTotalElements(data.totalElements);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to load overdue loans.",
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let cancelled = false;
    Promise.resolve().then(() => {
      if (!cancelled) void load();
    });
    return () => {
      cancelled = true;
    };
  }, [load]);

  async function handleDispatch() {
    setDispatching(true);
    setError(null);
    setNotice(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      const count = await dispatchOverdueNotifications(token);
      setNotice(
        count > 0
          ? `Dispatched ${count} new overdue notification(s).`
          : "All overdue loans already have overdue notifications sent.",
      );
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : "Failed to dispatch overdue notifications.",
      );
    } finally {
      setDispatching(false);
    }
  }

  async function handleConfirmReturn(loan: BorrowRecordResponse) {
    setBusyId(loan.id);
    setError(null);
    setNotice(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      await confirmLoanReturn(token, loan.id);
      setNotice(
        `Confirmed physical return for "${loan.bookTitle}". Stock restored.`,
      );
      await load();
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to confirm return.",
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
        <CardHeader className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <CardTitle>Overdue Loans ({totalElements})</CardTitle>
            <CardDescription>
              Active loans past their UTC due date. Fine processing is out of
              scope for Release 1.
            </CardDescription>
          </div>
          <Button
            variant="secondary"
            disabled={dispatching}
            onClick={handleDispatch}
          >
            {dispatching ? "Dispatching..." : "Dispatch Overdue Notifications"}
          </Button>
        </CardHeader>
        <CardContent>
          {loading ? (
            <div className="h-28 animate-pulse rounded-lg bg-surface-muted" />
          ) : loans.length === 0 ? (
            <p className="rounded-lg border border-dashed border-border p-6 text-center text-sm text-foreground-muted">
              No overdue loans at this time.
            </p>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-border text-xs uppercase text-foreground-muted">
                  <tr>
                    <th className="py-2.5 pr-4">Book</th>
                    <th className="py-2.5 pr-4">Student</th>
                    <th className="py-2.5 pr-4">Due Date</th>
                    <th className="py-2.5 pr-4">Overdue</th>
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
                          Loan #{loan.id} · {loan.status}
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
                        {formatUtcDateTime(loan.dueAt)}
                      </td>
                      <td className="py-3 pr-4">
                        <Badge variant="danger">
                          {loan.overdueDays} day(s)
                        </Badge>
                      </td>
                      <td className="py-3 text-right">
                        <Button
                          size="sm"
                          variant="outline"
                          disabled={busyId === loan.id}
                          onClick={() => handleConfirmReturn(loan)}
                        >
                          Confirm Return
                        </Button>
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
