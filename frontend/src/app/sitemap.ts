import type { MetadataRoute } from "next";
import { publicEnv } from "@/lib/env";
import { getPublicBlogPosts, getPublicProjects } from "@/lib/api/public-client";
import { buildSitemapEntries, fetchAllPages } from "@/lib/seo/sitemap-builder";

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const [projects, posts] = await Promise.all([
    fetchAllPages((page, size) => getPublicProjects(page, size), 100),
    fetchAllPages((page, size) => getPublicBlogPosts(page, size), 100),
  ]);

  return buildSitemapEntries(publicEnv.siteUrl, projects, posts);
}
