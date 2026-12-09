import type { Metadata } from "next";
import Link from "next/link";
import { Suspense } from "react";
import { OptimizedImage } from "@/components/OptimizedImage";
import { buildPublicMediaUrl, getPublicBlogPosts } from "@/lib/api/public-client";
import { publicEnv } from "@/lib/env";
import { buildPageMetadata } from "@/lib/seo/metadata";

export const metadata: Metadata = buildPageMetadata({
  siteUrl: publicEnv.siteUrl,
  siteName: publicEnv.appName,
  path: "/blog",
  title: "Blog",
  description: "Technical articles on software architecture, backend systems, and web engineering.",
  type: "website",
});

async function BlogListContent() {
  const postsPage = await getPublicBlogPosts(0, 50);

  if (postsPage.content.length === 0) {
    return (
      <p className="text-sm text-neutral-600 dark:text-neutral-400">
        No published articles are available yet.
      </p>
    );
  }

  return (
    <ul className="space-y-6">
      {postsPage.content.map((post, index) => (
        <li
          key={post.slug}
          className="rounded-lg border border-neutral-200 p-5 dark:border-neutral-800"
        >
          <article className="space-y-3">
            <OptimizedImage
              src={buildPublicMediaUrl(post.coverMediaId)}
              alt={`${post.title} cover`}
              priority={index === 0}
              sizes="(max-width: 768px) 100vw, 768px"
            />
            <h2 className="text-xl font-semibold text-neutral-900 dark:text-neutral-50">
              <Link
                href={`/blog/${encodeURIComponent(post.slug)}`}
                className="hover:underline"
              >
                {post.title}
              </Link>
            </h2>
            <p className="text-xs text-neutral-500">
              {post.readingTimeMinutes} min read
              {post.publishedAt ? ` · ${post.publishedAt.slice(0, 10)}` : ""}
            </p>
            <p className="text-sm leading-relaxed text-neutral-600 dark:text-neutral-400">
              {post.excerpt}
            </p>
          </article>
        </li>
      ))}
    </ul>
  );
}

export default function BlogPage() {
  return (
    <main className="mx-auto flex w-full max-w-4xl flex-1 flex-col gap-8 px-6 py-16">
      <header className="space-y-2">
        <h1 className="text-3xl font-semibold tracking-tight text-neutral-900 dark:text-neutral-50">
          Blog
        </h1>
        <p className="text-base text-neutral-600 dark:text-neutral-400">
          Engineering notes, architecture deep dives, and technical articles.
        </p>
      </header>
      <Suspense fallback={<p className="text-sm text-neutral-500">Loading articles…</p>}>
        <BlogListContent />
      </Suspense>
    </main>
  );
}
