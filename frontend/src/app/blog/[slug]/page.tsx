import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import { JsonLd } from "@/components/JsonLd";
import { OptimizedImage } from "@/components/OptimizedImage";
import {
  buildPublicMediaUrl,
  getPublicBlogPostBySlug,
  getPublicProfile,
} from "@/lib/api/public-client";
import { publicEnv } from "@/lib/env";
import { buildBlogPostMetadata, buildPageMetadata } from "@/lib/seo/metadata";
import { buildBlogPostJsonLd } from "@/lib/seo/structured-data";

interface BlogPostDetailProps {
  params: Promise<{ slug: string }>;
}

export async function generateMetadata({
  params,
}: BlogPostDetailProps): Promise<Metadata> {
  const { slug } = await params;
  const post = await getPublicBlogPostBySlug(slug);
  if (!post) {
    return buildPageMetadata({
      siteUrl: publicEnv.siteUrl,
      siteName: publicEnv.appName,
      path: `/blog/${encodeURIComponent(slug)}`,
      title: "Article Not Found",
      description: "The requested article is unavailable.",
    });
  }
  return buildBlogPostMetadata(
    post,
    publicEnv.siteUrl,
    publicEnv.appName,
    buildPublicMediaUrl(post.coverMediaId),
  );
}

async function BlogPostDetailContent({
  params,
}: {
  params: Promise<{ slug: string }>;
}) {
  const { slug } = await params;
  const [post, profile] = await Promise.all([
    getPublicBlogPostBySlug(slug),
    getPublicProfile(),
  ]);

  if (!post) {
    notFound();
  }

  return (
    <>
      <JsonLd data={buildBlogPostJsonLd(post, publicEnv.siteUrl, profile?.fullName)} />

      <article className="space-y-8">
        <header className="space-y-3">
          <h1 className="text-3xl font-semibold tracking-tight text-neutral-900 dark:text-neutral-50">
            {post.title}
          </h1>
          <p className="text-xs text-neutral-500">
            {post.readingTimeMinutes} min read
            {post.publishedAt ? ` · ${post.publishedAt.slice(0, 10)}` : ""}
          </p>
          <p className="text-base leading-relaxed text-neutral-600 dark:text-neutral-400">
            {post.excerpt}
          </p>
        </header>

        <OptimizedImage
          src={buildPublicMediaUrl(post.coverMediaId)}
          alt={`${post.title} cover`}
          priority
          sizes="(max-width: 768px) 100vw, 768px"
        />

        <div
          className="prose prose-neutral max-w-none dark:prose-invert"
          dangerouslySetInnerHTML={{ __html: post.renderedHtml }}
        />
      </article>
    </>
  );
}

export default function BlogPostDetailPage({ params }: BlogPostDetailProps) {
  return (
    <main className="mx-auto flex w-full max-w-3xl flex-1 flex-col px-6 py-16">
      <Suspense fallback={<p className="text-sm text-neutral-500">Loading article…</p>}>
        <BlogPostDetailContent params={params} />
      </Suspense>
    </main>
  );
}
