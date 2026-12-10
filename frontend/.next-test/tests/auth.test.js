"use strict";
var __importDefault = (this && this.__importDefault) || function (mod) {
    return (mod && mod.__esModule) ? mod : { "default": mod };
};
Object.defineProperty(exports, "__esModule", { value: true });
const node_test_1 = __importDefault(require("node:test"));
const strict_1 = __importDefault(require("node:assert/strict"));
const node_fs_1 = __importDefault(require("node:fs"));
const node_path_1 = __importDefault(require("node:path"));
const admin_client_1 = require("../src/lib/api/admin-client");
const server_1 = require("next/server");
const route_1 = require("../src/app/api/revalidate/route");
const route_2 = require("../src/app/api/v1/[...path]/route");
const server_env_1 = require("../src/lib/server-env");
const FRONTEND_ROOT = node_path_1.default.resolve(__dirname, "../..");
(0, node_test_1.default)("loginAdmin, getAuthMe, and logoutAdmin enforce credentials, no-store cache, and CSRF cleanup", async () => {
    const originalFetch = globalThis.fetch;
    const originalDocument = globalThis.document;
    const calls = [];
    let cookieJar = "XSRF-TOKEN=csrf-test-token";
    globalThis.document = {
        get cookie() {
            return cookieJar;
        },
        set cookie(val) {
            if (val.startsWith("XSRF-TOKEN=;") || val.includes("Max-Age=0")) {
                cookieJar = "";
            }
            else {
                cookieJar = val;
            }
        },
    };
    globalThis.fetch = (async (input, init) => {
        const url = typeof input === "string" ? input : input.toString();
        calls.push({ url, init });
        if (url.endsWith("/auth/login")) {
            return new Response(JSON.stringify({
                id: "admin-1",
                email: "owner@example.com",
                displayName: "Owner",
                role: "ADMIN",
            }), { status: 200, headers: { "content-type": "application/json" } });
        }
        if (url.endsWith("/auth/me")) {
            return new Response(JSON.stringify({
                id: "admin-1",
                email: "owner@example.com",
                displayName: "Owner",
                role: "ADMIN",
            }), { status: 200, headers: { "content-type": "application/json" } });
        }
        if (url.endsWith("/auth/logout")) {
            return new Response(null, { status: 204 });
        }
        return new Response(null, { status: 204 });
    });
    try {
        const loggedIn = await (0, admin_client_1.loginAdmin)({
            email: "owner@example.com",
            password: "SamplePassword123!",
        });
        strict_1.default.equal(loggedIn.email, "owner@example.com");
        const loginCall = calls.find((c) => c.url.endsWith("/auth/login"));
        strict_1.default.ok(loginCall, "Expected POST /auth/login call");
        strict_1.default.equal(loginCall.init?.credentials, "include");
        strict_1.default.equal(loginCall.init?.cache, "no-store");
        strict_1.default.equal((loginCall.init?.headers)["X-XSRF-TOKEN"], "csrf-test-token");
        const me = await (0, admin_client_1.getAuthMe)();
        strict_1.default.equal(me.role, "ADMIN");
        const meCall = calls.find((c) => c.url.endsWith("/auth/me"));
        strict_1.default.ok(meCall);
        strict_1.default.equal(meCall.init?.credentials, "include");
        strict_1.default.equal(meCall.init?.cache, "no-store");
        await (0, admin_client_1.logoutAdmin)();
        const logoutCall = calls.find((c) => c.url.endsWith("/auth/logout"));
        strict_1.default.ok(logoutCall);
        strict_1.default.equal(logoutCall.init?.method, "POST");
        strict_1.default.equal(logoutCall.init?.credentials, "include");
        strict_1.default.equal(logoutCall.init?.cache, "no-store");
        strict_1.default.equal(cookieJar, "", "Expected XSRF-TOKEN cookie to be cleared on logout");
    }
    finally {
        globalThis.fetch = originalFetch;
        if (originalDocument === undefined) {
            delete globalThis.document;
        }
        else {
            globalThis.document = originalDocument;
        }
    }
});
(0, node_test_1.default)("login page has empty initial state, no hardcoded credentials, and clears state on submit and pageshow", () => {
    const loginSource = node_fs_1.default.readFileSync(node_path_1.default.join(FRONTEND_ROOT, "src/app/admin/login/page.tsx"), "utf8");
    strict_1.default.match(loginSource, /const \[email, setEmail\] = useState\(""\)/);
    strict_1.default.match(loginSource, /const \[password, setPassword\] = useState\(""\)/);
    strict_1.default.match(loginSource, /autoComplete="email"/);
    strict_1.default.match(loginSource, /autoComplete="current-password"/);
    strict_1.default.match(loginSource, /window\.addEventListener\("pageshow"/);
    strict_1.default.doesNotMatch(loginSource, /localStorage|sessionStorage/);
    strict_1.default.doesNotMatch(loginSource, /Protected by HTTP-only session/);
    // Verify credentials are cleared after loginAdmin succeeds
    const postLoginSection = loginSource.split("await loginAdmin")[1] ?? "";
    strict_1.default.match(postLoginSection, /setEmail\(""\)/);
    strict_1.default.match(postLoginSection, /setPassword\(""\)/);
});
(0, node_test_1.default)("AdminShell re-verifies session on bfcache pageshow and clears user state on logout", () => {
    const shellSource = node_fs_1.default.readFileSync(node_path_1.default.join(FRONTEND_ROOT, "src/components/admin/AdminShell.tsx"), "utf8");
    strict_1.default.match(shellSource, /window\.addEventListener\("pageshow"/);
    strict_1.default.match(shellSource, /event\.persisted/);
    strict_1.default.match(shellSource, /document\.addEventListener\("visibilitychange"/);
    strict_1.default.match(shellSource, /setUser\(null\)/);
    strict_1.default.match(shellSource, /router\.replace\("\/admin\/login"\)/);
});
(0, node_test_1.default)("next.config.ts disables caching on /admin routes", () => {
    const configSource = node_fs_1.default.readFileSync(node_path_1.default.join(FRONTEND_ROOT, "next.config.ts"), "utf8");
    strict_1.default.match(configSource, /source:\s*"\/admin\/:path\*"/);
    strict_1.default.match(configSource, /no-store/);
    strict_1.default.match(configSource, /process\.env\.VERCEL/);
});
(0, node_test_1.default)("POST /api/revalidate rejects unauthenticated, non-admin, malformed, and arbitrary-tag requests", async () => {
    const originalFetch = globalThis.fetch;
    try {
        // 1. No cookie -> 401
        const noCookieRes = await (0, route_1.POST)(new Request("http://localhost:3000/api/revalidate", {
            method: "POST",
            headers: { "content-type": "application/json" },
            body: JSON.stringify({ tags: ["public-profile"] }),
        }));
        strict_1.default.equal(noCookieRes.status, 401);
        // 2. Non-admin user -> 403
        globalThis.fetch = (async () => new Response(JSON.stringify({ id: "u1", role: "USER" }), {
            status: 200,
            headers: { "content-type": "application/json" },
        }));
        const nonAdminRes = await (0, route_1.POST)(new Request("http://localhost:3000/api/revalidate", {
            method: "POST",
            headers: {
                "content-type": "application/json",
                cookie: "PORTFOLIO_SESSION=valid",
            },
            body: JSON.stringify({ tags: ["public-profile"] }),
        }));
        strict_1.default.equal(nonAdminRes.status, 403);
        // 3. Admin session + arbitrary disallowed tag -> 400
        globalThis.fetch = (async () => new Response(JSON.stringify({ id: "a1", role: "ADMIN" }), {
            status: 200,
            headers: { "content-type": "application/json" },
        }));
        const badTagRes = await (0, route_1.POST)(new Request("http://localhost:3000/api/revalidate", {
            method: "POST",
            headers: {
                "content-type": "application/json",
                cookie: "PORTFOLIO_SESSION=admin-sess",
            },
            body: JSON.stringify({ tags: ["arbitrary-secret-tag"] }),
        }));
        strict_1.default.equal(badTagRes.status, 400);
        // 4. Admin session + malformed JSON -> 400
        const badJsonRes = await (0, route_1.POST)(new Request("http://localhost:3000/api/revalidate", {
            method: "POST",
            headers: {
                "content-type": "application/json",
                cookie: "PORTFOLIO_SESSION=admin-sess",
            },
            body: "{not-valid-json",
        }));
        strict_1.default.equal(badJsonRes.status, 400);
    }
    finally {
        globalThis.fetch = originalFetch;
    }
});
(0, node_test_1.default)("same-origin /api/v1 proxy forwards headers, query, body, Set-Cookie, and blocks path traversal", async () => {
    const originalFetch = globalThis.fetch;
    const originalBackendEnv = process.env.BACKEND_API_BASE_URL;
    process.env.BACKEND_API_BASE_URL = "https://backend.example.com/api/v1";
    try {
        strict_1.default.equal((0, server_env_1.getServerBackendApiBaseUrl)(), "https://backend.example.com/api/v1");
        // Path traversal blocked
        const traversalRes = await (0, route_2.GET)(new server_1.NextRequest("http://localhost:3000/api/v1/..%2Fsecret"), { params: Promise.resolve({ path: ["..", "secret"] }) });
        strict_1.default.equal(traversalRes.status, 400);
        let capturedUrl = "";
        const capturedHeaders = {};
        let capturedBody = "";
        globalThis.fetch = (async (input, init) => {
            capturedUrl = input.toString();
            new Headers(init?.headers).forEach((value, key) => {
                capturedHeaders[key.toLowerCase()] = value;
            });
            capturedBody = init?.body ? Buffer.from(init.body).toString("utf8") : "";
            const headers = new Headers({ "content-type": "application/json" });
            headers.append("set-cookie", "PORTFOLIO_SESSION=abc; Path=/; HttpOnly; SameSite=Lax; Domain=backend.example.com");
            headers.append("set-cookie", "XSRF-TOKEN=xyz; Path=/; SameSite=Lax");
            return new Response(JSON.stringify({ ok: true }), { status: 200, headers });
        });
        const req = new server_1.NextRequest("http://localhost:3000/api/v1/admin/skills?page=1&size=10", {
            method: "POST",
            headers: {
                "content-type": "application/json",
                cookie: "PORTFOLIO_SESSION=abc; XSRF-TOKEN=xyz",
                "x-xsrf-token": "xyz",
            },
            body: JSON.stringify({ name: "Java" }),
        });
        const res = await (0, route_2.POST)(req, {
            params: Promise.resolve({ path: ["admin", "skills"] }),
        });
        strict_1.default.equal(res.status, 200);
        strict_1.default.equal(capturedUrl, "https://backend.example.com/api/v1/admin/skills?page=1&size=10");
        strict_1.default.equal(capturedHeaders["x-xsrf-token"], "xyz");
        strict_1.default.equal(capturedHeaders["cookie"], "PORTFOLIO_SESSION=abc; XSRF-TOKEN=xyz");
        strict_1.default.equal(capturedBody, JSON.stringify({ name: "Java" }));
        const setCookies = res.headers.getSetCookie();
        strict_1.default.equal(setCookies.length, 2);
        strict_1.default.ok(!setCookies[0].includes("Domain=backend.example.com"));
        strict_1.default.equal(res.headers.get("cache-control"), "no-store");
    }
    finally {
        globalThis.fetch = originalFetch;
        if (originalBackendEnv === undefined) {
            delete process.env.BACKEND_API_BASE_URL;
        }
        else {
            process.env.BACKEND_API_BASE_URL = originalBackendEnv;
        }
    }
});
