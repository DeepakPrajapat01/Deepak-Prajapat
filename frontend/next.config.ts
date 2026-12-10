import type { NextConfig } from "next";

function buildImageRemotePatterns(): NonNullable<NextConfig["images"]>["remotePatterns"] {
  const apiUrl = process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8080/api/v1";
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

const nextConfig: NextConfig = {
  output: "standalone",
  cacheComponents: true,
  partialPrefetching: true,
  images: {
    formats: ["image/avif", "image/webp"],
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
