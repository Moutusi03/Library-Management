import { apiFetch } from "@/lib/api/client";
import type { PageResponse } from "@/lib/api/types";

export type BookRequestStatus =
  | "PENDING"
  | "APPROVED"
  | "REJECTED"
  | "CANCELLED";

export interface BookRequestResponse {
  id: number;
  studentId: string;
  studentName: string;
  studentEmail: string;
  studentNumber: string | null;
  bookId: number;
  bookTitle: string;
  bookAuthor: string;
  bookIsbn: string | null;
  categoryName: string;
  status: BookRequestStatus;
  notes: string | null;
  reviewedById: string | null;
  reviewedByName: string | null;
  reviewedAt: string | null;
  rejectionReason: string | null;
  createdAt: string;
  updatedAt: string;
}

export async function listAllRequests(
  accessToken: string,
  params: {
    status?: BookRequestStatus;
    studentId?: string;
    bookId?: number;
    page?: number;
    size?: number;
  } = {},
): Promise<PageResponse<BookRequestResponse>> {
  const qs = new URLSearchParams();
  if (params.status) qs.set("status", params.status);
  if (params.studentId) qs.set("studentId", params.studentId);
  if (params.bookId !== undefined) qs.set("bookId", String(params.bookId));
  if (params.page !== undefined) qs.set("page", String(params.page));
  if (params.size !== undefined) qs.set("size", String(params.size));
  const query = qs.toString();
  return apiFetch<PageResponse<BookRequestResponse>>(
    `/api/v1/requests${query ? `?${query}` : ""}`,
    { accessToken },
  );
}

export async function approveBookRequest(
  accessToken: string,
  id: number,
): Promise<BookRequestResponse> {
  return apiFetch<BookRequestResponse>(`/api/v1/requests/${id}/approve`, {
    method: "POST",
    accessToken,
  });
}

export async function rejectBookRequest(
  accessToken: string,
  id: number,
  reason: string,
): Promise<BookRequestResponse> {
  return apiFetch<BookRequestResponse>(`/api/v1/requests/${id}/reject`, {
    method: "POST",
    accessToken,
    body: { reason },
  });
}

export async function listMyRequests(
  accessToken: string,
  params: { status?: BookRequestStatus; page?: number; size?: number } = {},
): Promise<PageResponse<BookRequestResponse>> {
  const qs = new URLSearchParams();
  if (params.status) qs.set("status", params.status);
  if (params.page !== undefined) qs.set("page", String(params.page));
  if (params.size !== undefined) qs.set("size", String(params.size));
  const query = qs.toString();
  return apiFetch<PageResponse<BookRequestResponse>>(
    `/api/v1/requests/my${query ? `?${query}` : ""}`,
    { accessToken },
  );
}

export async function createBookRequest(
  accessToken: string,
  payload: { bookId: number; notes?: string | null },
): Promise<BookRequestResponse> {
  return apiFetch<BookRequestResponse>("/api/v1/requests", {
    method: "POST",
    accessToken,
    body: payload,
  });
}

export async function cancelBookRequest(
  accessToken: string,
  id: number,
): Promise<BookRequestResponse> {
  return apiFetch<BookRequestResponse>(`/api/v1/requests/${id}`, {
    method: "DELETE",
    accessToken,
  });
}
