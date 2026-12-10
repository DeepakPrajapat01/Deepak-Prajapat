"use strict";
var __importDefault = (this && this.__importDefault) || function (mod) {
    return (mod && mod.__esModule) ? mod : { "default": mod };
};
Object.defineProperty(exports, "__esModule", { value: true });
const node_test_1 = __importDefault(require("node:test"));
const strict_1 = __importDefault(require("node:assert/strict"));
const metadata_1 = require("../src/lib/seo/metadata");
const sitemap_builder_1 = require("../src/lib/seo/sitemap-builder");
const structured_data_1 = require("../src/lib/seo/structured-data");
(0, node_test_1.default)("buildCanonicalUrl normalizes slashes", () => {
    strict_1.default.equal((0, metadata_1.buildCanonicalUrl)("https://portfolio.example.com/", "/"), "https://portfolio.example.com/");
    strict_1.default.equal((0, metadata_1.buildCanonicalUrl)("https://portfolio.example.com/", "projects/demo"), "https://portfolio.example.com/projects/demo");
});
(0, node_test_1.default)("buildPageMetadata populates canonical, OpenGraph, and Twitter cards", () => {
    const meta = (0, metadata_1.buildPageMetadata)({
        siteUrl: "https://portfolio.example.com",
        siteName: "Alex Portfolio",
        path: "/about",
        title: "About Alex",
        description: "Backend architect.",
    });
    strict_1.default.equal(meta.title, "About Alex");
    strict_1.default.equal(meta.description, "Backend architect.");
    strict_1.default.equal(meta.alternates?.canonical, "https://portfolio.example.com/about");
    strict_1.default.equal(meta.openGraph?.url, "https://portfolio.example.com/about");
});
(0, node_test_1.default)("buildProjectMetadata uses SEO overrides and falls back to summary", () => {
    const meta = (0, metadata_1.buildProjectMetadata)({
        title: "Queue Engine",
        slug: "queue-engine",
        summary: "Fallback summary",
        problemStatement: null,
        solution: null,
        content: "Body",
        thumbnailMediaId: null,
        repositoryUrl: null,
        liveUrl: null,
        featured: true,
        displayOrder: 0,
        publishedAt: "2026-12-01T00:00:00Z",
        seoTitle: "Custom SEO Title",
        seoDescription: null,
        technologies: ["Java"],
        media: [],
    }, "https://portfolio.example.com", "Alex Portfolio");
    strict_1.default.equal(meta.title, "Custom SEO Title");
    strict_1.default.equal(meta.description, "Fallback summary");
});
(0, node_test_1.default)("buildBlogPostMetadata respects canonicalUrl override", () => {
    const meta = (0, metadata_1.buildBlogPostMetadata)({
        title: "Flyway Guide",
        slug: "flyway-guide",
        excerpt: "Safe migrations.",
        body: "# Body",
        renderedHtml: "<h1>Body</h1>",
        coverMediaId: null,
        publishedAt: "2026-12-02T00:00:00Z",
        readingTimeMinutes: 3,
        seoTitle: null,
        seoDescription: "Custom blog SEO",
        canonicalUrl: "https://external.example.com/flyway",
        categories: [],
        tags: [],
    }, "https://portfolio.example.com", "Alex Portfolio");
    strict_1.default.equal(meta.title, "Flyway Guide");
    strict_1.default.equal(meta.description, "Custom blog SEO");
    strict_1.default.equal(meta.alternates?.canonical, "https://external.example.com/flyway");
});
(0, node_test_1.default)("serializeJsonLd escapes closing script tags and HTML characters", () => {
    const serialized = (0, structured_data_1.serializeJsonLd)({
        name: "</script><script>alert(1)</script>&test",
    });
    strict_1.default.equal(serialized.includes("</script>"), false);
    strict_1.default.equal(serialized.includes("\\u003c/script\\u003e"), true);
    strict_1.default.equal(serialized.includes("\\u0026test"), true);
});
(0, node_test_1.default)("buildSitemapEntries includes canonical public URLs, deduplicates, and excludes admin/auth", () => {
    const entries = (0, sitemap_builder_1.buildSitemapEntries)("https://portfolio.example.com", [
        {
            title: "Demo",
            slug: "demo-project",
            summary: "Summary",
            problemStatement: null,
            solution: null,
            content: "Body",
            thumbnailMediaId: null,
            repositoryUrl: null,
            liveUrl: null,
            featured: true,
            displayOrder: 0,
            publishedAt: "2026-12-01T00:00:00Z",
            seoTitle: null,
            seoDescription: null,
            technologies: [],
            media: [],
        },
        {
            title: "Demo Duplicate",
            slug: "demo-project",
            summary: "Summary",
            problemStatement: null,
            solution: null,
            content: "Body",
            thumbnailMediaId: null,
            repositoryUrl: null,
            liveUrl: null,
            featured: false,
            displayOrder: 1,
            publishedAt: null,
            seoTitle: null,
            seoDescription: null,
            technologies: [],
            media: [],
        },
    ], [
        {
            title: "Post",
            slug: "first-post",
            excerpt: "Excerpt",
            coverMediaId: null,
            publishedAt: "2026-12-02T00:00:00Z",
            readingTimeMinutes: 2,
            categories: [],
            tags: [],
        },
    ]);
    const urls = entries.map((e) => e.url);
    strict_1.default.equal(urls.includes("https://portfolio.example.com/"), true);
    strict_1.default.equal(urls.includes("https://portfolio.example.com/about"), true);
    strict_1.default.equal(urls.includes("https://portfolio.example.com/projects/demo-project"), true);
    strict_1.default.equal(urls.includes("https://portfolio.example.com/blog/first-post"), true);
    strict_1.default.equal(urls.filter((u) => u === "https://portfolio.example.com/projects/demo-project").length, 1);
    strict_1.default.equal(urls.some((u) => u.includes("/admin") || u.includes("/auth") || u.includes("/resume")), false);
});
(0, node_test_1.default)("structured data builders use only real fields", () => {
    const website = (0, structured_data_1.buildWebSiteJsonLd)("https://portfolio.example.com", "Alex", "Bio");
    strict_1.default.equal(website["@type"], "WebSite");
    const person = (0, structured_data_1.buildPersonJsonLd)({
        fullName: "Alex Mercer",
        headline: "Staff Engineer",
        shortBio: "Backend systems.",
        longBio: "Long bio",
        locationDisplay: "Remote",
        availabilityStatus: "AVAILABLE",
        availabilityMessage: null,
        publicEmail: "alex@example.com",
    }, [{ platform: "GitHub", label: "GitHub", url: "https://github.com/alex", displayOrder: 0 }], "https://portfolio.example.com");
    strict_1.default.equal(person["@type"], "Person");
    strict_1.default.deepEqual(person.sameAs, ["https://github.com/alex"]);
    const projectLd = (0, structured_data_1.buildProjectJsonLd)({
        title: "Queue",
        slug: "queue",
        summary: "Fast queue",
        problemStatement: null,
        solution: null,
        content: "Body",
        thumbnailMediaId: null,
        repositoryUrl: null,
        liveUrl: null,
        featured: true,
        displayOrder: 0,
        publishedAt: "2026-12-01T00:00:00Z",
        seoTitle: null,
        seoDescription: null,
        technologies: ["Java 23"],
        media: [],
    }, "https://portfolio.example.com", "Alex Mercer");
    strict_1.default.equal(projectLd["@type"], "CreativeWork");
    strict_1.default.equal(projectLd.keywords, "Java 23");
});
(0, node_test_1.default)("fetchAllPages collects multiple pages and handles empty results and backend failures", async () => {
    // Multiple pages
    const multi = await (0, sitemap_builder_1.fetchAllPages)(async (page, size) => ({
        content: page === 0 ? ["a", "b"] : page === 1 ? ["c"] : [],
        page,
        size,
        totalElements: 3,
        totalPages: 2,
    }), 2);
    strict_1.default.deepEqual(multi, ["a", "b", "c"]);
    // Empty results
    const empty = await (0, sitemap_builder_1.fetchAllPages)(async (page, size) => ({
        content: [],
        page,
        size,
        totalElements: 0,
        totalPages: 0,
    }));
    strict_1.default.deepEqual(empty, []);
    // Backend failure on page 1 preserves page 0 and terminates cleanly
    const partialOnFailure = await (0, sitemap_builder_1.fetchAllPages)(async (page, size) => {
        if (page === 1) {
            throw new Error("Backend unreachable");
        }
        return {
            content: ["first"],
            page,
            size,
            totalElements: 2,
            totalPages: 2,
        };
    }, 1);
    strict_1.default.deepEqual(partialOnFailure, ["first"]);
});
(0, node_test_1.default)("buildFaviconMetadata uses versioned custom favicon and falls back to default", () => {
    const fallback = (0, metadata_1.buildFaviconMetadata)(null, "http://localhost:8080/api/v1");
    strict_1.default.deepEqual(fallback, {
        icon: [{ url: "/default-favicon.svg", type: "image/svg+xml" }],
        shortcut: ["/default-favicon.svg"],
    });
    const customUrl = (0, metadata_1.buildFaviconUrl)({
        faviconMediaId: "abc-123",
        faviconUrl: "/api/v1/public/media/abc-123",
        faviconMimeType: "image/png",
        faviconVersion: 4,
    }, "http://localhost:8080/api/v1");
    strict_1.default.equal(customUrl, "http://localhost:8080/api/v1/public/media/abc-123?v=4");
    const customMeta = (0, metadata_1.buildFaviconMetadata)({
        faviconMediaId: "abc-123",
        faviconUrl: "/api/v1/public/media/abc-123",
        faviconMimeType: "image/png",
        faviconVersion: 4,
    }, "http://localhost:8080/api/v1");
    strict_1.default.deepEqual(customMeta, {
        icon: [
            {
                url: "http://localhost:8080/api/v1/public/media/abc-123?v=4",
                type: "image/png",
            },
        ],
        shortcut: ["http://localhost:8080/api/v1/public/media/abc-123?v=4"],
    });
});
