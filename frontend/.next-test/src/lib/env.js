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
exports.publicEnv = {
    appName: process.env.NEXT_PUBLIC_APP_NAME ?? "Developer Portfolio Platform",
    apiBaseUrl: process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8080/api/v1",
    siteUrl: normalizeSiteUrl(process.env.NEXT_PUBLIC_SITE_URL),
};
