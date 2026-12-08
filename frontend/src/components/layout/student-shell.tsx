"use client";

import type { ReactNode } from "react";
import { SignOutButton } from "@/components/auth/sign-out-button";
import { AppShell, type NavItem } from "@/components/layout/app-shell";
import { Badge } from "@/components/ui/badge";
import type { ProfileResponse } from "@/lib/api/profile";

const STUDENT_NAV: NavItem[] = [
  { label: "Overview", href: "/student", exact: true },
  { label: "Catalog", href: "/student/catalog" },
  { label: "My Requests", href: "/student/requests" },
  { label: "My Loans", href: "/student/loans" },
  { label: "Notifications", href: "/student/notifications" },
  { label: "My Account", href: "/account" },
];

export function StudentShell({
  profile,
  children,
}: {
  profile: ProfileResponse;
  children: ReactNode;
}) {
  return (
    <AppShell
      roleLabel="Student Portal"
      homeHref="/student"
      navItems={STUDENT_NAV}
      headerActions={
        <>
          <div className="hidden items-center gap-2 sm:flex">
            <span className="text-sm font-medium text-foreground">
              {profile.fullName}
            </span>
            <Badge variant="info">STUDENT</Badge>
          </div>
          <SignOutButton />
        </>
      }
    >
      {children}
    </AppShell>
  );
}
