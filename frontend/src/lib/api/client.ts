import { publicEnv } from "@/lib/env";
import { getSupabaseBrowserClient } from "@/lib/supabase/client";

export class ApiError extends Error {
  readonly status: number;
  readonly fieldErrors?: Record<string, string>;

  constructor(
    status: number,
    message: string,
    fieldErrors?: Record<string, string>,
  ) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

export function isApiBaseUrlConfigured(): boolean {
  return Boolean(publicEnv.apiBaseUrl);
}

async function performRequest(
  baseUrl: string,
  path: string,
  options: {
    method?: string;
    accessToken: string;
    body?: unknown;
    cache?: RequestCache;
    signal?: AbortSignal;
  },
): Promise<Response> {
  const normalizedPath = path.startsWith("/") ? path : `/${path}`;
  return fetch(`${baseUrl}${normalizedPath}`, {
    method: options.method ?? "GET",
    headers: {
      Accept: "application/json",
      Authorization: `Bearer ${options.accessToken}`,
      ...(options.body !== undefined
        ? { "Content-Type": "application/json" }
        : {}),
    },
    body: options.body !== undefined ? JSON.stringify(options.body) : undefined,
    cache: options.cache ?? "no-store",
    signal: options.signal,
  });
}

async function parseErrorResponse(response: Response): Promise<ApiError> {
  let message =
    response.status === 403
      ? "You do not have permission to perform this action."
      : response.status === 401
        ? "Your session has expired. Please sign in again."
        : `Request failed with status ${response.status}`;
  let fieldErrors: Record<string, string> | undefined;

  try {
    const data = (await response.json()) as {
      message?: string;
      fieldErrors?: Record<string, string>;
    };
    if (data.message) {
      message = data.message;
    }
    if (data.fieldErrors) {
      fieldErrors = data.fieldErrors;
      const details = Object.entries(data.fieldErrors)
        .map(([field, err]) => `${field}: ${err}`)
        .join("; ");
      if (details) {
        message = `${message} (${details})`;
      }
    }
  } catch {
    // Ignore non-JSON error body
  }

  return new ApiError(response.status, message, fieldErrors);
}

const PUBLIC_AUTH_PATHS = [
  "/login",
  "/register",
  "/verify-email",
  "/forgot-password",
  "/reset-password",
  "/auth/callback",
];

function isOnPublicAuthRoute(): boolean {
  if (typeof window === "undefined") return false;
  return PUBLIC_AUTH_PATHS.some((path) =>
    window.location.pathname.startsWith(path),
  );
}

export async function apiFetch<T>(
  path: string,
  options: {
    method?: string;
    accessToken: string;
    body?: unknown;
    cache?: RequestCache;
    signal?: AbortSignal;
  },
): Promise<T> {
  if (!publicEnv.apiBaseUrl) {
    throw new ApiError(
      503,
      "NEXT_PUBLIC_API_BASE_URL is not configured. Set it to your Spring Boot API base URL.",
    );
  }

  const baseUrl = publicEnv.apiBaseUrl.replace(/\/+$/, "");
  let response = await performRequest(baseUrl, path, options);

  // On 401 in the browser, attempt a single Supabase session refresh and retry.
  if (response.status === 401 && typeof window !== "undefined") {
    const supabase = getSupabaseBrowserClient();
    if (supabase) {
      const { data, error } = await supabase.auth.refreshSession();
      if (!error && data.session?.access_token) {
        response = await performRequest(baseUrl, path, {
          ...options,
          accessToken: data.session.access_token,
        });
      }
      if (response.status === 401) {
        await supabase.auth.signOut();
        if (!isOnPublicAuthRoute()) {
          window.location.href = "/login?error=session_expired";
        }
      }
    }
  }

  if (!response.ok) {
    throw await parseErrorResponse(response);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return (await response.json()) as T;
}
