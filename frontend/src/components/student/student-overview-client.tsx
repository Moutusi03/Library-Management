"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { Badge } from "@/components/ui/badge";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import {
  listMyLoans,
  listMyOverdueLoans,
  type BorrowRecordResponse,
} from "@/lib/api/loans";
import { getUnreadNotificationCount } from "@/lib/api/notifications";
import { listMyRequests, type BookRequestResponse } from "@/lib/api/requests";
import { formatUtcDate } from "@/lib/format";
import { getClientAccessToken } from "@/lib/supabase/client-token";

interface StudentMetrics {
  activeLoansCount: number;
  pendingRequestsCount: number;
  overdueCount: number;
  unreadNotifications: number;
}

export function StudentOverviewClient() {
  const [metrics, setMetrics] = useState<StudentMetrics | null>(null);
  const [activeLoans, setActiveLoans] = useState<BorrowRecordResponse[]>([]);
  const [pendingRequests, setPendingRequests] = useState<BookRequestResponse[]>(
    [],
  );
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    async function load() {
      try {
        const token = await getClientAccessToken();
        if (!token) throw new Error("No active session token found.");

        const [issued, returnRequested, pendingReqs, overdue, unread] =
          await Promise.all([
            listMyLoans(token, { status: "ISSUED", size: 5 }),
            listMyLoans(token, { status: "RETURN_REQUESTED", size: 5 }),
            listMyRequests(token, { status: "PENDING", size: 5 }),
            listMyOverdueLoans(token, { size: 1 }),
            getUnreadNotificationCount(token),
          ]);

        if (!active) return;
        const combinedActive = [
          ...issued.content,
          ...returnRequested.content,
        ].slice(0, 5);
        setActiveLoans(combinedActive);
        setPendingRequests(pendingReqs.content);
        setMetrics({
          activeLoansCount:
            issued.totalElements + returnRequested.totalElements,
          pendingRequestsCount: pendingReqs.totalElements,
          overdueCount: overdue.totalElements,
          unreadNotifications: unread,
        });
      } catch (err) {
        if (!active) return;
        setError(
          err instanceof Error
            ? err.message
            : "Failed to load student dashboard data.",
        );
      } finally {
        if (active) setLoading(false);
      }
    }
    load();
    return () => {
      active = false;
    };
  }, []);

  if (loading) {
    return (
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4" role="status">
        {Array.from({ length: 4 }).map((_, idx) => (
          <div
            key={idx}
            className="h-28 animate-pulse rounded-xl border border-border bg-surface"
          />
        ))}
        <span className="sr-only">Loading student overview...</span>
      </div>
    );
  }

  if (error) {
    return (
      <div
        role="alert"
        className="rounded-xl border border-danger/30 bg-danger-soft p-4 text-sm text-danger"
      >
        {error}
      </div>
    );
  }

  const statCards = [
    {
      label: "Active Loans",
      value: metrics?.activeLoansCount ?? 0,
      href: "/student/loans",
    },
    {
      label: "Pending Requests",
      value: metrics?.pendingRequestsCount ?? 0,
      href: "/student/requests",
    },
    {
      label: "Overdue Loans",
      value: metrics?.overdueCount ?? 0,
      href: "/student/loans",
    },
    {
      label: "Unread Notifications",
      value: metrics?.unreadNotifications ?? 0,
      href: "/student/notifications",
    },
  ];

  return (
    <div className="space-y-6">
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {statCards.map((card) => (
          <Link
            key={card.label}
            href={card.href}
            className="rounded-xl border border-border bg-surface p-5 shadow-xs transition-colors hover:border-primary/40 hover:bg-surface-muted/40 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
          >
            <p className="text-xs font-medium uppercase tracking-wider text-foreground-muted">
              {card.label}
            </p>
            <p className="mt-2 font-serif text-3xl font-medium text-foreground">
              {card.value}
            </p>
          </Link>
        ))}
      </div>

      <div className="grid gap-5 lg:grid-cols-2">
        <Card>
          <CardHeader className="flex flex-row items-center justify-between gap-2">
            <div>
              <CardTitle>My Active Loans</CardTitle>
              <CardDescription>
                Current borrowed books and due dates
              </CardDescription>
            </div>
            <Link
              href="/student/loans"
              className="text-xs font-medium text-primary hover:underline"
            >
              Manage loans
            </Link>
          </CardHeader>
          <CardContent>
            {activeLoans.length === 0 ? (
              <p className="text-sm text-foreground-muted">
                You have no active loans.{" "}
                <Link
                  href="/student/catalog"
                  className="font-medium text-primary hover:underline"
                >
                  Browse the catalog
                </Link>{" "}
                to request a book.
              </p>
            ) : (
              <ul className="divide-y divide-border text-sm">
                {activeLoans.map((loan) => (
                  <li
                    key={loan.id}
                    className="flex items-center justify-between gap-3 py-2.5"
                  >
                    <div className="min-w-0">
                      <p className="truncate font-medium text-foreground">
                        {loan.bookTitle}
                      </p>
                      <p className="truncate text-xs text-foreground-muted">
                        Due {formatUtcDate(loan.dueAt)}
                      </p>
                    </div>
                    {loan.overdue ? (
                      <Badge variant="danger">
                        {loan.overdueDays}d overdue
                      </Badge>
                    ) : (
                      <Badge
                        variant={
                          loan.status === "RETURN_REQUESTED"
                            ? "warning"
                            : "info"
                        }
                      >
                        {loan.status}
                      </Badge>
                    )}
                  </li>
                ))}
              </ul>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex flex-row items-center justify-between gap-2">
            <div>
              <CardTitle>Pending Requests</CardTitle>
              <CardDescription>Awaiting librarian review</CardDescription>
            </div>
            <Link
              href="/student/requests"
              className="text-xs font-medium text-primary hover:underline"
            >
              View all
            </Link>
          </CardHeader>
          <CardContent>
            {pendingRequests.length === 0 ? (
              <p className="text-sm text-foreground-muted">
                You have no pending borrow requests.
              </p>
            ) : (
              <ul className="divide-y divide-border text-sm">
                {pendingRequests.map((req) => (
                  <li
                    key={req.id}
                    className="flex items-center justify-between gap-3 py-2.5"
                  >
                    <div className="min-w-0">
                      <p className="truncate font-medium text-foreground">
                        {req.bookTitle}
                      </p>
                      <p className="truncate text-xs text-foreground-muted">
                        Requested {formatUtcDate(req.createdAt)}
                      </p>
                    </div>
                    <Badge variant="warning">PENDING</Badge>
                  </li>
                ))}
              </ul>
            )}
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
