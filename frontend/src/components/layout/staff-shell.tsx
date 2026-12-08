"use client";

import type { ReactNode } from "react";
import { SignOutButton } from "@/components/auth/sign-out-button";
import { AppShell, type NavItem } from "@/components/layout/app-shell";
import { Badge } from "@/components/ui/badge";
import type { ProfileResponse } from "@/lib/api/profile";

const SHARED_STAFF_NAV: NavItem[] = [
  { label: "Overview", href: "/staff", exact: true },
  { label: "Catalog", href: "/staff/catalog" },
  { label: "Borrow Requests", href: "/staff/requests" },
  { label: "Issue & Returns", href: "/staff/circulation" },
  { label: "Overdue Loans", href: "/staff/overdue" },
  { label: "Students", href: "/staff/students" },
  { label: "Notifications", href: "/staff/notifications" },
];

const ADMIN_ONLY_NAV: NavItem[] = [
  { label: "User Management", href: "/staff/users", badge: "Admin" },
  { label: "System Settings", href: "/staff/settings", badge: "Admin" },
  { label: "Reports & Audit", href: "/staff/reports", badge: "Admin" },
];

export function StaffShell({
  profile,
  children,
}: {
  profile: ProfileResponse;
  children: ReactNode;
}) {
  const isAdmin = profile.role === "ADMIN";
  const navItems: NavItem[] = [
    ...SHARED_STAFF_NAV,
    ...(isAdmin ? ADMIN_ONLY_NAV : []),
    { label: "My Account", href: "/account" },
  ];

  return (
    <AppShell
      roleLabel={isAdmin ? "Admin Oversight" : "Librarian Desk"}
      homeHref="/staff"
      navItems={navItems}
      headerActions={
        <>
          <div className="hidden items-center gap-2 sm:flex">
            <span className="text-sm font-medium text-foreground">
              {profile.fullName}
            </span>
            <Badge variant={isAdmin ? "warning" : "info"}>
              {profile.role}
            </Badge>
          </div>
          <SignOutButton />
        </>
      }
    >
      {children}
    </AppShell>
  );
}
