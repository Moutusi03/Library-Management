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
  adjustBookStock,
  archiveBook,
  createBook,
  createCategory,
  deleteBook,
  deleteCategory,
  listCategories,
  restoreBook,
  searchBooks,
  updateBook,
  updateCategory,
  type BookResponse,
  type CategoryResponse,
} from "@/lib/api/catalog";
import { ApiError } from "@/lib/api/client";
import { getClientAccessToken } from "@/lib/supabase/client-token";

export function CatalogManagerClient() {
  const [books, setBooks] = useState<BookResponse[]>([]);
  const [categories, setCategories] = useState<CategoryResponse[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [page, setPage] = useState(0);

  const [search, setSearch] = useState("");
  const [categoryFilter, setCategoryFilter] = useState<string>("");
  const [includeArchived, setIncludeArchived] = useState(true);
  const [availableOnly, setAvailableOnly] = useState(false);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  // Book modal / form state
  const [showBookForm, setShowBookForm] = useState(false);
  const [editingBook, setEditingBook] = useState<BookResponse | null>(null);
  const [title, setTitle] = useState("");
  const [author, setAuthor] = useState("");
  const [isbn, setIsbn] = useState("");
  const [bookCategoryId, setBookCategoryId] = useState<string>("");
  const [publisher, setPublisher] = useState("");
  const [publicationYear, setPublicationYear] = useState("");
  const [shelfLocation, setShelfLocation] = useState("");
  const [totalCopies, setTotalCopies] = useState("1");
  const [description, setDescription] = useState("");
  const [savingBook, setSavingBook] = useState(false);

  // Stock adjustment inline state
  const [stockBook, setStockBook] = useState<BookResponse | null>(null);
  const [stockValue, setStockValue] = useState("0");

  // Category form state
  const [editingCategory, setEditingCategory] =
    useState<CategoryResponse | null>(null);
  const [catName, setCatName] = useState("");
  const [catSlug, setCatSlug] = useState("");
  const [catDescription, setCatDescription] = useState("");
  const [savingCat, setSavingCat] = useState(false);

  const loadCatalog = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");

      const [bookPage, catPage] = await Promise.all([
        searchBooks(token, {
          search: search.trim() || undefined,
          categoryId: categoryFilter ? Number(categoryFilter) : undefined,
          includeArchived,
          availableOnly,
          page,
          size: 10,
          sort: "title,asc",
        }),
        listCategories(token, { size: 100, sort: "name,asc" }),
      ]);

      setBooks(bookPage.content);
      setTotalElements(bookPage.totalElements);
      setTotalPages(bookPage.totalPages);
      setCategories(catPage.content);
      if (!bookCategoryId && catPage.content.length > 0) {
        setBookCategoryId(String(catPage.content[0].id));
      }
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to load catalog data.",
      );
    } finally {
      setLoading(false);
    }
  }, [
    search,
    categoryFilter,
    includeArchived,
    availableOnly,
    page,
    bookCategoryId,
  ]);

  useEffect(() => {
    let cancelled = false;
    Promise.resolve().then(() => {
      if (!cancelled) void loadCatalog();
    });
    return () => {
      cancelled = true;
    };
  }, [loadCatalog]);

  function openCreateBook() {
    setEditingBook(null);
    setTitle("");
    setAuthor("");
    setIsbn("");
    setBookCategoryId(categories[0] ? String(categories[0].id) : "");
    setPublisher("");
    setPublicationYear("");
    setShelfLocation("");
    setTotalCopies("1");
    setDescription("");
    setShowBookForm(true);
  }

  function openEditBook(book: BookResponse) {
    setEditingBook(book);
    setTitle(book.title);
    setAuthor(book.author);
    setIsbn(book.isbn ?? "");
    setBookCategoryId(String(book.categoryId));
    setPublisher(book.publisher ?? "");
    setPublicationYear(
      book.publicationYear !== null ? String(book.publicationYear) : "",
    );
    setShelfLocation(book.shelfLocation ?? "");
    setTotalCopies(String(book.totalCopies));
    setDescription(book.description ?? "");
    setShowBookForm(true);
  }

  async function handleSaveBook(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError(null);
    setNotice(null);
    setSavingBook(true);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");

      const payload = {
        title: title.trim(),
        author: author.trim(),
        isbn: isbn.trim() || null,
        categoryId: Number(bookCategoryId),
        publisher: publisher.trim() || null,
        publicationYear: publicationYear.trim()
          ? Number(publicationYear)
          : null,
        shelfLocation: shelfLocation.trim() || null,
        description: description.trim() || null,
        totalCopies: Number(totalCopies),
      };

      if (editingBook) {
        await updateBook(token, editingBook.id, payload);
        setNotice(`Updated "${payload.title}".`);
      } else {
        await createBook(token, payload);
        setNotice(`Added "${payload.title}" to the catalog.`);
      }
      setShowBookForm(false);
      await loadCatalog();
    } catch (err) {
      setError(
        err instanceof ApiError ? err.message : "Failed to save book record.",
      );
    } finally {
      setSavingBook(false);
    }
  }

  async function handleAdjustStock(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!stockBook) return;
    setError(null);
    setNotice(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      const updated = await adjustBookStock(
        token,
        stockBook.id,
        Number(stockValue),
      );
      setNotice(
        `Adjusted stock for "${updated.title}" to ${updated.totalCopies} total copies (${updated.availableCopies} available).`,
      );
      setStockBook(null);
      await loadCatalog();
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to adjust book stock.",
      );
    }
  }

  async function handleArchiveToggle(book: BookResponse) {
    setError(null);
    setNotice(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      if (book.archived) {
        await restoreBook(token, book.id);
        setNotice(`Restored "${book.title}" to active catalog.`);
      } else {
        await archiveBook(token, book.id);
        setNotice(`Archived "${book.title}".`);
      }
      await loadCatalog();
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to update archive state.",
      );
    }
  }

  async function handleDeleteBook(book: BookResponse) {
    if (
      !window.confirm(
        `Delete "${book.title}" permanently? Books with loan or request history cannot be deleted and should be archived instead.`,
      )
    ) {
      return;
    }
    setError(null);
    setNotice(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      await deleteBook(token, book.id);
      setNotice(`Deleted "${book.title}".`);
      await loadCatalog();
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to delete book.",
      );
    }
  }

  async function handleSaveCategory(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError(null);
    setNotice(null);
    setSavingCat(true);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");

      const payload = {
        name: catName.trim(),
        slug: catSlug.trim() || undefined,
        description: catDescription.trim() || null,
      };

      if (editingCategory) {
        await updateCategory(token, editingCategory.id, payload);
        setNotice(`Updated category "${payload.name}".`);
      } else {
        await createCategory(token, payload);
        setNotice(`Created category "${payload.name}".`);
      }
      setEditingCategory(null);
      setCatName("");
      setCatSlug("");
      setCatDescription("");
      await loadCatalog();
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to save category.",
      );
    } finally {
      setSavingCat(false);
    }
  }

  async function handleDeleteCategory(category: CategoryResponse) {
    if (
      !window.confirm(
        `Delete category "${category.name}"? Categories with associated books cannot be deleted.`,
      )
    ) {
      return;
    }
    setError(null);
    setNotice(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      await deleteCategory(token, category.id);
      setNotice(`Deleted category "${category.name}".`);
      await loadCatalog();
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to delete category.",
      );
    }
  }

  return (
    <div className="space-y-6">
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
        <CardHeader className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <CardTitle>Books Catalog ({totalElements})</CardTitle>
            <CardDescription>
              Search, filter, edit, adjust stock, and archive or restore titles.
            </CardDescription>
          </div>
          <Button onClick={openCreateBook} disabled={categories.length === 0}>
            Add Book
          </Button>
        </CardHeader>
        <CardContent className="space-y-4">
          <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
            <Input
              id="catalog-search"
              placeholder="Search title, author, ISBN, category..."
              value={search}
              onChange={(e) => {
                setPage(0);
                setSearch(e.target.value);
              }}
            />
            <select
              aria-label="Filter by category"
              value={categoryFilter}
              onChange={(e) => {
                setPage(0);
                setCategoryFilter(e.target.value);
              }}
              className="h-10 rounded-lg border border-border bg-surface px-3 text-sm text-foreground"
            >
              <option value="">All categories</option>
              {categories.map((cat) => (
                <option key={cat.id} value={cat.id}>
                  {cat.name}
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
            <label className="flex items-center gap-2 text-sm text-foreground">
              <input
                type="checkbox"
                checked={includeArchived}
                onChange={(e) => {
                  setPage(0);
                  setIncludeArchived(e.target.checked);
                }}
              />
              Include archived
            </label>
          </div>

          {showBookForm && (
            <form
              onSubmit={handleSaveBook}
              className="space-y-4 rounded-xl border border-border bg-surface-muted/40 p-4"
            >
              <div className="flex items-center justify-between">
                <h4 className="text-sm font-semibold text-foreground">
                  {editingBook ? `Edit "${editingBook.title}"` : "Add New Book"}
                </h4>
                <Button
                  variant="ghost"
                  size="sm"
                  onClick={() => setShowBookForm(false)}
                >
                  Cancel
                </Button>
              </div>
              <div className="grid gap-3 sm:grid-cols-2">
                <Input
                  id="book-title"
                  label="Title"
                  value={title}
                  onChange={(e) => setTitle(e.target.value)}
                  required
                />
                <Input
                  id="book-author"
                  label="Author"
                  value={author}
                  onChange={(e) => setAuthor(e.target.value)}
                  required
                />
                <Input
                  id="book-isbn"
                  label="ISBN (10 or 13 chars)"
                  value={isbn}
                  onChange={(e) => setIsbn(e.target.value)}
                />
                <div className="flex flex-col gap-1.5">
                  <label
                    htmlFor="book-category"
                    className="text-sm font-medium text-foreground"
                  >
                    Category
                  </label>
                  <select
                    id="book-category"
                    value={bookCategoryId}
                    onChange={(e) => setBookCategoryId(e.target.value)}
                    required
                    className="h-10 rounded-lg border border-border bg-surface px-3 text-sm text-foreground"
                  >
                    {categories.map((cat) => (
                      <option key={cat.id} value={cat.id}>
                        {cat.name}
                      </option>
                    ))}
                  </select>
                </div>
                <Input
                  id="book-publisher"
                  label="Publisher"
                  value={publisher}
                  onChange={(e) => setPublisher(e.target.value)}
                />
                <Input
                  id="book-year"
                  type="number"
                  min={1400}
                  max={2100}
                  label="Publication year"
                  value={publicationYear}
                  onChange={(e) => setPublicationYear(e.target.value)}
                />
                <Input
                  id="book-shelf"
                  label="Shelf location"
                  value={shelfLocation}
                  onChange={(e) => setShelfLocation(e.target.value)}
                />
                <Input
                  id="book-copies"
                  type="number"
                  min={0}
                  label="Total copies"
                  value={totalCopies}
                  onChange={(e) => setTotalCopies(e.target.value)}
                  required
                />
              </div>
              <Input
                id="book-description"
                label="Description"
                value={description}
                onChange={(e) => setDescription(e.target.value)}
              />
              <Button type="submit" disabled={savingBook}>
                {savingBook
                  ? "Saving..."
                  : editingBook
                    ? "Save Changes"
                    : "Create Book"}
              </Button>
            </form>
          )}

          {stockBook && (
            <form
              onSubmit={handleAdjustStock}
              className="flex flex-wrap items-end gap-3 rounded-xl border border-border bg-surface-muted/40 p-4"
            >
              <Input
                id="adjust-stock-input"
                type="number"
                min={stockBook.borrowedCopies}
                label={`Adjust total copies for "${stockBook.title}" (min ${stockBook.borrowedCopies} borrowed)`}
                value={stockValue}
                onChange={(e) => setStockValue(e.target.value)}
                required
              />
              <Button type="submit" size="sm">
                Update Stock
              </Button>
              <Button
                variant="ghost"
                size="sm"
                onClick={() => setStockBook(null)}
              >
                Cancel
              </Button>
            </form>
          )}

          {loading ? (
            <div className="space-y-2" role="status">
              {Array.from({ length: 4 }).map((_, idx) => (
                <div
                  key={idx}
                  className="h-12 animate-pulse rounded-lg bg-surface-muted"
                />
              ))}
              <span className="sr-only">Loading books...</span>
            </div>
          ) : books.length === 0 ? (
            <p className="rounded-lg border border-dashed border-border p-6 text-center text-sm text-foreground-muted">
              No books match your current filters.
            </p>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-border text-xs uppercase text-foreground-muted">
                  <tr>
                    <th className="py-2.5 pr-4">Title / Author</th>
                    <th className="py-2.5 pr-4">Category</th>
                    <th className="py-2.5 pr-4">ISBN</th>
                    <th className="py-2.5 pr-4">Stock (Avail / Total)</th>
                    <th className="py-2.5 pr-4">Status</th>
                    <th className="py-2.5 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-border">
                  {books.map((book) => (
                    <tr key={book.id}>
                      <td className="py-3 pr-4">
                        <p className="font-medium text-foreground">
                          {book.title}
                        </p>
                        <p className="text-xs text-foreground-muted">
                          {book.author}
                        </p>
                      </td>
                      <td className="py-3 pr-4 text-foreground-muted">
                        {book.categoryName}
                      </td>
                      <td className="py-3 pr-4 font-mono text-xs text-foreground-muted">
                        {book.isbn ?? "—"}
                      </td>
                      <td className="py-3 pr-4">
                        <span className="font-medium text-foreground">
                          {book.availableCopies}
                        </span>{" "}
                        / {book.totalCopies}{" "}
                        <span className="text-xs text-foreground-muted">
                          ({book.borrowedCopies} borrowed)
                        </span>
                      </td>
                      <td className="py-3 pr-4">
                        {book.archived ? (
                          <Badge variant="neutral">Archived</Badge>
                        ) : book.availableCopies > 0 ? (
                          <Badge variant="success">Available</Badge>
                        ) : (
                          <Badge variant="warning">Out of stock</Badge>
                        )}
                      </td>
                      <td className="py-3 text-right">
                        <div className="flex flex-wrap justify-end gap-1.5">
                          <Button
                            size="sm"
                            variant="outline"
                            onClick={() => openEditBook(book)}
                          >
                            Edit
                          </Button>
                          <Button
                            size="sm"
                            variant="outline"
                            onClick={() => {
                              setStockBook(book);
                              setStockValue(String(book.totalCopies));
                            }}
                          >
                            Stock
                          </Button>
                          <Button
                            size="sm"
                            variant="secondary"
                            onClick={() => handleArchiveToggle(book)}
                          >
                            {book.archived ? "Restore" : "Archive"}
                          </Button>
                          <Button
                            size="sm"
                            variant="danger"
                            onClick={() => handleDeleteBook(book)}
                          >
                            Delete
                          </Button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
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
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>Categories ({categories.length})</CardTitle>
          <CardDescription>
            Create, rename, or remove unused catalog categories.
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          <form
            onSubmit={handleSaveCategory}
            className="grid gap-3 rounded-xl border border-border bg-surface-muted/40 p-4 sm:grid-cols-3"
          >
            <Input
              id="cat-name"
              label="Category name"
              value={catName}
              onChange={(e) => setCatName(e.target.value)}
              required
            />
            <Input
              id="cat-slug"
              label="Slug (optional)"
              value={catSlug}
              onChange={(e) => setCatSlug(e.target.value)}
            />
            <Input
              id="cat-desc"
              label="Description"
              value={catDescription}
              onChange={(e) => setCatDescription(e.target.value)}
            />
            <div className="flex items-center gap-2 sm:col-span-3">
              <Button type="submit" size="sm" disabled={savingCat}>
                {savingCat
                  ? "Saving..."
                  : editingCategory
                    ? "Update Category"
                    : "Add Category"}
              </Button>
              {editingCategory && (
                <Button
                  size="sm"
                  variant="ghost"
                  onClick={() => {
                    setEditingCategory(null);
                    setCatName("");
                    setCatSlug("");
                    setCatDescription("");
                  }}
                >
                  Cancel
                </Button>
              )}
            </div>
          </form>

          {categories.length === 0 ? (
            <p className="text-sm text-foreground-muted">
              No categories found. Add a category before creating books.
            </p>
          ) : (
            <div className="divide-y divide-border text-sm">
              {categories.map((cat) => (
                <div
                  key={cat.id}
                  className="flex flex-wrap items-center justify-between gap-3 py-2.5"
                >
                  <div>
                    <p className="font-medium text-foreground">
                      {cat.name}{" "}
                      <span className="font-mono text-xs text-foreground-muted">
                        ({cat.slug})
                      </span>
                    </p>
                    {cat.description && (
                      <p className="text-xs text-foreground-muted">
                        {cat.description}
                      </p>
                    )}
                  </div>
                  <div className="flex gap-2">
                    <Button
                      size="sm"
                      variant="outline"
                      onClick={() => {
                        setEditingCategory(cat);
                        setCatName(cat.name);
                        setCatSlug(cat.slug);
                        setCatDescription(cat.description ?? "");
                      }}
                    >
                      Edit
                    </Button>
                    <Button
                      size="sm"
                      variant="danger"
                      onClick={() => handleDeleteCategory(cat)}
                    >
                      Delete
                    </Button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
