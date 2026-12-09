import type {
  PublicBlogPostDetail,
  PublicProfile,
  PublicProject,
  PublicSocialLink,
} from "../../types";
import { buildCanonicalUrl } from "./metadata";

/**
 * Safely serializes JSON-LD for inline script injection without XSS risk.
 */
export function serializeJsonLd(data: Record<string, unknown>): string {
  return JSON.stringify(data)
    .replaceAll("<", "\\u003c")
    .replaceAll(">", "\\u003e")
    .replaceAll("&", "\\u0026")
    .replaceAll("\u2028", "\\u2028")
    .replaceAll("\u2029", "\\u2029");
}

export function buildWebSiteJsonLd(
  siteUrl: string,
  siteName: string,
  description: string,
): Record<string, unknown> {
  return {
    "@context": "https://schema.org",
    "@type": "WebSite",
    name: siteName,
    url: buildCanonicalUrl(siteUrl, "/"),
    description,
  };
}

export function buildPersonJsonLd(
  profile: PublicProfile,
  socialLinks: PublicSocialLink[],
  siteUrl: string,
): Record<string, unknown> {
  const sameAs = socialLinks
    .map((link) => link.url)
    .filter((url) => url.startsWith("https://") || url.startsWith("http://"));

  return {
    "@context": "https://schema.org",
    "@type": "Person",
    name: profile.fullName,
    jobTitle: profile.headline,
    description: profile.shortBio,
    url: buildCanonicalUrl(siteUrl, "/about"),
    ...(profile.publicEmail ? { email: `mailto:${profile.publicEmail}` } : {}),
    ...(sameAs.length > 0 ? { sameAs } : {}),
  };
}

export function buildProjectJsonLd(
  project: PublicProject,
  siteUrl: string,
  authorName?: string | null,
): Record<string, unknown> {
  const url = buildCanonicalUrl(siteUrl, `/projects/${encodeURIComponent(project.slug)}`);
  return {
    "@context": "https://schema.org",
    "@type": "CreativeWork",
    name: project.title,
    description: project.seoDescription?.trim() || project.summary,
    url,
    ...(project.publishedAt ? { datePublished: project.publishedAt } : {}),
    ...(authorName ? { author: { "@type": "Person", name: authorName } } : {}),
    ...(project.technologies.length > 0 ? { keywords: project.technologies.join(", ") } : {}),
  };
}

export function buildBlogPostJsonLd(
  post: PublicBlogPostDetail,
  siteUrl: string,
  authorName?: string | null,
): Record<string, unknown> {
  const url =
    post.canonicalUrl?.trim() ||
    buildCanonicalUrl(siteUrl, `/blog/${encodeURIComponent(post.slug)}`);
  const tagNames = post.tags.map((t) => t.name);

  return {
    "@context": "https://schema.org",
    "@type": "BlogPosting",
    headline: post.title,
    description: post.seoDescription?.trim() || post.excerpt,
    url,
    mainEntityOfPage: url,
    ...(post.publishedAt ? { datePublished: post.publishedAt } : {}),
    ...(authorName ? { author: { "@type": "Person", name: authorName } } : {}),
    ...(tagNames.length > 0 ? { keywords: tagNames.join(", ") } : {}),
  };
}
