import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import { getAuthMe, loginAdmin, logoutAdmin } from "../src/lib/api/admin-client";
import { NextRequest } from "next/server";
import { POST as revalidatePost } from "../src/app/api/revalidate/route";
import { GET as proxyGet, POST as proxyPost } from "../src/app/api/v1/[...path]/route";
import { getServerBackendApiBaseUrl } from "../src/lib/server-env";

const FRONTEND_ROOT = path.resolve(__dirname, "../..");

test("loginAdmin, getAuthMe, and logoutAdmin enforce credentials, no-store cache, and CSRF cleanup", async () => {
  const originalFetch = globalThis.fetch;
  const originalDocument = (globalThis as { document?: unknown }).document;

  const calls: Array<{ url: string; init?: RequestInit }> = [];
  let cookieJar = "XSRF-TOKEN=csrf-test-token";

  (globalThis as { document: { cookie: string } }).document = {
    get cookie() {
      return cookieJar;
    },
    set cookie(val: string) {
      if (val.startsWith("XSRF-TOKEN=;") || val.includes("Max-Age=0")) {
        cookieJar = "";
      } else {
        cookieJar = val;
      }
    },
  };

  globalThis.fetch = (async (input: RequestInfo | URL, init?: RequestInit) => {
    const url = typeof input === "string" ? input : input.toString();
    calls.push({ url, init });

    if (url.endsWith("/auth/login")) {
      return new Response(
        JSON.stringify({
          id: "admin-1",
          email: "owner@example.com",
          displayName: "Owner",
          role: "ADMIN",
        }),
        { status: 200, headers: { "content-type": "application/json" } },
      );
    }

    if (url.endsWith("/auth/me")) {
      return new Response(
        JSON.stringify({
          id: "admin-1",
          email: "owner@example.com",
          displayName: "Owner",
          role: "ADMIN",
        }),
        { status: 200, headers: { "content-type": "application/json" } },
      );
    }

    if (url.endsWith("/auth/logout")) {
      return new Response(null, { status: 204 });
    }

    return new Response(null, { status: 204 });
  }) as typeof fetch;

  try {
    const loggedIn = await loginAdmin({
      email: "owner@example.com",
      password: "SamplePassword123!",
    });
    assert.equal(loggedIn.email, "owner@example.com");

    const loginCall = calls.find((c) => c.url.endsWith("/auth/login"));
    assert.ok(loginCall, "Expected POST /auth/login call");
    assert.equal(loginCall.init?.credentials, "include");
    assert.equal(loginCall.init?.cache, "no-store");
    assert.equal(
      (loginCall.init?.headers as Record<string, string>)["X-XSRF-TOKEN"],
      "csrf-test-token",
    );

    const me = await getAuthMe();
    assert.equal(me.role, "ADMIN");
    const meCall = calls.find((c) => c.url.endsWith("/auth/me"));
    assert.ok(meCall);
    assert.equal(meCall.init?.credentials, "include");
    assert.equal(meCall.init?.cache, "no-store");

    await logoutAdmin();
    const logoutCall = calls.find((c) => c.url.endsWith("/auth/logout"));
    assert.ok(logoutCall);
    assert.equal(logoutCall.init?.method, "POST");
    assert.equal(logoutCall.init?.credentials, "include");
    assert.equal(logoutCall.init?.cache, "no-store");
    assert.equal(cookieJar, "", "Expected XSRF-TOKEN cookie to be cleared on logout");
  } finally {
    globalThis.fetch = originalFetch;
    if (originalDocument === undefined) {
      delete (globalThis as { document?: unknown }).document;
    } else {
      (globalThis as { document?: unknown }).document = originalDocument;
    }
  }
});

