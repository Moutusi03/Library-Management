export default function StudentLoading() {
  return (
    <div
      role="status"
      aria-live="polite"
      className="space-y-4 rounded-xl border border-border bg-surface p-6"
    >
      <div className="h-6 w-48 animate-pulse rounded bg-surface-muted" />
      <div className="h-4 w-72 animate-pulse rounded bg-surface-muted" />
      <span className="sr-only">Loading student portal...</span>
    </div>
  );
}
