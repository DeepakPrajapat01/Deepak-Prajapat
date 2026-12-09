import { publicEnv } from "@/lib/env";

export function buildPublicMediaUrl(mediaId: string | null | undefined): string | null {
  if (!mediaId) {
    return null;
  }
  return `${publicEnv.apiBaseUrl}/public/media/${encodeURIComponent(mediaId)}`;
}

export function buildPublicResumeUrl(): string {
  return `${publicEnv.apiBaseUrl}/public/resume`;
}
