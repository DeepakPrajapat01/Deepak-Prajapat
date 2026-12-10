"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.POST = POST;
const cache_1 = require("next/cache");
const server_1 = require("next/server");
const server_env_1 = require("../../../lib/server-env");
const ALLOWED_EXACT_TAGS = new Set([
    "public-profile",
    "public-skills",
    "public-education",
    "public-experience",
    "public-social-links",
    "public-projects",
    "public-blog-posts",
    "public-blog-categories",
    "public-blog-tags",
    "public-branding",
]);
function isAllowedTag(tag) {
    return (ALLOWED_EXACT_TAGS.has(tag) ||
        /^public-project:[a-z0-9-]+$/i.test(tag) ||
        /^public-blog-post:[a-z0-9-]+$/i.test(tag));
}
async function verifyAdminSession(cookieHeader) {
    if (!cookieHeader || !cookieHeader.trim()) {
        return 401;
    }
    try {
        const authRes = await fetch(`${(0, server_env_1.getServerBackendApiBaseUrl)()}/auth/me`, {
            method: "GET",
            headers: {
                Accept: "application/json",
                Cookie: cookieHeader,
            },
            cache: "no-store",
        });
        if (authRes.status === 401) {
            return 401;
        }
        if (authRes.status === 403) {
            return 403;
        }
        if (!authRes.ok) {
            return 401;
        }
        const user = (await authRes.json().catch(() => null));
        if (!user || user.role !== "ADMIN") {
            return 403;
        }
        return 200;
    }
    catch {
        return 401;
    }
}
async function POST(request) {
    const authStatus = await verifyAdminSession(request.headers.get("cookie"));
    if (authStatus !== 200) {
        return server_1.NextResponse.json({ detail: authStatus === 403 ? "Admin role required" : "Authentication is required" }, { status: authStatus, headers: { "Cache-Control": "no-store" } });
    }
    let body;
    try {
        body = await request.json();
    }
    catch {
        return server_1.NextResponse.json({ detail: "Malformed JSON request body" }, { status: 400, headers: { "Cache-Control": "no-store" } });
    }
    if (!body ||
        typeof body !== "object" ||
        Array.isArray(body) ||
        !Array.isArray(body.tags)) {
        return server_1.NextResponse.json({ detail: "Request body must contain a tags array" }, { status: 400, headers: { "Cache-Control": "no-store" } });
    }
    const rawTags = body.tags;
    if (rawTags.length === 0 || rawTags.length > 20) {
        return server_1.NextResponse.json({ detail: "tags must contain between 1 and 20 items" }, { status: 400, headers: { "Cache-Control": "no-store" } });
    }
    const validTags = [];
    for (const tag of rawTags) {
        if (typeof tag !== "string" || !isAllowedTag(tag)) {
            return server_1.NextResponse.json({ detail: "Invalid or disallowed cache tag" }, { status: 400, headers: { "Cache-Control": "no-store" } });
        }
        validTags.push(tag);
    }
    for (const tag of validTags) {
        (0, cache_1.revalidateTag)(tag, { expire: 0 });
    }
    return server_1.NextResponse.json({ revalidated: validTags }, { headers: { "Cache-Control": "no-store" } });
}
