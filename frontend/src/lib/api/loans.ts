import { apiFetch } from "@/lib/api/client";
import type { PageResponse } from "@/lib/api/types";

export type BorrowStatus = "ISSUED" | "RETURN_REQUESTED" | "RETURNED";
export type ReturnRequestStatus = "PENDING" | "CONFIRMED" | "CANCELLED";

export interface BorrowRecordResponse {
  id: number;
  requestId: number | null;
  bookId: number;
  bookTitle: string;
  bookAuthor: string;
  bookIsbn: string | null;
  categoryName: string;
  studentId: string;
  studentName: string;
  studentEmail: string;
  studentNumber: string | null;
  issuedById: string;
  issuedByName: string;
  status: BorrowStatus;
  issuedAt: string;
  dueAt: string;
  returnedAt: string | null;
  returnedConfirmedById: string | null;
  returnedConfirmedByName: string | null;
  overdue: boolean;
  overdueDays: number;
  createdAt: string;
  updatedAt: string;
}

export interface ReturnRequestResponse {
  id: number;
  borrowRecordId: number;
  bookId: number;
  bookTitle: string;
  bookAuthor: string;
  bookIsbn: string | null;
  requestedById: string;
  requestedByName: string;
  requestedByEmail: string;
  status: ReturnRequestStatus;
  studentNote: string | null;
  confirmedById: string | null;
  confirmedByName: string | null;
  confirmedAt: string | null;
  borrowStatus: BorrowStatus;
  dueAt: string;
  overdue: boolean;
  createdAt: string;
  updatedAt: string;
}

export async function listAllLoans(
  accessToken: string,
  params: {
    status?: BorrowStatus;
    studentId?: string;
    bookId?: number;
    page?: number;
    size?: number;
  } = {},
): Promise<PageResponse<BorrowRecordResponse>> {
  const qs = new URLSearchParams();
  if (params.status) qs.set("status", params.status);
  if (params.studentId) qs.set("studentId", params.studentId);
  if (params.bookId !== undefined) qs.set("bookId", String(params.bookId));
  if (params.page !== undefined) qs.set("page", String(params.page));
  if (params.size !== undefined) qs.set("size", String(params.size));
  const query = qs.toString();
  return apiFetch<PageResponse<BorrowRecordResponse>>(
    `/api/v1/loans${query ? `?${query}` : ""}`,
    { accessToken },
  );
}

export async function listOverdueLoans(
  accessToken: string,
  params: {
    studentId?: string;
    bookId?: number;
    page?: number;
    size?: number;
  } = {},
): Promise<PageResponse<BorrowRecordResponse>> {
  const qs = new URLSearchParams();
  if (params.studentId) qs.set("studentId", params.studentId);
  if (params.bookId !== undefined) qs.set("bookId", String(params.bookId));
  if (params.page !== undefined) qs.set("page", String(params.page));
  if (params.size !== undefined) qs.set("size", String(params.size));
  const query = qs.toString();
  return apiFetch<PageResponse<BorrowRecordResponse>>(
    `/api/v1/loans/overdue${query ? `?${query}` : ""}`,
    { accessToken },
  );
}

export async function issueLoan(
  accessToken: string,
  requestId: number,
): Promise<BorrowRecordResponse> {
  return apiFetch<BorrowRecordResponse>("/api/v1/loans/issue", {
    method: "POST",
    accessToken,
    body: { requestId },
  });
}

export async function confirmLoanReturn(
  accessToken: string,
  borrowRecordId: number,
): Promise<BorrowRecordResponse> {
  return apiFetch<BorrowRecordResponse>(
    `/api/v1/loans/${borrowRecordId}/confirm-return`,
    {
      method: "POST",
      accessToken,
    },
  );
}

export async function rejectLoanReturn(
  accessToken: string,
  borrowRecordId: number,
  reason: string,
): Promise<ReturnRequestResponse> {
  return apiFetch<ReturnRequestResponse>(
    `/api/v1/loans/${borrowRecordId}/reject-return`,
    {
      method: "POST",
      accessToken,
      body: { reason },
    },
  );
}

export async function listAllReturnRequests(
  accessToken: string,
  params: {
    status?: ReturnRequestStatus;
    studentId?: string;
    borrowRecordId?: number;
    page?: number;
    size?: number;
  } = {},
): Promise<PageResponse<ReturnRequestResponse>> {
  const qs = new URLSearchParams();
  if (params.status) qs.set("status", params.status);
  if (params.studentId) qs.set("studentId", params.studentId);
  if (params.borrowRecordId !== undefined)
    qs.set("borrowRecordId", String(params.borrowRecordId));
  if (params.page !== undefined) qs.set("page", String(params.page));
  if (params.size !== undefined) qs.set("size", String(params.size));
  const query = qs.toString();
  return apiFetch<PageResponse<ReturnRequestResponse>>(
    `/api/v1/return-requests${query ? `?${query}` : ""}`,
    { accessToken },
  );
}

export async function listMyLoans(
  accessToken: string,
  params: { status?: BorrowStatus; page?: number; size?: number } = {},
): Promise<PageResponse<BorrowRecordResponse>> {
  const qs = new URLSearchParams();
  if (params.status) qs.set("status", params.status);
  if (params.page !== undefined) qs.set("page", String(params.page));
  if (params.size !== undefined) qs.set("size", String(params.size));
  const query = qs.toString();
  return apiFetch<PageResponse<BorrowRecordResponse>>(
    `/api/v1/loans/my${query ? `?${query}` : ""}`,
    { accessToken },
  );
}

export async function listMyOverdueLoans(
  accessToken: string,
  params: { page?: number; size?: number } = {},
): Promise<PageResponse<BorrowRecordResponse>> {
  const qs = new URLSearchParams();
  if (params.page !== undefined) qs.set("page", String(params.page));
  if (params.size !== undefined) qs.set("size", String(params.size));
  const query = qs.toString();
  return apiFetch<PageResponse<BorrowRecordResponse>>(
    `/api/v1/loans/my/overdue${query ? `?${query}` : ""}`,
    { accessToken },
  );
}

export async function requestLoanReturn(
  accessToken: string,
  borrowRecordId: number,
  studentNote?: string | null,
): Promise<ReturnRequestResponse> {
  return apiFetch<ReturnRequestResponse>(
    `/api/v1/loans/${borrowRecordId}/return-request`,
    {
      method: "POST",
      accessToken,
      body: studentNote ? { studentNote } : {},
    },
  );
}

export async function listMyReturnRequests(
  accessToken: string,
  params: { status?: ReturnRequestStatus; page?: number; size?: number } = {},
): Promise<PageResponse<ReturnRequestResponse>> {
  const qs = new URLSearchParams();
  if (params.status) qs.set("status", params.status);
  if (params.page !== undefined) qs.set("page", String(params.page));
  if (params.size !== undefined) qs.set("size", String(params.size));
  const query = qs.toString();
  return apiFetch<PageResponse<ReturnRequestResponse>>(
    `/api/v1/return-requests/my${query ? `?${query}` : ""}`,
    { accessToken },
  );
}
