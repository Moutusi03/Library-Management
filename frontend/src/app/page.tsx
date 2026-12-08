import Link from "next/link";
import { Badge } from "@/components/ui/badge";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";

const workspaces = [
  {
    role: "Student Portal",
    badge: "Borrower",
    description:
      "Search the university catalog, request available copies, track 14-day loan due dates, and initiate book returns.",
    phase: "/student",
  },
  {
    role: "Librarian Desk",
    badge: "Circulation",
    description:
      "Review pending borrow requests, issue books atomically, confirm physical returns, and monitor overdue loans.",
    phase: "/staff",
  },
  {
    role: "Admin Oversight",
    badge: "Administration",
    description:
      "Manage user roles and account status, configure loan limits and durations, and inspect operational summaries.",
    phase: "/staff",
  },
];

export default function HomePage() {
  return (
    <div className="min-h-screen flex flex-col bg-background text-foreground">
      <header className="border-b border-border bg-surface">
        <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-4 sm:px-6 lg:px-8">
          <div className="flex items-center gap-3">
            <span className="inline-flex h-9 w-9 items-center justify-center rounded-lg bg-primary text-xs font-semibold text-primary-foreground">
              UL
            </span>
            <div>
              <p className="font-serif text-lg font-medium leading-none text-foreground">
                University Library
              </p>
              <p className="mt-0.5 text-xs text-foreground-muted">
                Management System
              </p>
            </div>
          </div>

          <nav aria-label="Primary" className="flex items-center gap-4">
            <Link
              href="/status"
              className="text-sm font-medium text-foreground-muted transition-colors hover:text-foreground"
            >
              System Status
            </Link>
            <Link
              href="/login"
              className="text-sm font-medium text-foreground-muted transition-colors hover:text-foreground"
            >
              Sign in
            </Link>
            <Link
              href="/register"
              className="inline-flex h-9 items-center justify-center rounded-lg bg-primary px-3.5 text-sm font-medium text-primary-foreground transition-colors hover:bg-primary-hover"
            >
              Register
            </Link>
          </nav>
        </div>
      </header>

      <main className="mx-auto flex w-full max-w-6xl flex-1 flex-col gap-12 px-4 py-12 sm:px-6 lg:px-8 lg:py-16">
        <section className="max-w-3xl space-y-5">
          <Badge variant="info">University Library · Release 1</Badge>
          <h1 className="font-serif text-3xl font-medium tracking-tight text-foreground sm:text-5xl">
            Academic catalog, circulation, and borrowing oversight in one place.
          </h1>
          <p className="text-base leading-relaxed text-foreground-muted sm:text-lg">
            Sign in with your university account to access the Student Portal,
            Librarian Circulation Desk, or Admin Oversight workspace backed by
            Supabase Auth and the Spring Boot REST API.
          </p>
          <div className="flex flex-wrap items-center gap-3 pt-2">
            <Link
              href="/login"
              className="inline-flex h-11 items-center justify-center rounded-lg bg-primary px-5 text-sm font-medium text-primary-foreground shadow-xs transition-colors hover:bg-primary-hover"
            >
              Sign in
            </Link>
            <Link
              href="/register"
              className="inline-flex h-11 items-center justify-center rounded-lg border border-border bg-surface px-5 text-sm font-medium text-foreground transition-colors hover:bg-surface-muted"
            >
              Create Account
            </Link>
            <Link
              href="/status"
              className="inline-flex h-11 items-center justify-center rounded-lg px-4 text-sm font-medium text-foreground-muted transition-colors hover:text-foreground"
            >
              View System Status
            </Link>
          </div>
        </section>

        <section aria-labelledby="workspaces-heading" className="space-y-5">
          <div className="flex flex-col gap-1">
            <h2
              id="workspaces-heading"
              className="font-serif text-2xl font-medium tracking-tight text-foreground"
            >
              Role-Based Workspaces
            </h2>
            <p className="text-sm text-foreground-muted">
              Each workspace enforces backend-verified role permissions via
              Spring Security and Supabase Auth.
            </p>
          </div>

          <div className="grid gap-5 md:grid-cols-3">
            {workspaces.map((item) => (
              <Card key={item.role} className="flex flex-col justify-between">
                <CardHeader>
                  <div className="flex items-center justify-between gap-2">
                    <CardTitle>{item.role}</CardTitle>
                    <Badge variant="neutral">{item.badge}</Badge>
                  </div>
                  <CardDescription>{item.description}</CardDescription>
                </CardHeader>
                <CardContent>
                  <p className="text-xs font-medium text-foreground-muted">
                    {item.phase}
                  </p>
                </CardContent>
              </Card>
            ))}
          </div>
        </section>
      </main>

      <footer className="border-t border-border bg-surface">
        <div className="mx-auto flex max-w-6xl flex-col gap-2 px-4 py-6 text-xs text-foreground-muted sm:flex-row sm:items-center sm:justify-between sm:px-6 lg:px-8">
          <p>University Library Management System · Frontend Foundation</p>
          <p>UTC-consistent backend · Next.js App Router</p>
        </div>
      </footer>
    </div>
  );
}
