import { revalidateTag } from "next/cache";
import { NextResponse } from "next/server";
import { getServerBackendApiBaseUrl } from "../../../lib/server-env";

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

function isAllowedTag(tag: string): boolean {
  return (
    ALLOWED_EXACT_TAGS.has(tag) ||
    /^public-project:[a-z0-9-]+$/i.test(tag) ||
    /^public-blog-post:[a-z0-9-]+$/i.test(tag)
  );
}

async function verifyAdminSession(cookieHeader: string | null): Promise<401 | 403 | 200> {
  if (!cookieHeader || !cookieHeader.trim()) {
    return 401;
  }

  try {
    const authRes = await fetch(`${getServerBackendApiBaseUrl()}/auth/me`, {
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

    const user = (await authRes.json().catch(() => null)) as { role?: unknown } | null;
    if (!user || user.role !== "ADMIN") {
      return 403;
    }
    return 200;
  } catch {
    return 401;
  }
}

export async function POST(request: Request) {
  const authStatus = await verifyAdminSession(request.headers.get("cookie"));
  if (authStatus !== 200) {
    return NextResponse.json(
      { detail: authStatus === 403 ? "Admin role required" : "Authentication is required" },
      { status: authStatus, headers: { "Cache-Control": "no-store" } },
    );
  }

  let body: unknown;
  try {
    body = await request.json();
  } catch {
    return NextResponse.json(
      { detail: "Malformed JSON request body" },
      { status: 400, headers: { "Cache-Control": "no-store" } },
    );
  }

  if (
    !body ||
    typeof body !== "object" ||
    Array.isArray(body) ||
    !Array.isArray((body as { tags?: unknown }).tags)
  ) {
    return NextResponse.json(
      { detail: "Request body must contain a tags array" },
      { status: 400, headers: { "Cache-Control": "no-store" } },
    );
  }

  const rawTags = (body as { tags: unknown[] }).tags;
  if (rawTags.length === 0 || rawTags.length > 20) {
    return NextResponse.json(
      { detail: "tags must contain between 1 and 20 items" },
      { status: 400, headers: { "Cache-Control": "no-store" } },
    );
  }

  const validTags: string[] = [];
  for (const tag of rawTags) {
    if (typeof tag !== "string" || !isAllowedTag(tag)) {
      return NextResponse.json(
        { detail: "Invalid or disallowed cache tag" },
        { status: 400, headers: { "Cache-Control": "no-store" } },
      );
    }
    validTags.push(tag);
  }

  for (const tag of validTags) {
    revalidateTag(tag, { expire: 0 });
  }

  return NextResponse.json(
    { revalidated: validTags },
    { headers: { "Cache-Control": "no-store" } },
  );
}
