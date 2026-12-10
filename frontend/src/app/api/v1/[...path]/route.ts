import { NextResponse, type NextRequest } from "next/server";
import { getServerBackendApiBaseUrl } from "../../../../lib/server-env";

const ALLOWED_REQUEST_HEADERS = [
  "accept",
  "accept-language",
  "content-type",
  "cookie",
  "x-xsrf-token",
  "x-correlation-id",
  "if-none-match",
  "if-modified-since",
  "range",
  "user-agent",
] as const;

const HOP_BY_HOP_RESPONSE_HEADERS = new Set([
  "connection",
  "keep-alive",
  "proxy-authenticate",
  "proxy-authorization",
  "te",
  "trailer",
  "transfer-encoding",
  "upgrade",
  "content-encoding",
  "content-length",
  "set-cookie",
]);

function hasUnsafePathSegment(segments: string[]): boolean {
  if (segments.length === 0) {
    return true;
  }
  return segments.some(
    (segment) =>
      !segment ||
      segment === "." ||
      segment === ".." ||
      segment.includes("/") ||
      segment.includes("\\") ||
      segment.includes("://"),
  );
}

function sanitizeSetCookieForFrontendOrigin(rawCookie: string): string {
  // Strip backend Domain=... so the browser binds the cookie to the frontend host.
  return rawCookie
    .split(";")
    .filter((part) => !/^\s*domain\s*=/i.test(part))
    .join(";");
}

async function proxyRequest(
  request: NextRequest,
  context: { params: Promise<{ path: string[] }> },
): Promise<Response> {
  const { path } = await context.params;
  if (!Array.isArray(path) || hasUnsafePathSegment(path)) {
    return NextResponse.json({ detail: "Invalid API path" }, { status: 400 });
  }

  const backendBase = getServerBackendApiBaseUrl();
  const backendOrigin = new URL(backendBase).origin;
  const encodedPath = path.map((segment) => encodeURIComponent(segment)).join("/");
  const targetUrl = new URL(`${backendBase}/${encodedPath}${request.nextUrl.search}`);

  if (targetUrl.origin !== backendOrigin) {
    return NextResponse.json({ detail: "Forbidden proxy destination" }, { status: 400 });
  }

  const forwardHeaders = new Headers();
  for (const headerName of ALLOWED_REQUEST_HEADERS) {
    const value = request.headers.get(headerName);
    if (value !== null) {
      forwardHeaders.set(headerName, value);
    }
  }

  const forwardedFor = request.headers.get("x-forwarded-for");
  if (forwardedFor) {
    forwardHeaders.set("x-forwarded-for", forwardedFor);
  }
  const forwardedProto =
    request.headers.get("x-forwarded-proto") ??
    request.nextUrl.protocol.replace(/:$/, "");
  if (forwardedProto) {
    forwardHeaders.set("x-forwarded-proto", forwardedProto);
  }
  const host = request.headers.get("host");
  if (host) {
    forwardHeaders.set("x-forwarded-host", host);
  }

  const method = request.method.toUpperCase();
  const body =
    method === "GET" || method === "HEAD" ? undefined : await request.arrayBuffer();

  let upstream: Response;
  try {
    upstream = await fetch(targetUrl, {
      method,
      headers: forwardHeaders,
      body,
      redirect: "manual",
      cache: "no-store",
    });
  } catch {
    return NextResponse.json(
      { detail: "Backend service is unavailable" },
      { status: 502 },
    );
  }

  const responseHeaders = new Headers();
  upstream.headers.forEach((value, key) => {
    if (!HOP_BY_HOP_RESPONSE_HEADERS.has(key.toLowerCase())) {
      responseHeaders.set(key, value);
    }
  });

  const setCookies =
    typeof upstream.headers.getSetCookie === "function"
      ? upstream.headers.getSetCookie()
      : [];
  for (const cookie of setCookies) {
    responseHeaders.append("set-cookie", sanitizeSetCookieForFrontendOrigin(cookie));
  }

  const topSegment = path[0] ?? "";
  if (topSegment === "auth" || topSegment === "admin") {
    responseHeaders.set("cache-control", "no-store");
  }

  const responseBody =
    method === "HEAD" || upstream.status === 204 || upstream.status === 304
      ? null
      : await upstream.arrayBuffer();

  return new NextResponse(responseBody, {
    status: upstream.status,
    statusText: upstream.statusText,
    headers: responseHeaders,
  });
}

export async function GET(
  request: NextRequest,
  context: { params: Promise<{ path: string[] }> },
) {
  return proxyRequest(request, context);
}

export async function POST(
  request: NextRequest,
  context: { params: Promise<{ path: string[] }> },
) {
  return proxyRequest(request, context);
}

export async function PUT(
  request: NextRequest,
  context: { params: Promise<{ path: string[] }> },
) {
  return proxyRequest(request, context);
}

export async function PATCH(
  request: NextRequest,
  context: { params: Promise<{ path: string[] }> },
) {
  return proxyRequest(request, context);
}

export async function DELETE(
  request: NextRequest,
  context: { params: Promise<{ path: string[] }> },
) {
  return proxyRequest(request, context);
}

export async function OPTIONS(
  request: NextRequest,
  context: { params: Promise<{ path: string[] }> },
) {
  return proxyRequest(request, context);
}

export async function HEAD(
  request: NextRequest,
  context: { params: Promise<{ path: string[] }> },
) {
  return proxyRequest(request, context);
}
