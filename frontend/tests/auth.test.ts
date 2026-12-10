import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import { getAuthMe, loginAdmin, logoutAdmin } from "../src/lib/api/admin-client";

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
});
