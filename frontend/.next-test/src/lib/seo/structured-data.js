"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.serializeJsonLd = serializeJsonLd;
exports.buildWebSiteJsonLd = buildWebSiteJsonLd;
exports.buildPersonJsonLd = buildPersonJsonLd;
exports.buildProjectJsonLd = buildProjectJsonLd;
exports.buildBlogPostJsonLd = buildBlogPostJsonLd;
const metadata_1 = require("./metadata");
/**
 * Safely serializes JSON-LD for inline script injection without XSS risk.
 */
function serializeJsonLd(data) {
    return JSON.stringify(data)
        .replaceAll("<", "\\u003c")
        .replaceAll(">", "\\u003e")
        .replaceAll("&", "\\u0026")
        .replaceAll("\u2028", "\\u2028")
        .replaceAll("\u2029", "\\u2029");
}
function buildWebSiteJsonLd(siteUrl, siteName, description) {
    return {
        "@context": "https://schema.org",
        "@type": "WebSite",
        name: siteName,
        url: (0, metadata_1.buildCanonicalUrl)(siteUrl, "/"),
        description,
    };
}
function buildPersonJsonLd(profile, socialLinks, siteUrl) {
    const sameAs = socialLinks
        .map((link) => link.url)
        .filter((url) => url.startsWith("https://") || url.startsWith("http://"));
    return {
        "@context": "https://schema.org",
        "@type": "Person",
        name: profile.fullName,
        jobTitle: profile.headline,
        description: profile.shortBio,
        url: (0, metadata_1.buildCanonicalUrl)(siteUrl, "/about"),
        ...(profile.publicEmail ? { email: `mailto:${profile.publicEmail}` } : {}),
        ...(sameAs.length > 0 ? { sameAs } : {}),
    };
}
function buildProjectJsonLd(project, siteUrl, authorName) {
    const url = (0, metadata_1.buildCanonicalUrl)(siteUrl, `/projects/${encodeURIComponent(project.slug)}`);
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
function buildBlogPostJsonLd(post, siteUrl, authorName) {
    const url = post.canonicalUrl?.trim() ||
        (0, metadata_1.buildCanonicalUrl)(siteUrl, `/blog/${encodeURIComponent(post.slug)}`);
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