test("login page has empty initial state, no hardcoded credentials, and clears state on submit and pageshow", () => {
  const loginSource = fs.readFileSync(
    path.join(FRONTEND_ROOT, "src/app/admin/login/page.tsx"),
    "utf8",
  );

  assert.match(loginSource, /const \[email, setEmail\] = useState\(""\)/);
  assert.match(loginSource, /const \[password, setPassword\] = useState\(""\)/);
  assert.match(loginSource, /autoComplete="email"/);
  assert.match(loginSource, /autoComplete="current-password"/);
  assert.match(loginSource, /window\.addEventListener\("pageshow"/);
  assert.doesNotMatch(loginSource, /localStorage|sessionStorage/);
  assert.doesNotMatch(loginSource, /Protected by HTTP-only session/);

  // Verify credentials are cleared after loginAdmin succeeds
  const postLoginSection = loginSource.split("await loginAdmin")[1] ?? "";
  assert.match(postLoginSection, /setEmail\(""\)/);
  assert.match(postLoginSection, /setPassword\(""\)/);
});

test("AdminShell re-verifies session on bfcache pageshow and clears user state on logout", () => {
  const shellSource = fs.readFileSync(
    path.join(FRONTEND_ROOT, "src/components/admin/AdminShell.tsx"),
    "utf8",
  );

  assert.match(shellSource, /window\.addEventListener\("pageshow"/);
  assert.match(shellSource, /event\.persisted/);
  assert.match(shellSource, /document\.addEventListener\("visibilitychange"/);
  assert.match(shellSource, /setUser\(null\)/);
  assert.match(shellSource, /router\.replace\("\/admin\/login"\)/);
});

test("next.config.ts disables caching on /admin routes", () => {
  const configSource = fs.readFileSync(
    path.join(FRONTEND_ROOT, "next.config.ts"),
    "utf8",
  );

  assert.match(configSource, /source:\s*"\/admin\/:path\*"/);
  assert.match(configSource, /no-store/);
  assert.match(configSource, /process\.env\.VERCEL/);
});

test("POST /api/revalidate rejects unauthenticated, non-admin, malformed, and arbitrary-tag requests", async () => {
  const originalFetch = globalThis.fetch;

  try {
    // 1. No cookie -> 401
    const noCookieRes = await revalidatePost(
      new Request("http://localhost:3000/api/revalidate", {
        method: "POST",
        headers: { "content-type": "application/json" },
        body: JSON.stringify({ tags: ["public-profile"] }),
      }),
    );
    assert.equal(noCookieRes.status, 401);

    // 2. Non-admin user -> 403
    globalThis.fetch = (async () =>
      new Response(JSON.stringify({ id: "u1", role: "USER" }), {
        status: 200,
        headers: { "content-type": "application/json" },
      })) as typeof fetch;

    const nonAdminRes = await revalidatePost(
      new Request("http://localhost:3000/api/revalidate", {
        method: "POST",
        headers: {
          "content-type": "application/json",
          cookie: "PORTFOLIO_SESSION=valid",
        },
        body: JSON.stringify({ tags: ["public-profile"] }),
      }),
    );
    assert.equal(nonAdminRes.status, 403);

    // 3. Admin session + arbitrary disallowed tag -> 400
    globalThis.fetch = (async () =>
      new Response(JSON.stringify({ id: "a1", role: "ADMIN" }), {
        status: 200,
        headers: { "content-type": "application/json" },
      })) as typeof fetch;

    const badTagRes = await revalidatePost(
      new Request("http://localhost:3000/api/revalidate", {
        method: "POST",
        headers: {
          "content-type": "application/json",
          cookie: "PORTFOLIO_SESSION=admin-sess",
        },
        body: JSON.stringify({ tags: ["arbitrary-secret-tag"] }),
      }),
    );
    assert.equal(badTagRes.status, 400);

    // 4. Admin session + malformed JSON -> 400
    const badJsonRes = await revalidatePost(
      new Request("http://localhost:3000/api/revalidate", {
        method: "POST",
        headers: {
          "content-type": "application/json",
          cookie: "PORTFOLIO_SESSION=admin-sess",
        },
        body: "{not-valid-json",
      }),
    );
    assert.equal(badJsonRes.status, 400);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("same-origin /api/v1 proxy forwards headers, query, body, Set-Cookie, and blocks path traversal", async () => {
  const originalFetch = globalThis.fetch;
  const originalBackendEnv = process.env.BACKEND_API_BASE_URL;
  process.env.BACKEND_API_BASE_URL = "https://backend.example.com/api/v1";

  try {
    assert.equal(getServerBackendApiBaseUrl(), "https://backend.example.com/api/v1");

    // Path traversal blocked
    const traversalRes = await proxyGet(
      new NextRequest("http://localhost:3000/api/v1/..%2Fsecret"),
      { params: Promise.resolve({ path: ["..", "secret"] }) },
    );
    assert.equal(traversalRes.status, 400);

    let capturedUrl = "";
    const capturedHeaders: Record<string, string> = {};
    let capturedBody = "";

    globalThis.fetch = (async (input: RequestInfo | URL, init?: RequestInit) => {
      capturedUrl = input.toString();
      new Headers(init?.headers).forEach((value, key) => {
        capturedHeaders[key.toLowerCase()] = value;
      });
      capturedBody = init?.body ? Buffer.from(init.body as ArrayBuffer).toString("utf8") : "";

      const headers = new Headers({ "content-type": "application/json" });
      headers.append(
        "set-cookie",
        "PORTFOLIO_SESSION=abc; Path=/; HttpOnly; SameSite=Lax; Domain=backend.example.com",
      );
      headers.append("set-cookie", "XSRF-TOKEN=xyz; Path=/; SameSite=Lax");
      return new Response(JSON.stringify({ ok: true }), { status: 200, headers });
    }) as typeof fetch;

    const req = new NextRequest("http://localhost:3000/api/v1/admin/skills?page=1&size=10", {
      method: "POST",
      headers: {
        "content-type": "application/json",
        cookie: "PORTFOLIO_SESSION=abc; XSRF-TOKEN=xyz",
        "x-xsrf-token": "xyz",
      },
      body: JSON.stringify({ name: "Java" }),
    });

    const res = await proxyPost(req, {
      params: Promise.resolve({ path: ["admin", "skills"] }),
    });

    assert.equal(res.status, 200);
    assert.equal(capturedUrl, "https://backend.example.com/api/v1/admin/skills?page=1&size=10");
    assert.equal(capturedHeaders["x-xsrf-token"], "xyz");
    assert.equal(capturedHeaders["cookie"], "PORTFOLIO_SESSION=abc; XSRF-TOKEN=xyz");
    assert.equal(capturedBody, JSON.stringify({ name: "Java" }));

    const setCookies = res.headers.getSetCookie();
    assert.equal(setCookies.length, 2);
    assert.ok(!setCookies[0].includes("Domain=backend.example.com"));
    assert.equal(res.headers.get("cache-control"), "no-store");
  } finally {
    globalThis.fetch = originalFetch;
    if (originalBackendEnv === undefined) {
      delete process.env.BACKEND_API_BASE_URL;
    } else {
      process.env.BACKEND_API_BASE_URL = originalBackendEnv;
    }
  }
});
