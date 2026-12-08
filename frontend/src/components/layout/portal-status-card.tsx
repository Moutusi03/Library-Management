import Link from "next/link";
import { SignOutButton } from "@/components/auth/sign-out-button";
import { Badge } from "@/components/ui/badge";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";

export function PortalStatusCard({
  title,
  badge,
  badgeVariant = "warning",
  description,
  showSignOut = false,
}: {
  title: string;
  badge: string;
  badgeVariant?: "warning" | "danger" | "info" | "success";
  description: string;
  showSignOut?: boolean;
}) {
  return (
    <div className="min-h-screen flex items-center justify-center bg-background px-4 py-10 text-foreground">
      <Card className="w-full max-w-lg">
        <CardHeader>
          <div className="flex items-center justify-between gap-2">
            <CardTitle>{title}</CardTitle>
            <Badge variant={badgeVariant}>{badge}</Badge>
          </div>
          <CardDescription>{description}</CardDescription>
        </CardHeader>
        <CardContent className="flex flex-wrap items-center gap-3">
          <Link
            href="/login"
            className="inline-flex h-9 items-center justify-center rounded-lg border border-border bg-surface px-3.5 text-sm font-medium text-foreground hover:bg-surface-muted focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
          >
            Back to Sign in
          </Link>
          {showSignOut && <SignOutButton />}
        </CardContent>
      </Card>
    </div>
  );
}
