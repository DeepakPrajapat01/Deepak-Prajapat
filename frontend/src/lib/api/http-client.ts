import { publicEnv } from "../env";

export class ApiError extends Error {
  status: number;
  title: string;
  detail: string;
  fieldErrors?: Record<string, string>;

  constructor(opts: {
    status: number;
    title: string;
    detail: string;
    fieldErrors?: Record<string, string>;
  }) {
    super(opts.detail || opts.title);
    this.name = "ApiError";
    this.status = opts.status;
    this.title = opts.title;
    this.detail = opts.detail;
    this.fieldErrors = opts.fieldErrors;
  }
}

export function getCookieValue(name: string): string | null {
  if (typeof document === "undefined") return null;
  const escaped = name.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
  const match = document.cookie.match(new RegExp(`(?:^|; )${escaped}=([^;]*)`));
  return match ? decodeURIComponent(match[1]) : null;
}

export function clearCookieValue(name: string): void {
  if (typeof document === "undefined") return;
  document.cookie = `${encodeURIComponent(name)}=; Path=/; Max-Age=0; SameSite=Lax`;
}

export async function ensureCsrfToken(): Promise<string | null> {
  const existing = getCookieValue("XSRF-TOKEN");
  if (existing) {
    return existing;
  }
  await fetch(`${publicEnv.apiBaseUrl}/auth/csrf`, {
    method: "GET",
    credentials: "include",
    cache: "no-store",
  });
  return getCookieValue("XSRF-TOKEN");
}

function isMutatingMethod(method: string): boolean {
  const upper = method.toUpperCase();
  return upper === "POST" || upper === "PUT" || upper === "PATCH" || upper === "DELETE";
}

async function parseErrorResponse(response: Response): Promise<ApiError> {
  let title = response.statusText || "Request failed";
  let detail = `HTTP ${response.status}`;
  let fieldErrors: Record<string, string> | undefined;

  try {
    const contentType = response.headers.get("content-type") ?? "";
    if (contentType.includes("json")) {
      const body = (await response.json()) as {
        title?: string;
        detail?: string;
        message?: string;
        errors?: Record<string, string> | Array<{ field?: string; message?: string }>;
        fieldErrors?: Record<string, string>;
      };
      if (body.title) title = body.title;
      if (body.detail) detail = body.detail;
      else if (body.message) detail = body.message;

      if (body.fieldErrors && typeof body.fieldErrors === "object") {
        fieldErrors = body.fieldErrors;
      } else if (body.errors && !Array.isArray(body.errors) && typeof body.errors === "object") {
        fieldErrors = body.errors;
      } else if (Array.isArray(body.errors)) {
        const mapped: Record<string, string> = {};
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
  } catch {
    // Ignore parse errors and fall back to status text
  }

  return new ApiError({
    status: response.status,
    title,
    detail,
    fieldErrors,
  });
}

export async function apiRequest<T>(
  path: string,
  options: {
    method?: string;
    body?: unknown;
    formData?: FormData;
    headers?: Record<string, string>;
  } = {},
): Promise<T> {
  const method = (options.method ?? "GET").toUpperCase();
  const headers: Record<string, string> = {
    Accept: "application/json",
    ...options.headers,
  };

  if (isMutatingMethod(method)) {
    const csrfToken = await ensureCsrfToken();
    if (csrfToken) {
      headers["X-XSRF-TOKEN"] = csrfToken;
    }
  }

  let bodyInit: BodyInit | undefined;
  if (options.formData) {
    bodyInit = options.formData;
  } else if (options.body !== undefined) {
    headers["Content-Type"] = "application/json";
    bodyInit = JSON.stringify(options.body);
  }

  const response = await fetch(`${publicEnv.apiBaseUrl}${path}`, {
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
    return undefined as T;
  }

  const contentType = response.headers.get("content-type") ?? "";
  if (!contentType.includes("json")) {
    return undefined as T;
  }

  return (await response.json()) as T;
}
