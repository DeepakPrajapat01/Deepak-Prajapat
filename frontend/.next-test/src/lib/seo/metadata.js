"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.buildCanonicalUrl = buildCanonicalUrl;
exports.buildPageMetadata = buildPageMetadata;
exports.buildProjectMetadata = buildProjectMetadata;
exports.buildBlogPostMetadata = buildBlogPostMetadata;
function buildCanonicalUrl(siteUrl, path) {
    const normalizedBase = siteUrl.replace(/\/+$/, "");
    const normalizedPath = path.startsWith("/") ? path : `/${path}`;
    return normalizedPath === "/" ? `${normalizedBase}/` : `${normalizedBase}${normalizedPath}`;
}
function buildPageMetadata(input) {
    const canonical = input.canonicalOverride?.trim() || buildCanonicalUrl(input.siteUrl, input.path);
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
function buildProjectMetadata(project, siteUrl, siteName, thumbnailUrl) {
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
function buildBlogPostMetadata(post, siteUrl, siteName, coverUrl) {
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
