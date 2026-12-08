"use client";

import { useCallback, useEffect, useState, type FormEvent } from "react";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import {
  listCategories,
  searchBooks,
  type BookResponse,
  type CategoryResponse,
} from "@/lib/api/catalog";
import { createBookRequest } from "@/lib/api/requests";
import { getClientAccessToken } from "@/lib/supabase/client-token";

export function StudentCatalogClient() {
  const [books, setBooks] = useState<BookResponse[]>([]);
  const [categories, setCategories] = useState<CategoryResponse[]>([]);
  const [selectedBook, setSelectedBook] = useState<BookResponse | null>(null);
  const [notes, setNotes] = useState("");
  const [submitting, setSubmitting] = useState(false);

  const [search, setSearch] = useState("");
  const [categoryId, setCategoryId] = useState("");
  const [availableOnly, setAvailableOnly] = useState(false);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");

      const [bookPage, catPage] = await Promise.all([
        searchBooks(token, {
          search: search.trim() || undefined,
          categoryId: categoryId ? Number(categoryId) : undefined,
          availableOnly,
          page,
          size: 12,
          sort: "title,asc",
        }),
        listCategories(token, { size: 100, sort: "name,asc" }),
      ]);

      setBooks(bookPage.content);
      setTotalPages(bookPage.totalPages);
      setTotalElements(bookPage.totalElements);
      setCategories(catPage.content);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to load catalog.",
      );
    } finally {
      setLoading(false);
    }
  }, [search, categoryId, availableOnly, page]);

  useEffect(() => {
    let cancelled = false;
    Promise.resolve().then(() => {
      if (!cancelled) void load();
    });
    return () => {
      cancelled = true;
    };
  }, [load]);

  async function handleRequestBook(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!selectedBook) return;
    setSubmitting(true);
    setError(null);
    setNotice(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      const created = await createBookRequest(token, {
        bookId: selectedBook.id,
        notes: notes.trim() || null,
      });
      setNotice(
        `Submitted borrow request #${created.id} for "${selectedBook.title}". Await librarian approval before pickup.`,
      );
      setNotes("");
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : "Unable to submit borrow request.",
      );
    } finally {
      setSubmitting(false);
    }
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
          <CardTitle>Published Catalog ({totalElements})</CardTitle>
          <CardDescription>
            Search by title, author, ISBN, or category. Select any title to
            inspect details and submit a borrow request.
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          <div className="grid gap-3 sm:grid-cols-3">
            <Input
              id="student-catalog-search"
              placeholder="Search title, author, ISBN..."
              value={search}
              onChange={(e) => {
                setPage(0);
                setSearch(e.target.value);
              }}
            />
            <select
              aria-label="Filter by category"
              value={categoryId}
              onChange={(e) => {
                setPage(0);
                setCategoryId(e.target.value);
              }}
              className="h-10 rounded-lg border border-border bg-surface px-3 text-sm text-foreground"
            >
              <option value="">All categories</option>
              {categories.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
            <label className="flex items-center gap-2 text-sm text-foreground">
              <input
                type="checkbox"
                checked={availableOnly}
                onChange={(e) => {
                  setPage(0);
                  setAvailableOnly(e.target.checked);
                }}
              />
              Available copies only
            </label>
          </div>

          <div className="grid gap-5 lg:grid-cols-3">
            <div className="space-y-3 lg:col-span-2">
              {loading ? (
                <div className="space-y-2" role="status">
                  {Array.from({ length: 4 }).map((_, idx) => (
                    <div
                      key={idx}
                      className="h-20 animate-pulse rounded-xl bg-surface-muted"
                    />
                  ))}
                  <span className="sr-only">Loading catalog...</span>
                </div>
              ) : books.length === 0 ? (
                <p className="rounded-lg border border-dashed border-border p-6 text-center text-sm text-foreground-muted">
                  No books match your search criteria.
                </p>
              ) : (
                <div className="grid gap-3 sm:grid-cols-2">
                  {books.map((book) => {
                    const isSelected = selectedBook?.id === book.id;
                    return (
                      <button
                        key={book.id}
                        type="button"
                        onClick={() => {
                          setSelectedBook(book);
                          setError(null);
                          setNotice(null);
                        }}
                        className={`flex flex-col justify-between gap-2 rounded-xl border p-4 text-left transition-colors focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary ${
                          isSelected
                            ? "border-primary bg-surface-muted/60"
                            : "border-border bg-surface hover:border-primary/40"
                        }`}
                      >
                        <div>
                          <p className="font-medium text-foreground">
                            {book.title}
                          </p>
                          <p className="text-xs text-foreground-muted">
                            {book.author} · {book.categoryName}
                          </p>
                        </div>
                        <div className="flex items-center justify-between pt-2">
                          <span className="font-mono text-xs text-foreground-muted">
                            {book.isbn ?? "No ISBN"}
                          </span>
                          {book.borrowable ? (
                            <Badge variant="success">
                              {book.availableCopies} available
                            </Badge>
                          ) : (
                            <Badge variant="warning">Unavailable</Badge>
                          )}
                        </div>
                      </button>
                    );
                  })}
                </div>
              )}

              {totalPages > 1 && (
                <div className="flex items-center justify-between pt-2 text-sm">
                  <span className="text-foreground-muted">
                    Page {page + 1} of {totalPages}
                  </span>
                  <div className="flex gap-2">
                    <Button
                      size="sm"
                      variant="outline"
                      disabled={page === 0}
                      onClick={() => setPage((p) => Math.max(0, p - 1))}
                    >
                      Previous
                    </Button>
                    <Button
                      size="sm"
                      variant="outline"
                      disabled={page + 1 >= totalPages}
                      onClick={() => setPage((p) => p + 1)}
                    >
                      Next
                    </Button>
                  </div>
                </div>
              )}
            </div>

            <div className="rounded-xl border border-border bg-surface-muted/30 p-4">
              {!selectedBook ? (
                <p className="text-sm text-foreground-muted">
                  Select a book from the catalog to view full details and submit
                  a borrow request.
                </p>
              ) : (
                <div className="space-y-4">
                  <div>
                    <h4 className="font-serif text-lg font-medium text-foreground">
                      {selectedBook.title}
                    </h4>
                    <p className="text-sm text-foreground-muted">
                      by {selectedBook.author}
                    </p>
                  </div>

                  <dl className="divide-y divide-border text-xs">
                    <div className="flex justify-between py-2">
                      <dt className="text-foreground-muted">Category</dt>
                      <dd className="font-medium text-foreground">
                        {selectedBook.categoryName}
                      </dd>
                    </div>
                    <div className="flex justify-between py-2">
                      <dt className="text-foreground-muted">ISBN</dt>
                      <dd className="font-mono text-foreground">
                        {selectedBook.isbn ?? "—"}
                      </dd>
                    </div>
                    <div className="flex justify-between py-2">
                      <dt className="text-foreground-muted">Publisher</dt>
                      <dd className="text-foreground">
                        {selectedBook.publisher ?? "—"}
                        {selectedBook.publicationYear
                          ? ` (${selectedBook.publicationYear})`
                          : ""}
                      </dd>
                    </div>
                    <div className="flex justify-between py-2">
                      <dt className="text-foreground-muted">Shelf Location</dt>
                      <dd className="font-mono text-foreground">
                        {selectedBook.shelfLocation ?? "—"}
                      </dd>
                    </div>
                    <div className="flex justify-between py-2">
                      <dt className="text-foreground-muted">Availability</dt>
                      <dd className="font-medium text-foreground">
                        {selectedBook.availableCopies} of{" "}
                        {selectedBook.totalCopies} copies
                      </dd>
                    </div>
                  </dl>

                  {selectedBook.description && (
                    <p className="text-xs leading-relaxed text-foreground-muted">
                      {selectedBook.description}
                    </p>
                  )}

                  {selectedBook.borrowable ? (
                    <form onSubmit={handleRequestBook} className="space-y-3">
                      <Input
                        id="request-notes"
                        label="Request notes (optional)"
                        placeholder="e.g. Needed for CS301 lab"
                        value={notes}
                        onChange={(e) => setNotes(e.target.value)}
                      />
                      <Button
                        type="submit"
                        className="w-full"
                        disabled={submitting}
                      >
                        {submitting ? "Submitting..." : "Request This Book"}
                      </Button>
                    </form>
                  ) : (
                    <p className="rounded-lg border border-warning/30 bg-warning-soft p-3 text-xs text-warning">
                      All copies are currently checked out. Check back once a
                      copy is returned.
                    </p>
                  )}
                </div>
              )}
            </div>
          </div>
        </CardContent>
      </Card>
    </div>
  );
}
