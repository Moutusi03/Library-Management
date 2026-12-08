import { apiFetch } from "@/lib/api/client";
import type { PageResponse } from "@/lib/api/types";

export interface CategoryResponse {
  id: number;
  name: string;
  slug: string;
  description: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface CategoryPayload {
  name: string;
  slug?: string;
  description?: string | null;
}

export interface BookResponse {
  id: number;
  title: string;
  author: string;
  isbn: string | null;
  categoryId: number;
  categoryName: string;
  categorySlug: string;
  publisher: string | null;
  publicationYear: number | null;
  description: string | null;
  shelfLocation: string | null;
  totalCopies: number;
  availableCopies: number;
  borrowedCopies: number;
  archived: boolean;
  borrowable: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface BookCreatePayload {
  title: string;
  author: string;
  isbn?: string | null;
  categoryId: number;
  publisher?: string | null;
  publicationYear?: number | null;
  description?: string | null;
  shelfLocation?: string | null;
  totalCopies: number;
}

export interface BookUpdatePayload {
  title: string;
  author: string;
  isbn?: string | null;
  categoryId: number;
  publisher?: string | null;
  publicationYear?: number | null;
  description?: string | null;
  shelfLocation?: string | null;
  totalCopies?: number | null;
}

export async function listCategories(
  accessToken: string,
  params: { search?: string; page?: number; size?: number; sort?: string } = {},
): Promise<PageResponse<CategoryResponse>> {
  const qs = new URLSearchParams();
  if (params.search) qs.set("search", params.search);
  if (params.page !== undefined) qs.set("page", String(params.page));
  if (params.size !== undefined) qs.set("size", String(params.size));
  if (params.sort) qs.set("sort", params.sort);
  const query = qs.toString();
  return apiFetch<PageResponse<CategoryResponse>>(
    `/api/v1/categories${query ? `?${query}` : ""}`,
    { accessToken },
  );
}

export async function createCategory(
  accessToken: string,
  payload: CategoryPayload,
): Promise<CategoryResponse> {
  return apiFetch<CategoryResponse>("/api/v1/categories", {
    method: "POST",
    accessToken,
    body: payload,
  });
}

export async function updateCategory(
  accessToken: string,
  id: number,
  payload: CategoryPayload,
): Promise<CategoryResponse> {
  return apiFetch<CategoryResponse>(`/api/v1/categories/${id}`, {
    method: "PUT",
    accessToken,
    body: payload,
  });
}

export async function deleteCategory(
  accessToken: string,
  id: number,
): Promise<void> {
  return apiFetch<void>(`/api/v1/categories/${id}`, {
    method: "DELETE",
    accessToken,
  });
}

export async function searchBooks(
  accessToken: string,
  params: {
    search?: string;
    categoryId?: number;
    availableOnly?: boolean;
    includeArchived?: boolean;
    archived?: boolean;
    page?: number;
    size?: number;
    sort?: string;
  } = {},
): Promise<PageResponse<BookResponse>> {
  const qs = new URLSearchParams();
  if (params.search) qs.set("search", params.search);
  if (params.categoryId !== undefined)
    qs.set("categoryId", String(params.categoryId));
  if (params.availableOnly !== undefined)
    qs.set("availableOnly", String(params.availableOnly));
  if (params.includeArchived !== undefined)
    qs.set("includeArchived", String(params.includeArchived));
  if (params.archived !== undefined)
    qs.set("archived", String(params.archived));
  if (params.page !== undefined) qs.set("page", String(params.page));
  if (params.size !== undefined) qs.set("size", String(params.size));
  if (params.sort) qs.set("sort", params.sort);
  const query = qs.toString();
  return apiFetch<PageResponse<BookResponse>>(
    `/api/v1/books${query ? `?${query}` : ""}`,
    { accessToken },
  );
}

export async function createBook(
  accessToken: string,
  payload: BookCreatePayload,
): Promise<BookResponse> {
  return apiFetch<BookResponse>("/api/v1/books", {
    method: "POST",
    accessToken,
    body: payload,
  });
}

export async function updateBook(
  accessToken: string,
  id: number,
  payload: BookUpdatePayload,
): Promise<BookResponse> {
  return apiFetch<BookResponse>(`/api/v1/books/${id}`, {
    method: "PUT",
    accessToken,
    body: payload,
  });
}

export async function adjustBookStock(
  accessToken: string,
  id: number,
  totalCopies: number,
): Promise<BookResponse> {
  return apiFetch<BookResponse>(`/api/v1/books/${id}/stock`, {
    method: "PATCH",
    accessToken,
    body: { totalCopies },
  });
}

export async function archiveBook(
  accessToken: string,
  id: number,
): Promise<BookResponse> {
  return apiFetch<BookResponse>(`/api/v1/books/${id}/archive`, {
    method: "PATCH",
    accessToken,
  });
}

export async function restoreBook(
  accessToken: string,
  id: number,
): Promise<BookResponse> {
  return apiFetch<BookResponse>(`/api/v1/books/${id}/restore`, {
    method: "PATCH",
    accessToken,
  });
}

export async function deleteBook(
  accessToken: string,
  id: number,
): Promise<void> {
  return apiFetch<void>(`/api/v1/books/${id}`, {
    method: "DELETE",
    accessToken,
  });
}
