import type { NextConfig } from "next";

function buildImageRemotePatterns(): NonNullable<NextConfig["images"]>["remotePatterns"] {
  const apiUrl =
    process.env.BACKEND_API_BASE_URL ??
    process.env.NEXT_PUBLIC_API_BASE_URL ??
    "http://localhost:8080/api/v1";
  const candidates: Array<{ url: string | undefined; pathname: string }> = [
    { url: apiUrl, pathname: "/api/v1/public/media/**" },
    { url: process.env.S3_PUBLIC_BASE_URL, pathname: "/**" },
  ];
  const patterns: NonNullable<NextConfig["images"]>["remotePatterns"] = [];
  const seen = new Set<string>();

  for (const candidate of candidates) {
    if (!candidate.url) {
      continue;
    }
    try {
      const parsed = new URL(candidate.url);
      if (parsed.protocol !== "http:" && parsed.protocol !== "https:") {
        continue;
      }
      const key = `${parsed.protocol}//${parsed.hostname}:${parsed.port}:${candidate.pathname}`;
      if (seen.has(key)) {
        continue;
      }
      seen.add(key);
      patterns.push({
        protocol: parsed.protocol === "https:" ? "https" : "http",
        hostname: parsed.hostname,
        port: parsed.port || undefined,
        pathname: candidate.pathname,
      });
    } catch {
      // Ignore malformed optional URLs
    }
  }
  return patterns;
}

function hasLocalImageHost(): boolean {
  const urls = [
    process.env.BACKEND_API_BASE_URL,
    process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8080/api/v1",
    process.env.S3_PUBLIC_BASE_URL,
  ];
  for (const raw of urls) {
    if (!raw) continue;
    try {
      const host = new URL(raw).hostname.toLowerCase();
      if (
        host === "localhost" ||
        host === "127.0.0.1" ||
        host === "::1" ||
        host.endsWith(".local") ||
        /^10\./.test(host) ||
        /^192\.168\./.test(host) ||
        /^172\.(1[6-9]|2\d|3[0-1])\./.test(host)
      ) {
        return true;
      }
    } catch {
      // Ignore malformed optional URLs
    }
  }
  return false;
}

const nextConfig: NextConfig = {
  // Vercel handles Next.js output natively; keep standalone for Docker/self-hosted builds.
  ...(process.env.VERCEL ? {} : { output: "standalone" as const }),
  cacheComponents: true,
  partialPrefetching: true,
  images: {
    formats: ["image/avif", "image/webp"],
    dangerouslyAllowLocalIP: hasLocalImageHost(),
    remotePatterns: buildImageRemotePatterns(),
  },
  async headers() {
    return [
      {
        source: "/admin/:path*",
        headers: [
          {
            key: "Cache-Control",
            value: "no-store, no-cache, must-revalidate, private",
          },
          { key: "Pragma", value: "no-cache" },
          { key: "Expires", value: "0" },
        ],
      },
    ];
  },
  experimental: {
    turbopackPluginRuntimeStrategy: "workerThreads",
  },
  turbopack: {
    rules: {
      "*.css": {
        loaders: ["@tailwindcss/turbopack"],
        as: "*.css",
      },
    },
  },
};

export default nextConfig;
