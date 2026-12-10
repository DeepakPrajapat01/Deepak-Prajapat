import type { Metadata } from "next";
import { Suspense } from "react";
import { BlogBrowser } from "@/components/public/BlogBrowser";
import { Skeleton } from "@/components/ui/Feedback";
import {
  getPublicBlogCategories,
  getPublicBlogPosts,
  getPublicBlogTags,
  getPublicBranding,
  getPublicProfile,
} from "@/lib/api/public-client";
import { publicEnv } from "@/lib/env";
import { buildFaviconMetadata, buildPageMetadata } from "@/lib/seo/metadata";

export async function generateMetadata(): Promise<Metadata> {
  const [profile, branding] = await Promise.all([
    getPublicProfile(),
    getPublicBranding(),
  ]);
  return buildPageMetadata({
    siteUrl: publicEnv.siteUrl,
    siteName: profile?.fullName ?? publicEnv.appName,
    path: "/blog",
    title: "Blog",
    description:
      "Technical writing on backend architecture, distributed systems, and modern web engineering.",
    icons: buildFaviconMetadata(branding, publicEnv.apiBaseUrl),
  });
}

async function BlogListContent() {
  const [postsPage, categories, tags] = await Promise.all([
    getPublicBlogPosts(0, 50),
    getPublicBlogCategories(),
    getPublicBlogTags(),
  ]);

  return (
    <div className="mx-auto max-w-6xl space-y-10 px-4 py-12 sm:px-6 sm:py-16 lg:px-8">
      <div className="max-w-2xl space-y-2.5">
        <p className="font-mono text-xs font-medium tracking-wider text-[var(--accent-primary)] uppercase">
          Writing
        </p>
        <h1 className="text-3xl font-bold tracking-tight text-[var(--text-primary)] sm:text-4xl">
          Technical Articles
        </h1>
        <p className="text-base text-[var(--text-secondary)]">
          Engineering notes on backend architecture, distributed systems, and web applications.
        </p>
      </div>

      <BlogBrowser
        posts={postsPage.content}
        categories={categories}
        tags={tags}
      />
    </div>
  );
}

export default function BlogPage() {
  return (
    <Suspense
      fallback={
        <div className="mx-auto max-w-6xl space-y-6 px-4 py-16 sm:px-6 lg:px-8">
          <Skeleton className="h-16 w-1/3" />
          <div className="grid gap-6 md:grid-cols-3">
            <Skeleton className="h-72" />
            <Skeleton className="h-72" />
            <Skeleton className="h-72" />
          </div>
        </div>
      }
    >
      <BlogListContent />
    </Suspense>
  );
}
