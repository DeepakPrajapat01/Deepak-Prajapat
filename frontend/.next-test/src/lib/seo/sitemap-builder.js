"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.fetchAllPages = fetchAllPages;
exports.buildSitemapEntries = buildSitemapEntries;
const metadata_1 = require("./metadata");
const STATIC_PUBLIC_PATHS = ["/", "/about", "/projects", "/blog", "/contact"];
const MAX_PAGINATION_PAGES = 1000;
const MAX_SITEMAP_URLS = 50_000;
/**
 * Collects all items across paginated backend responses while guarding against
 * empty responses, backend failures, and infinite pagination loops.
 */
async function fetchAllPages(fetchPage, pageSize = 100) {
    const collected = [];
    const safeSize = Math.min(Math.max(1, pageSize), 100);
    for (let page = 0; page < MAX_PAGINATION_PAGES; page++) {
        let response;
        try {
            response = await fetchPage(page, safeSize);
        }
        catch {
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
function buildSitemapEntries(siteUrl, projects, posts) {
    const seen = new Set();
    const entries = [];
    const pushUnique = (entry) => {
        if (entries.length >= MAX_SITEMAP_URLS || seen.has(entry.url)) {
            return;
        }
        seen.add(entry.url);
        entries.push(entry);
    };
    for (const path of STATIC_PUBLIC_PATHS) {
        pushUnique({
            url: (0, metadata_1.buildCanonicalUrl)(siteUrl, path),
            changeFrequency: path === "/" ? "weekly" : "monthly",
            priority: path === "/" ? 1.0 : 0.8,
        });
    }
    for (const project of projects) {
        if (!project.slug) {
            continue;
        }
        pushUnique({
            url: (0, metadata_1.buildCanonicalUrl)(siteUrl, `/projects/${encodeURIComponent(project.slug)}`),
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
            url: (0, metadata_1.buildCanonicalUrl)(siteUrl, `/blog/${encodeURIComponent(post.slug)}`),
            ...(post.publishedAt ? { lastModified: post.publishedAt } : {}),
            changeFrequency: "weekly",
            priority: 0.7,
        });
    }
    return entries;
}
