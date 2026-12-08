"use client";

import { useEffect, useState } from "react";
import { Badge } from "@/components/ui/badge";
import { publicEnv } from "@/lib/env";

type HealthState =
  | { status: "unconfigured" }
  | { status: "checking" }
  | { status: "up"; service: string; timestamp?: string }
  | { status: "down"; message: string };

export function BackendHealthProbe() {
  const [health, setHealth] = useState<HealthState>(() =>
    publicEnv.apiBaseUrl ? { status: "checking" } : { status: "unconfigured" },
  );

  useEffect(() => {
    if (!publicEnv.apiBaseUrl) return;

    const controller = new AbortController();
    const baseUrl = publicEnv.apiBaseUrl.replace(/\/+$/, "");

    fetch(`${baseUrl}/api/v1/health`, {
      cache: "no-store",
      signal: controller.signal,
    })
      .then(async (res) => {
        if (!res.ok) {
          throw new Error(`HTTP ${res.status}`);
        }
        const data = (await res.json()) as {
          status?: string;
          service?: string;
          timestamp?: string;
        };
        setHealth({
          status: "up",
          service: data.service ?? "library-management",
          timestamp: data.timestamp,
        });
      })
      .catch((err) => {
        if (controller.signal.aborted) return;
        setHealth({
          status: "down",
          message:
            err instanceof Error ? err.message : "Backend health check failed",
        });
      });

    return () => controller.abort();
  }, []);

  if (health.status === "unconfigured") {
    return <Badge variant="warning">URL Not Configured</Badge>;
  }
  if (health.status === "checking") {
    return <Badge variant="info">Checking...</Badge>;
  }
  if (health.status === "up") {
    return <Badge variant="success">Healthy ({health.service})</Badge>;
  }
  return <Badge variant="danger">Unreachable ({health.message})</Badge>;
}
