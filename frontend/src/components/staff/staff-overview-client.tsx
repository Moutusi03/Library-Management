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
import { searchBooks } from "@/lib/api/catalog";
import {
  listAllLoans,
  listAllReturnRequests,
  listOverdueLoans,
  type BorrowRecordResponse,
} from "@/lib/api/loans";
import { listAllRequests, type BookRequestResponse } from "@/lib/api/requests";
import { listStaffStudents } from "@/lib/api/users";
import { formatUtcDate } from "@/lib/format";
import { getClientAccessToken } from "@/lib/supabase/client-token";

interface DashboardMetrics {
  activeBooks: number;
  pendingRequests: number;
  issuedLoans: number;
  overdueLoans: number;
  pendingReturns: number;
  studentsCount: number;
}

export function StaffOverviewClient({ isAdmin }: { isAdmin: boolean }) {
  const [metrics, setMetrics] = useState<DashboardMetrics | null>(null);
  const [recentRequests, setRecentRequests] = useState<BookRequestResponse[]>(
    [],
  );
  const [recentOverdue, setRecentOverdue] = useState<BorrowRecordResponse[]>(
    [],
  );
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    async function load() {
      try {
        const token = await getClientAccessToken();
        if (!token) {
          throw new Error("No active session token found.");
        }

        const [books, requests, issued, overdue, returns, students] =
          await Promise.all([
            searchBooks(token, { includeArchived: false, size: 1 }),
            listAllRequests(token, { status: "PENDING", size: 5 }),
            listAllLoans(token, { status: "ISSUED", size: 1 }),
            listOverdueLoans(token, { size: 5 }),
            listAllReturnRequests(token, { status: "PENDING", size: 1 }),
            listStaffStudents(token, { size: 1 }),
          ]);

        if (!active) return;
        setMetrics({
          activeBooks: books.totalElements,
          pendingRequests: requests.totalElements,
          issuedLoans: issued.totalElements,
          overdueLoans: overdue.totalElements,
          pendingReturns: returns.totalElements,
          studentsCount: students.totalElements,
        });
        setRecentRequests(requests.content);
        setRecentOverdue(overdue.content);
      } catch (err) {
        if (!active) return;
        setError(
          err instanceof Error
            ? err.message
            : "Failed to load dashboard summary from backend API.",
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
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3" role="status">
        {Array.from({ length: 6 }).map((_, idx) => (
          <div
            key={idx}
            className="h-28 animate-pulse rounded-xl border border-border bg-surface"
          />
        ))}
        <span className="sr-only">Loading dashboard metrics...</span>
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
      label: "Active Catalog Titles",
      value: metrics?.activeBooks ?? 0,
      href: "/staff/catalog",
    },
    {
      label: "Pending Borrow Requests",
      value: metrics?.pendingRequests ?? 0,
      href: "/staff/requests",
    },
    {
      label: "Currently Issued Loans",
      value: metrics?.issuedLoans ?? 0,
      href: "/staff/circulation",
    },
    {
      label: "Overdue Loans",
      value: metrics?.overdueLoans ?? 0,
      href: "/staff/overdue",
    },
    {
      label: "Pending Return Receipts",
      value: metrics?.pendingReturns ?? 0,
      href: "/staff/circulation",
    },
    {
      label: "Registered Students",
      value: metrics?.studentsCount ?? 0,
      href: "/staff/students",
    },
  ];

  return (
    <div className="space-y-6">
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {statCards.map((card) => (
          <Link
            key={card.label}
            href={card.href}
            className="group rounded-xl border border-border bg-surface p-5 shadow-xs transition-colors hover:border-primary/40 hover:bg-surface-muted/40 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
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
              <CardTitle>Pending Borrow Requests</CardTitle>
              <CardDescription>Awaiting librarian/admin review</CardDescription>
            </div>
            <Link
              href="/staff/requests"
              className="text-xs font-medium text-primary hover:underline"
            >
              View all
            </Link>
          </CardHeader>
          <CardContent>
            {recentRequests.length === 0 ? (
              <p className="text-sm text-foreground-muted">
                No pending borrow requests right now.
              </p>
            ) : (
              <ul className="divide-y divide-border text-sm">
                {recentRequests.map((req) => (
                  <li
                    key={req.id}
                    className="flex items-center justify-between gap-3 py-2.5"
                  >
                    <div className="min-w-0">
                      <p className="truncate font-medium text-foreground">
                        {req.bookTitle}
                      </p>
                      <p className="truncate text-xs text-foreground-muted">
                        {req.studentName} · {formatUtcDate(req.createdAt)}
                      </p>
                    </div>
                    <Badge variant="warning">PENDING</Badge>
                  </li>
                ))}
              </ul>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex flex-row items-center justify-between gap-2">
            <div>
              <CardTitle>Overdue Loans</CardTitle>
              <CardDescription>Computed dynamically in UTC</CardDescription>
            </div>
            <Link
              href="/staff/overdue"
              className="text-xs font-medium text-primary hover:underline"
            >
              View all
            </Link>
          </CardHeader>
          <CardContent>
            {recentOverdue.length === 0 ? (
              <p className="text-sm text-foreground-muted">
                No overdue loans at this time.
              </p>
            ) : (
              <ul className="divide-y divide-border text-sm">
                {recentOverdue.map((loan) => (
                  <li
                    key={loan.id}
                    className="flex items-center justify-between gap-3 py-2.5"
                  >
                    <div className="min-w-0">
                      <p className="truncate font-medium text-foreground">
                        {loan.bookTitle}
                      </p>
                      <p className="truncate text-xs text-foreground-muted">
                        {loan.studentName} · Due {formatUtcDate(loan.dueAt)}
                      </p>
                    </div>
                    <Badge variant="danger">{loan.overdueDays}d overdue</Badge>
                  </li>
                ))}
              </ul>
            )}
          </CardContent>
        </Card>
      </div>

      {isAdmin && (
        <Card>
          <CardHeader>
            <CardTitle>Administration Shortcuts</CardTitle>
            <CardDescription>
              Admin-only user role management, borrowing policy settings, and
              summary reports.
            </CardDescription>
          </CardHeader>
          <CardContent className="flex flex-wrap gap-3">
            <Link
              href="/staff/users"
              className="inline-flex h-9 items-center justify-center rounded-lg border border-border bg-surface px-3.5 text-sm font-medium text-foreground hover:bg-surface-muted"
            >
              Manage Users & Roles
            </Link>
            <Link
              href="/staff/settings"
              className="inline-flex h-9 items-center justify-center rounded-lg border border-border bg-surface px-3.5 text-sm font-medium text-foreground hover:bg-surface-muted"
            >
              Configure System Settings
            </Link>
            <Link
              href="/staff/reports"
              className="inline-flex h-9 items-center justify-center rounded-lg border border-border bg-surface px-3.5 text-sm font-medium text-foreground hover:bg-surface-muted"
            >
              View Operational Summary
            </Link>
          </CardContent>
        </Card>
      )}
    </div>
  );
}
