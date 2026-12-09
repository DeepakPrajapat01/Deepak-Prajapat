import type { MetadataRoute } from "next";
import type { PageResponse, PublicBlogPostSummary, PublicProject } from "../../types";
import { buildCanonicalUrl } from "./metadata";

const STATIC_PUBLIC_PATHS = ["/", "/about", "/projects", "/blog", "/contact"] as const;
const MAX_PAGINATION_PAGES = 1000;
const MAX_SITEMAP_URLS = 50_000;

/**
 * Collects all items across paginated backend responses while guarding against
 * empty responses, backend failures, and infinite pagination loops.
 */
export async function fetchAllPages<T>(
  fetchPage: (page: number, size: number) => Promise<PageResponse<T>>,
  pageSize = 100,
): Promise<T[]> {
  const collected: T[] = [];
  const safeSize = Math.min(Math.max(1, pageSize), 100);

  for (let page = 0; page < MAX_PAGINATION_PAGES; page++) {
    let response: PageResponse<T>;
    try {
      response = await fetchPage(page, safeSize);
    } catch {
      break;
    }

    if (!response || !Array.isArray(response.content) || response.content.length === 0) {
      break;
    }

    collected.push(...response.content);

    if (response.totalPages <= 0 || page + 1 >= response.totalPages) {
      break;
    }
  }

  return collected;
}

export function buildSitemapEntries(
  siteUrl: string,
  projects: PublicProject[],
  posts: PublicBlogPostSummary[],
): MetadataRoute.Sitemap {
  const seen = new Set<string>();
  const entries: MetadataRoute.Sitemap = [];

  const pushUnique = (entry: MetadataRoute.Sitemap[number]) => {
    if (entries.length >= MAX_SITEMAP_URLS || seen.has(entry.url)) {
      return;
    }
    seen.add(entry.url);
    entries.push(entry);
  };

  for (const path of STATIC_PUBLIC_PATHS) {
    pushUnique({
      url: buildCanonicalUrl(siteUrl, path),
      changeFrequency: path === "/" ? "weekly" : "monthly",
      priority: path === "/" ? 1.0 : 0.8,
    });
  }

  for (const project of projects) {
    if (!project.slug) {
      continue;
    }
    pushUnique({
      url: buildCanonicalUrl(siteUrl, `/projects/${encodeURIComponent(project.slug)}`),
      ...(project.publishedAt ? { lastModified: project.publishedAt } : {}),
      changeFrequency: "monthly",
      priority: project.featured ? 0.9 : 0.7,
    });
  }

  for (const post of posts) {
    if (!post.slug) {
      continue;
    }
    pushUnique({
      url: buildCanonicalUrl(siteUrl, `/blog/${encodeURIComponent(post.slug)}`),
      ...(post.publishedAt ? { lastModified: post.publishedAt } : {}),
      changeFrequency: "weekly",
      priority: 0.7,
    });
  }

  return entries;
}
