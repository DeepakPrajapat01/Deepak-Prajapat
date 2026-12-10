"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.publicEnv = void 0;
function normalizeSiteUrl(rawUrl) {
    const fallback = "http://localhost:3000";
    const value = rawUrl?.trim();
    if (!value) {
        return fallback;
    }
    try {
        const parsed = new URL(value);
        if (parsed.protocol !== "http:" && parsed.protocol !== "https:") {
            return fallback;
        }
        return parsed.origin;
    }
    catch {
        return fallback;
    }
}
function normalizeApiBaseUrl(rawUrl) {
    const value = rawUrl?.trim();
    if (!value) {
        return "/api/v1";
    }
    return value.replace(/\/+$/, "");
}
exports.publicEnv = {
    appName: process.env.NEXT_PUBLIC_APP_NAME ?? "Developer Portfolio Platform",
    apiBaseUrl: normalizeApiBaseUrl(process.env.NEXT_PUBLIC_API_BASE_URL),
    siteUrl: normalizeSiteUrl(process.env.NEXT_PUBLIC_SITE_URL),
};
