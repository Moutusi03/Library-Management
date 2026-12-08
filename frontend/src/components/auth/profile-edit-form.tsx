"use client";

import { useRouter } from "next/navigation";
import { useState, type FormEvent } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { updateMyProfile, type ProfileResponse } from "@/lib/api/profile";
import { getClientAccessToken } from "@/lib/supabase/client-token";

export function ProfileEditForm({ profile }: { profile: ProfileResponse }) {
  const router = useRouter();
  const [fullName, setFullName] = useState(profile.fullName);
  const [studentId, setStudentId] = useState(profile.studentId ?? "");
  const [department, setDepartment] = useState(profile.department ?? "");
  const [phone, setPhone] = useState(profile.phone ?? "");
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSaving(true);
    setError(null);
    setNotice(null);
    try {
      const token = await getClientAccessToken();
      if (!token) throw new Error("No active session token found.");
      await updateMyProfile(token, {
        fullName: fullName.trim(),
        studentId: studentId.trim() || null,
        department: department.trim() || null,
        phone: phone.trim() || null,
      });
      setNotice("Profile updated.");
      router.refresh();
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to update profile.",
      );
    } finally {
      setSaving(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-3 border-t border-border pt-4">
      <h4 className="text-sm font-semibold text-foreground">
        Update Personal Information
      </h4>

      {error && (
        <div
          role="alert"
          className="rounded-lg border border-danger/30 bg-danger-soft px-3 py-2 text-xs text-danger"
        >
          {error}
        </div>
      )}

      {notice && (
        <div
          role="status"
          className="rounded-lg border border-success/30 bg-success-soft px-3 py-2 text-xs text-success"
        >
          {notice}
        </div>
      )}

      <div className="grid gap-3 sm:grid-cols-2">
        <Input
          id="profile-fullname"
          label="Full name"
          value={fullName}
          onChange={(e) => setFullName(e.target.value)}
          required
        />
        <Input
          id="profile-studentid"
          label="Institutional ID"
          value={studentId}
          onChange={(e) => setStudentId(e.target.value)}
        />
        <Input
          id="profile-department"
          label="Department"
          value={department}
          onChange={(e) => setDepartment(e.target.value)}
        />
        <Input
          id="profile-phone"
          label="Phone"
          value={phone}
          onChange={(e) => setPhone(e.target.value)}
        />
      </div>

      <Button type="submit" size="sm" disabled={saving}>
        {saving ? "Saving..." : "Save Profile"}
      </Button>
    </form>
  );
}
