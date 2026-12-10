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
});
