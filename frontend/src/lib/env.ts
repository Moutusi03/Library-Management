export const publicEnv = {
  supabaseUrl: process.env.NEXT_PUBLIC_SUPABASE_URL ?? "",
  supabasePublishableKey:
    process.env.NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY ??
    process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY ??
    "",
  apiBaseUrl: process.env.NEXT_PUBLIC_API_BASE_URL ?? "",
} as const;

export function isSupabaseConfigured(): boolean {
  return Boolean(publicEnv.supabaseUrl && publicEnv.supabasePublishableKey);
}

export function getEnvReadiness() {
  return {
    supabaseUrlConfigured: Boolean(publicEnv.supabaseUrl),
    supabasePublishableKeyConfigured: Boolean(publicEnv.supabasePublishableKey),
    apiBaseUrlConfigured: Boolean(publicEnv.apiBaseUrl),
  };
}
