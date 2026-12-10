"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.getServerBackendApiBaseUrl = getServerBackendApiBaseUrl;
const DEFAULT_LOCAL_BACKEND_API_BASE_URL = "http://localhost:8080/api/v1";
function normalizeAbsoluteUrl(raw) {
    const trimmed = raw?.trim();
    if (!trimmed)
        return null;
    try {
        const parsed = new URL(trimmed);
        if (parsed.protocol !== "http:" && parsed.protocol !== "https:") {
            return null;
        }
        return trimmed.replace(/\/+$/, "");
    }
    catch {
        return null;
    }
}
/**
 * Server-only backend API base URL for SSR, `"use cache"` fetches,
 * `/api/v1/*` proxy forwarding, and `/api/revalidate` session verification.
 * Never imported by client components.
 */
function getServerBackendApiBaseUrl() {
    return (normalizeAbsoluteUrl(process.env.BACKEND_API_BASE_URL) ??
        normalizeAbsoluteUrl(process.env.NEXT_PUBLIC_API_BASE_URL) ??
        DEFAULT_LOCAL_BACKEND_API_BASE_URL);
}
