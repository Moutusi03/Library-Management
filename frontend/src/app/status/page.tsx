import Link from "next/link";
import { PageHeader } from "@/components/layout/page-header";
import { BackendHealthProbe } from "@/components/status/backend-health-probe";
import { Badge } from "@/components/ui/badge";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { getEnvReadiness, publicEnv } from "@/lib/env";

export default function StatusPage() {
  const readiness = getEnvReadiness();

  return (
    <div className="min-h-screen bg-background text-foreground">
      <div className="mx-auto flex max-w-4xl flex-col gap-8 px-4 py-10 sm:px-6 lg:px-8">
        <PageHeader
          eyebrow="System Readiness"
          title="Frontend & Integration Status"
          description="Live environment readiness and Spring Boot REST API health check."
          actions={
            <Link
              href="/"
              className="inline-flex h-10 items-center justify-center rounded-lg border border-border bg-surface px-4 text-sm font-medium text-foreground transition-colors hover:bg-surface-muted"
            >
              Back to Home
            </Link>
          }
        />

        <div className="grid gap-5 sm:grid-cols-2">
          <Card>
            <CardHeader>
              <div className="flex items-center justify-between gap-2">
                <CardTitle>Frontend Application</CardTitle>
                <Badge variant="success">Ready</Badge>
              </div>
              <CardDescription>
                Next.js App Router, TypeScript, Tailwind CSS, and ESLint
                foundation initialized.
              </CardDescription>
            </CardHeader>
            <CardContent className="space-y-2 text-sm text-foreground-muted">
              <p>Design system: Academic paper &amp; slate-navy tokens</p>
              <p>Auth &amp; Portals: Supabase Auth + role-aware shells active</p>
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <div className="flex items-center justify-between gap-2">
                <CardTitle>Backend API Target</CardTitle>
                <BackendHealthProbe />
              </div>
              <CardDescription>
                Spring Boot REST API health endpoint:{" "}
                <code className="font-mono text-xs">/api/v1/health</code>
              </CardDescription>
            </CardHeader>
            <CardContent className="space-y-2 text-sm text-foreground-muted">
              <p>
                API Base URL:{" "}
                <span className="font-mono text-xs text-foreground">
                  {publicEnv.apiBaseUrl || "Not configured"}
                </span>
              </p>
              <p>CORS is configured via <code className="font-mono text-xs">APP_CORS_ALLOWED_ORIGINS</code>.</p>
            </CardContent>
          </Card>
        </div>

        <Card>
          <CardHeader>
            <CardTitle>Public Environment Configuration</CardTitle>
            <CardDescription>
              Only public Supabase Auth and API base URL variables are permitted
              in the frontend.
            </CardDescription>
          </CardHeader>
          <CardContent>
            <dl className="divide-y divide-border text-sm">
              <div className="flex items-center justify-between py-3">
                <dt className="font-mono text-xs text-foreground">
                  NEXT_PUBLIC_SUPABASE_URL
                </dt>
                <dd>
                  <Badge
                    variant={
                      readiness.supabaseUrlConfigured ? "success" : "neutral"
                    }
                  >
                    {readiness.supabaseUrlConfigured
                      ? "Configured"
                      : "Placeholder"}
                  </Badge>
                </dd>
              </div>
              <div className="flex items-center justify-between py-3">
                <dt className="font-mono text-xs text-foreground">
                  NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY
                </dt>
                <dd>
                  <Badge
                    variant={
                      readiness.supabasePublishableKeyConfigured
                        ? "success"
                        : "neutral"
                    }
                  >
                    {readiness.supabasePublishableKeyConfigured
                      ? "Configured"
                      : "Placeholder"}
                  </Badge>
                </dd>
              </div>
              <div className="flex items-center justify-between py-3">
                <dt className="font-mono text-xs text-foreground">
                  NEXT_PUBLIC_API_BASE_URL
                </dt>
                <dd>
                  <Badge
                    variant={
                      readiness.apiBaseUrlConfigured ? "success" : "neutral"
                    }
                  >
                    {readiness.apiBaseUrlConfigured
                      ? "Configured"
                      : "Placeholder"}
                  </Badge>
                </dd>
              </div>
            </dl>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
