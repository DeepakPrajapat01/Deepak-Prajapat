"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.ApiError = void 0;
exports.getCookieValue = getCookieValue;
exports.clearCookieValue = clearCookieValue;
exports.ensureCsrfToken = ensureCsrfToken;
exports.apiRequest = apiRequest;
const env_1 = require("../env");
class ApiError extends Error {
    status;
    title;
    detail;
    fieldErrors;
    constructor(opts) {
        super(opts.detail || opts.title);
        this.name = "ApiError";
        this.status = opts.status;
        this.title = opts.title;
        this.detail = opts.detail;
        this.fieldErrors = opts.fieldErrors;
    }
}
exports.ApiError = ApiError;
function getCookieValue(name) {
    if (typeof document === "undefined")
        return null;
    const escaped = name.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
    const match = document.cookie.match(new RegExp(`(?:^|; )${escaped}=([^;]*)`));
    return match ? decodeURIComponent(match[1]) : null;
}
function clearCookieValue(name) {
    if (typeof document === "undefined")
        return;
    document.cookie = `${encodeURIComponent(name)}=; Path=/; Max-Age=0; SameSite=Lax`;
}
async function ensureCsrfToken() {
    const existing = getCookieValue("XSRF-TOKEN");
    if (existing) {
        return existing;
    }
    await fetch(`${env_1.publicEnv.apiBaseUrl}/auth/csrf`, {
        method: "GET",
        credentials: "include",
        cache: "no-store",
    });
    return getCookieValue("XSRF-TOKEN");
}
function isMutatingMethod(method) {
    const upper = method.toUpperCase();
    return upper === "POST" || upper === "PUT" || upper === "PATCH" || upper === "DELETE";
}
async function parseErrorResponse(response) {
    let title = response.statusText || "Request failed";
    let detail = `HTTP ${response.status}`;
    let fieldErrors;
    try {
        const contentType = response.headers.get("content-type") ?? "";
        if (contentType.includes("json")) {
            const body = (await response.json());
            if (body.title)
                title = body.title;
            if (body.detail)
                detail = body.detail;
            else if (body.message)
                detail = body.message;
            if (body.fieldErrors && typeof body.fieldErrors === "object") {
                fieldErrors = body.fieldErrors;
            }
            else if (body.errors && !Array.isArray(body.errors) && typeof body.errors === "object") {
                fieldErrors = body.errors;
            }
            else if (Array.isArray(body.errors)) {
                const mapped = {};
                for (const err of body.errors) {
                    if (err.field && err.message) {
                        mapped[err.field] = err.message;
                    }
                }
                if (Object.keys(mapped).length > 0) {
                    fieldErrors = mapped;
                }
            }
        }
    }
    catch {
        // Ignore parse errors and fall back to status text
    }
    return new ApiError({
        status: response.status,
        title,
        detail,
        fieldErrors,
    });
}
async function apiRequest(path, options = {}) {
    const method = (options.method ?? "GET").toUpperCase();
    const headers = {
        Accept: "application/json",
        ...options.headers,
    };
    if (isMutatingMethod(method)) {
        const csrfToken = await ensureCsrfToken();
        if (csrfToken) {
            headers["X-XSRF-TOKEN"] = csrfToken;
        }
    }
    let bodyInit;
    if (options.formData) {
        bodyInit = options.formData;
    }
    else if (options.body !== undefined) {
        headers["Content-Type"] = "application/json";
        bodyInit = JSON.stringify(options.body);
    }
    const response = await fetch(`${env_1.publicEnv.apiBaseUrl}${path}`, {
        method,
        credentials: "include",
        cache: "no-store",
        headers,
        body: bodyInit,
    });
    if (!response.ok) {
        throw await parseErrorResponse(response);
    }
    if (response.status === 204) {
        return undefined;
    }
    const contentType = response.headers.get("content-type") ?? "";
    if (!contentType.includes("json")) {
        return undefined;
    }
    return (await response.json());
}
