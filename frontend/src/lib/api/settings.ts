import { apiFetch } from "@/lib/api/client";

export interface SystemSettingResponse {
  defaultLoanDays: number;
  maxActiveLoansPerStudent: number;
  allowSelfRegistration: boolean;
  updatedById: string | null;
  updatedByName: string | null;
  updatedAt: string;
}

export interface UpdateSystemSettingPayload {
  defaultLoanDays: number;
  maxActiveLoansPerStudent: number;
  allowSelfRegistration: boolean;
}

export async function getSystemSettings(
  accessToken: string,
): Promise<SystemSettingResponse> {
  return apiFetch<SystemSettingResponse>("/api/v1/settings", { accessToken });
}

export async function updateSystemSettings(
  accessToken: string,
  payload: UpdateSystemSettingPayload,
): Promise<SystemSettingResponse> {
  return apiFetch<SystemSettingResponse>("/api/v1/settings", {
    method: "PUT",
    accessToken,
    body: payload,
  });
}
