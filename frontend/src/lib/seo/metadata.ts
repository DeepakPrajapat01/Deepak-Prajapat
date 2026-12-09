import type { Metadata } from "next";
import type { PublicBlogPostDetail, PublicProject } from "../../types";

export interface PageSeoInput {
  siteUrl: string;
  siteName: string;
  path: string;
  title: string;
  description: string;
  type?: "website" | "article";
  publishedTime?: string | null;
  imageUrl?: string | null;
  canonicalOverride?: string | null;
}

export function buildCanonicalUrl(siteUrl: string, path: string): string {
  const normalizedBase = siteUrl.replace(/\/+$/, "");
  const normalizedPath = path.startsWith("/") ? path : `/${path}`;
  return normalizedPath === "/" ? `${normalizedBase}/` : `${normalizedBase}${normalizedPath}`;
}

export function buildPageMetadata(input: PageSeoInput): Metadata {
  const canonical =
    input.canonicalOverride?.trim() || buildCanonicalUrl(input.siteUrl, input.path);
  const ogImages = input.imageUrl ? [{ url: input.imageUrl, alt: input.title }] : undefined;

  return {
    title: input.title,
    description: input.description,
    alternates: {
      canonical,
    },
    openGraph: {
      title: input.title,
      description: input.description,
      url: canonical,
      siteName: input.siteName,
      type: input.type ?? "website",
      ...(input.publishedTime ? { publishedTime: input.publishedTime } : {}),
      ...(ogImages ? { images: ogImages } : {}),
    },
    twitter: {
      card: input.imageUrl ? "summary_large_image" : "summary",
      title: input.title,
      description: input.description,
      ...(input.imageUrl ? { images: [input.imageUrl] } : {}),
    },
  };
}

export function buildProjectMetadata(
  project: PublicProject,
  siteUrl: string,
  siteName: string,
  thumbnailUrl?: string | null,
): Metadata {
  const title = project.seoTitle?.trim() || project.title;
  const description = project.seoDescription?.trim() || project.summary;
  const firstGalleryUrl = project.media[0]?.deliveryUrl ?? null;

  return buildPageMetadata({
    siteUrl,
    siteName,
    path: `/projects/${encodeURIComponent(project.slug)}`,
    title,
    description,
    type: "article",
    publishedTime: project.publishedAt,
    imageUrl: thumbnailUrl ?? firstGalleryUrl,
  });
}

export function buildBlogPostMetadata(
  post: PublicBlogPostDetail,
  siteUrl: string,
  siteName: string,
  coverUrl?: string | null,
): Metadata {
  const title = post.seoTitle?.trim() || post.title;
  const description = post.seoDescription?.trim() || post.excerpt;

  return buildPageMetadata({
    siteUrl,
    siteName,
    path: `/blog/${encodeURIComponent(post.slug)}`,
    title,
    description,
    type: "article",
    publishedTime: post.publishedAt,
    imageUrl: coverUrl,
    canonicalOverride: post.canonicalUrl,
  });
}
