import type { Metadata } from "next";
import { Suspense } from "react";
import { BlogBrowser } from "@/components/public/BlogBrowser";
import { Badge } from "@/components/ui/Badge";
import { Skeleton } from "@/components/ui/Feedback";
import {
  getPublicBlogCategories,
  getPublicBlogPosts,
  getPublicBlogTags,
  getPublicProfile,
} from "@/lib/api/public-client";
import { publicEnv } from "@/lib/env";
import { buildPageMetadata } from "@/lib/seo/metadata";

export async function generateMetadata(): Promise<Metadata> {
  const profile = await getPublicProfile();
  return buildPageMetadata({
    siteUrl: publicEnv.siteUrl,
    siteName: profile?.fullName ?? publicEnv.appName,
    path: "/blog",
    title: "Blog",
    description:
      "Technical writing on backend architecture, distributed systems, and modern web engineering.",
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
      <div className="max-w-2xl space-y-3">
        <Badge variant="cyan">Engineering Journal</Badge>
        <h1 className="text-4xl font-extrabold tracking-tight text-[var(--text-primary)]">
          Technical Articles
        </h1>
        <p className="text-base text-[var(--text-secondary)]">
          Deep dives into Java, Spring Boot, PostgreSQL, Next.js, and software architecture.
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
