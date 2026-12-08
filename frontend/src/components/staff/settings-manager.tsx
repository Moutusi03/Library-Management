"use client";

import { useEffect, useState, type FormEvent } from "react";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { getSystemSettings, updateSystemSettings } from "@/lib/api/settings";
import { formatUtcDateTime } from "@/lib/format";
import { getClientAccessToken } from "@/lib/supabase/client-token";

export function SettingsManagerClient() {
  const [defaultLoanDays, setDefaultLoanDays] = useState("14");
  const [maxActiveLoans, setMaxActiveLoans] = useState("3");
  const [allowSelfRegistration, setAllowSelfRegistration] = useState(true);
  const [lastUpdated, setLastUpdated] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    async function load() {
      try {
        const token = await getClientAccessToken();
        if (!token) throw new Error("No active session token found.");
        const s = await getSystemSettings(token);
        if (!active) return;
        setDefaultLoanDays(String(s.defaultLoanDays));
        setMaxActiveLoans(String(s.maxActiveLoansPerStudent));
        setAllowSelfRegistration(s.allowSelfRegistration);
        setLastUpdated(s.updatedAt);
      } catch (err) {
        if (!active) return;
        setError(
          err instanceof Error ? err.message : "Failed to load settings.",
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

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSaving(true);
    setError(null);
    setNotice(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      const updated = await updateSystemSettings(token, {
        defaultLoanDays: Number(defaultLoanDays),
        maxActiveLoansPerStudent: Number(maxActiveLoans),
        allowSelfRegistration,
      });
      setLastUpdated(updated.updatedAt);
      setNotice("System settings updated and applied to borrowing policies.");
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to save settings.",
      );
    } finally {
      setSaving(false);
    }
  }

  if (loading) {
    return <div className="h-48 animate-pulse rounded-xl bg-surface-muted" />;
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
        <CardHeader>
          <CardTitle>Library Borrowing Policies</CardTitle>
          <CardDescription>
            Changes take effect immediately for new borrow requests and physical
            book issues.
            {lastUpdated
              ? ` Last updated: ${formatUtcDateTime(lastUpdated)}.`
              : ""}
          </CardDescription>
        </CardHeader>
        <CardContent>
          <form onSubmit={handleSubmit} className="max-w-lg space-y-4">
            <Input
              id="settings-loan-days"
              type="number"
              min={1}
              max={365}
              label="Default loan duration (days)"
              hint="Default: 14 calendar days (1–365)."
              value={defaultLoanDays}
              onChange={(e) => setDefaultLoanDays(e.target.value)}
              required
            />
            <Input
              id="settings-max-loans"
              type="number"
              min={1}
              max={50}
              label="Max active loans per student"
              hint="Default: 3 active loans (1–50)."
              value={maxActiveLoans}
              onChange={(e) => setMaxActiveLoans(e.target.value)}
              required
            />
            <label className="flex items-center gap-2.5 text-sm text-foreground">
              <input
                type="checkbox"
                checked={allowSelfRegistration}
                onChange={(e) => setAllowSelfRegistration(e.target.checked)}
              />
              Allow student self-registration on first sign-in
            </label>
            <Button type="submit" disabled={saving}>
              {saving ? "Saving..." : "Save Policy Settings"}
            </Button>
          </form>
        </CardContent>
      </Card>
    </div>
  );
}
