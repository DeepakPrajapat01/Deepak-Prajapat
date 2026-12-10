import test from "node:test";
import assert from "node:assert/strict";
import {
  buildBlogPostMetadata,
  buildCanonicalUrl,
  buildFaviconMetadata,
  buildFaviconUrl,
  buildPageMetadata,
  buildProjectMetadata,
} from "../src/lib/seo/metadata";
import { buildSitemapEntries, fetchAllPages } from "../src/lib/seo/sitemap-builder";
import {
  buildPersonJsonLd,
  buildProjectJsonLd,
  buildWebSiteJsonLd,
  serializeJsonLd,
} from "../src/lib/seo/structured-data";

test("buildCanonicalUrl normalizes slashes", () => {
  assert.equal(buildCanonicalUrl("https://portfolio.example.com/", "/"), "https://portfolio.example.com/");
  assert.equal(
    buildCanonicalUrl("https://portfolio.example.com/", "projects/demo"),
    "https://portfolio.example.com/projects/demo",
  );
});

test("buildPageMetadata populates canonical, OpenGraph, and Twitter cards", () => {
  const meta = buildPageMetadata({
    siteUrl: "https://portfolio.example.com",
    siteName: "Alex Portfolio",
    path: "/about",
    title: "About Alex",
    description: "Backend architect.",
  });
  assert.equal(meta.title, "About Alex");
  assert.equal(meta.description, "Backend architect.");
  assert.equal(meta.alternates?.canonical, "https://portfolio.example.com/about");
  assert.equal(meta.openGraph?.url, "https://portfolio.example.com/about");
});

test("buildProjectMetadata uses SEO overrides and falls back to summary", () => {
  const meta = buildProjectMetadata(
    {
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
    },
    "https://portfolio.example.com",
    "Alex Portfolio",
  );
  assert.equal(meta.title, "Custom SEO Title");
  assert.equal(meta.description, "Fallback summary");
});

test("buildBlogPostMetadata respects canonicalUrl override", () => {
  const meta = buildBlogPostMetadata(
    {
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
    },
    "https://portfolio.example.com",
    "Alex Portfolio",
  );
  assert.equal(meta.title, "Flyway Guide");
  assert.equal(meta.description, "Custom blog SEO");
  assert.equal(meta.alternates?.canonical, "https://external.example.com/flyway");
});

test("serializeJsonLd escapes closing script tags and HTML characters", () => {
  const serialized = serializeJsonLd({
    name: "</script><script>alert(1)</script>&test",
  });
  assert.equal(serialized.includes("</script>"), false);
  assert.equal(serialized.includes("\\u003c/script\\u003e"), true);
  assert.equal(serialized.includes("\\u0026test"), true);
});

test("buildSitemapEntries includes canonical public URLs, deduplicates, and excludes admin/auth", () => {
  const entries = buildSitemapEntries(
    "https://portfolio.example.com",
    [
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
    ],
    [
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
    ],
  );

  const urls = entries.map((e) => e.url);
  assert.equal(urls.includes("https://portfolio.example.com/"), true);
  assert.equal(urls.includes("https://portfolio.example.com/about"), true);
  assert.equal(urls.includes("https://portfolio.example.com/projects/demo-project"), true);
  assert.equal(urls.includes("https://portfolio.example.com/blog/first-post"), true);
  assert.equal(urls.filter((u) => u === "https://portfolio.example.com/projects/demo-project").length, 1);
  assert.equal(urls.some((u) => u.includes("/admin") || u.includes("/auth") || u.includes("/resume")), false);
});

test("structured data builders use only real fields", () => {
  const website = buildWebSiteJsonLd("https://portfolio.example.com", "Alex", "Bio");
  assert.equal(website["@type"], "WebSite");

  const person = buildPersonJsonLd(
    {
      fullName: "Alex Mercer",
      headline: "Staff Engineer",
      shortBio: "Backend systems.",
      longBio: "Long bio",
      locationDisplay: "Remote",
      availabilityStatus: "AVAILABLE",
      availabilityMessage: null,
      publicEmail: "alex@example.com",
    },
    [{ platform: "GitHub", label: "GitHub", url: "https://github.com/alex", displayOrder: 0 }],
    "https://portfolio.example.com",
  );
  assert.equal(person["@type"], "Person");
  assert.deepEqual(person.sameAs, ["https://github.com/alex"]);

  const projectLd = buildProjectJsonLd(
    {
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
    },
    "https://portfolio.example.com",
    "Alex Mercer",
  );
  assert.equal(projectLd["@type"], "CreativeWork");
  assert.equal(projectLd.keywords, "Java 23");
});

test("fetchAllPages collects multiple pages and handles empty results and backend failures", async () => {
  // Multiple pages
  const multi = await fetchAllPages(async (page, size) => ({
    content: page === 0 ? ["a", "b"] : page === 1 ? ["c"] : [],
    page,
    size,
    totalElements: 3,
    totalPages: 2,
  }), 2);
  assert.deepEqual(multi, ["a", "b", "c"]);

  // Empty results
  const empty = await fetchAllPages(async (page, size) => ({
    content: [],
    page,
    size,
    totalElements: 0,
    totalPages: 0,
  }));
  assert.deepEqual(empty, []);

  // Backend failure on page 1 preserves page 0 and terminates cleanly
  const partialOnFailure = await fetchAllPages(async (page, size) => {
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
  assert.deepEqual(partialOnFailure, ["first"]);
});

test("buildFaviconMetadata uses versioned custom favicon and falls back to default", () => {
  const fallback = buildFaviconMetadata(null, "http://localhost:8080/api/v1");
  assert.deepEqual(fallback, {
    icon: [{ url: "/default-favicon.svg", type: "image/svg+xml" }],
    shortcut: ["/default-favicon.svg"],
  });

  const customUrl = buildFaviconUrl(
    {
      faviconMediaId: "abc-123",
      faviconUrl: "/api/v1/public/media/abc-123",
      faviconMimeType: "image/png",
      faviconVersion: 4,
    },
    "http://localhost:8080/api/v1",
  );
  assert.equal(customUrl, "http://localhost:8080/api/v1/public/media/abc-123?v=4");

  const customMeta = buildFaviconMetadata(
    {
      faviconMediaId: "abc-123",
      faviconUrl: "/api/v1/public/media/abc-123",
      faviconMimeType: "image/png",
      faviconVersion: 4,
    },
    "http://localhost:8080/api/v1",
  );
  assert.deepEqual(customMeta, {
    icon: [
      {
        url: "http://localhost:8080/api/v1/public/media/abc-123?v=4",
        type: "image/png",
      },
    ],
    shortcut: ["http://localhost:8080/api/v1/public/media/abc-123?v=4"],
  });
});
