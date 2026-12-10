import { cacheLife, cacheTag } from "next/cache";
import { getServerBackendApiBaseUrl } from "@/lib/server-env";
import type {
  PageResponse,
  PublicBlogCategory,
  PublicBlogPostDetail,
  PublicBlogPostSummary,
  PublicBlogTag,
  PublicBranding,
  PublicEducation,
  PublicExperience,
  PublicProfile,
  PublicProject,
  PublicSkill,
  PublicSocialLink,
} from "@/types";

/**
 * Public-only API client using Next.js 16 Cache Components (`"use cache"` + `cacheLife`).
 * Admin, authenticated, and private resume/media endpoints must NEVER use this module.
 */
export const PUBLIC_CACHE_SECONDS = 60;

async function fetchPublicJson<T>(path: string): Promise<T | null> {
  const url = `${getServerBackendApiBaseUrl()}${path}`;
  try {
    const response = await fetch(url, {
      headers: {
        Accept: "application/json",
      },
    });
    if (!response.ok) {
      return null;
    }
    return (await response.json()) as T;
  } catch {
    return null;
  }
}

export { buildPublicMediaUrl, buildPublicResumeUrl } from "./media-urls";

export async function getPublicProfile(): Promise<PublicProfile | null> {
  "use cache";
  cacheTag("public-profile");
  cacheLife({ stale: PUBLIC_CACHE_SECONDS, revalidate: PUBLIC_CACHE_SECONDS, expire: 3600 });
  return fetchPublicJson<PublicProfile>("/public/profile");
}

export async function getPublicSkills(): Promise<PublicSkill[]> {
  "use cache";
  cacheTag("public-skills");
  cacheLife({ stale: PUBLIC_CACHE_SECONDS, revalidate: PUBLIC_CACHE_SECONDS, expire: 3600 });
  return (await fetchPublicJson<PublicSkill[]>("/public/skills")) ?? [];
}

export async function getPublicEducation(): Promise<PublicEducation[]> {
  "use cache";
  cacheTag("public-education");
  cacheLife({ stale: PUBLIC_CACHE_SECONDS, revalidate: PUBLIC_CACHE_SECONDS, expire: 3600 });
  return (await fetchPublicJson<PublicEducation[]>("/public/education")) ?? [];
}

export async function getPublicExperience(): Promise<PublicExperience[]> {
  "use cache";
  cacheTag("public-experience");
  cacheLife({ stale: PUBLIC_CACHE_SECONDS, revalidate: PUBLIC_CACHE_SECONDS, expire: 3600 });
  return (await fetchPublicJson<PublicExperience[]>("/public/experience")) ?? [];
}

export async function getPublicSocialLinks(): Promise<PublicSocialLink[]> {
  "use cache";
  cacheTag("public-social-links");
  cacheLife({ stale: PUBLIC_CACHE_SECONDS, revalidate: PUBLIC_CACHE_SECONDS, expire: 3600 });
  return (await fetchPublicJson<PublicSocialLink[]>("/public/social-links")) ?? [];
}

export async function getPublicProjects(
  page = 0,
  size = 50,
  featured?: boolean,
): Promise<PageResponse<PublicProject>> {
  "use cache";
  cacheTag("public-projects");
  cacheLife({ stale: PUBLIC_CACHE_SECONDS, revalidate: PUBLIC_CACHE_SECONDS, expire: 3600 });
  const params = new URLSearchParams({
    page: String(page),
    size: String(size),
  });
  if (typeof featured === "boolean") {
    params.set("featured", String(featured));
  }
  return (
    (await fetchPublicJson<PageResponse<PublicProject>>(
      `/public/projects?${params.toString()}`,
    )) ?? {
      content: [],
      page: 0,
      size,
      totalElements: 0,
      totalPages: 0,
    }
  );
}

export async function getPublicProjectBySlug(slug: string): Promise<PublicProject | null> {
  "use cache";
  cacheTag("public-projects", `public-project:${slug}`);
  cacheLife({ stale: PUBLIC_CACHE_SECONDS, revalidate: PUBLIC_CACHE_SECONDS, expire: 3600 });
  return fetchPublicJson<PublicProject>(`/public/projects/${encodeURIComponent(slug)}`);
}

export async function getPublicBlogPosts(
  page = 0,
  size = 50,
  category?: string,
  tag?: string,
): Promise<PageResponse<PublicBlogPostSummary>> {
  "use cache";
  cacheTag("public-blog-posts");
  cacheLife({ stale: PUBLIC_CACHE_SECONDS, revalidate: PUBLIC_CACHE_SECONDS, expire: 3600 });
  const params = new URLSearchParams({
    page: String(page),
    size: String(size),
  });
  if (category) {
    params.set("category", category);
  }
  if (tag) {
    params.set("tag", tag);
  }
  return (
    (await fetchPublicJson<PageResponse<PublicBlogPostSummary>>(
      `/public/blog-posts?${params.toString()}`,
    )) ?? {
      content: [],
      page: 0,
      size,
      totalElements: 0,
      totalPages: 0,
    }
  );
}

export async function getPublicBlogPostBySlug(
  slug: string,
): Promise<PublicBlogPostDetail | null> {
  "use cache";
  cacheTag("public-blog-posts", `public-blog-post:${slug}`);
  cacheLife({ stale: PUBLIC_CACHE_SECONDS, revalidate: PUBLIC_CACHE_SECONDS, expire: 3600 });
  return fetchPublicJson<PublicBlogPostDetail>(
    `/public/blog-posts/${encodeURIComponent(slug)}`,
  );
}

export async function getPublicBlogCategories(): Promise<PublicBlogCategory[]> {
  "use cache";
  cacheTag("public-blog-categories");
  cacheLife({ stale: PUBLIC_CACHE_SECONDS, revalidate: PUBLIC_CACHE_SECONDS, expire: 3600 });
  return (await fetchPublicJson<PublicBlogCategory[]>("/public/blog-categories")) ?? [];
}

export async function getPublicBranding(): Promise<PublicBranding | null> {
  "use cache";
  cacheTag("public-branding");
  cacheLife({ stale: PUBLIC_CACHE_SECONDS, revalidate: PUBLIC_CACHE_SECONDS, expire: 3600 });
  return fetchPublicJson<PublicBranding>("/public/branding");
}

export async function getPublicBlogTags(): Promise<PublicBlogTag[]> {
  "use cache";
  cacheTag("public-blog-tags");
  cacheLife({ stale: PUBLIC_CACHE_SECONDS, revalidate: PUBLIC_CACHE_SECONDS, expire: 3600 });
  return (await fetchPublicJson<PublicBlogTag[]>("/public/blog-tags")) ?? [];
}
