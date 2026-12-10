import type { Metadata } from "next";
import type { PublicBlogPostDetail, PublicBranding, PublicProject } from "../../types";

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
  icons?: Metadata["icons"];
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
    ...(input.icons ? { icons: input.icons } : {}),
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
  icons?: Metadata["icons"],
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
    icons,
  });
}

export function buildBlogPostMetadata(
  post: PublicBlogPostDetail,
  siteUrl: string,
  siteName: string,
  coverUrl?: string | null,
  icons?: Metadata["icons"],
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
    icons,
  });
}

export function buildFaviconUrl(
  branding: PublicBranding | null | undefined,
  apiBaseUrl: string,
): string | null {
  if (!branding?.faviconMediaId && !branding?.faviconUrl) {
    return null;
  }
  const base =
    branding.faviconUrl && /^https?:\/\//i.test(branding.faviconUrl)
      ? branding.faviconUrl
      : branding.faviconMediaId
        ? `${apiBaseUrl.replace(/\/+$/, "")}/public/media/${encodeURIComponent(branding.faviconMediaId)}`
        : null;
  if (!base) {
    return null;
  }
  const separator = base.includes("?") ? "&" : "?";
  const version = branding.faviconVersion > 0 ? branding.faviconVersion : 1;
  return `${base}${separator}v=${version}`;
}

export function buildFaviconMetadata(
  branding: PublicBranding | null | undefined,
  apiBaseUrl: string,
): NonNullable<Metadata["icons"]> {
  const customUrl = buildFaviconUrl(branding, apiBaseUrl);
  if (customUrl) {
    return {
      icon: [
        {
          url: customUrl,
          ...(branding?.faviconMimeType ? { type: branding.faviconMimeType } : {}),
        },
      ],
      shortcut: [customUrl],
    };
  }
  return {
    icon: [{ url: "/default-favicon.svg", type: "image/svg+xml" }],
    shortcut: ["/default-favicon.svg"],
  };
}
