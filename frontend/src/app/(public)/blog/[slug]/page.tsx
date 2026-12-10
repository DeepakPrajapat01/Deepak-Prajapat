import { ArrowLeft, ArrowUpRight, Calendar, Clock } from "lucide-react";
import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import { JsonLd } from "@/components/JsonLd";
import { OptimizedImage } from "@/components/OptimizedImage";
import { Skeleton } from "@/components/ui/Feedback";
import {
  buildPublicMediaUrl,
  getPublicBlogPostBySlug,
  getPublicBranding,
  getPublicProfile,
} from "@/lib/api/public-client";
import { publicEnv } from "@/lib/env";
import { formatDate } from "@/lib/format";
import { buildBlogPostMetadata, buildFaviconMetadata, buildPageMetadata } from "@/lib/seo/metadata";
import { buildBlogPostJsonLd } from "@/lib/seo/structured-data";

export async function generateMetadata({
  params,
}: {
  params: Promise<{ slug: string }>;
}): Promise<Metadata> {
  const { slug } = await params;
  const [post, profile, branding] = await Promise.all([
    getPublicBlogPostBySlug(slug),
    getPublicProfile(),
    getPublicBranding(),
  ]);
  const siteName = profile?.fullName ?? publicEnv.appName;
  const icons = buildFaviconMetadata(branding, publicEnv.apiBaseUrl);
  if (!post) {
    return buildPageMetadata({
      siteUrl: publicEnv.siteUrl,
      siteName,
      path: `/blog/${slug}`,
      title: "Article Not Found",
      description: "The requested article could not be found.",
      icons,
    });
  }
  return buildBlogPostMetadata(post, publicEnv.siteUrl, siteName, undefined, icons);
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

  const coverUrl = buildPublicMediaUrl(post.coverMediaId);
  const postJsonLd = buildBlogPostJsonLd(
    post,
    publicEnv.siteUrl,
    profile?.fullName ?? publicEnv.appName,
  );

  return (
    <>
      <JsonLd data={postJsonLd} />
      <article className="mx-auto max-w-3xl space-y-8 px-4 py-12 sm:px-6 sm:py-16 lg:px-8">
        <div>
          <Link
            href="/blog"
            className="inline-flex items-center gap-1.5 text-sm font-medium text-[var(--text-secondary)] transition-colors hover:text-[var(--accent-primary)]"
          >
            <ArrowLeft className="h-4 w-4" aria-hidden="true" />
            Back to all articles
          </Link>
        </div>

        <header className="space-y-4 border-b border-[var(--border-color)] pb-8">
          <div className="flex flex-wrap items-center gap-3 font-mono text-xs text-[var(--text-secondary)] tabular-nums">
            {post.categories.map((cat) => (
              <span
                key={cat.slug}
                className="rounded-md border border-[var(--border-color)] bg-[var(--bg-card)] px-2 py-0.5 text-[var(--accent-primary)]"
              >
                {cat.name}
              </span>
            ))}
            {post.publishedAt ? (
              <span className="inline-flex items-center gap-1.5">
                <Calendar className="h-3.5 w-3.5" aria-hidden="true" />
                {formatDate(post.publishedAt)}
              </span>
            ) : null}
            <span className="inline-flex items-center gap-1.5">
              <Clock className="h-3.5 w-3.5" aria-hidden="true" />
              {post.readingTimeMinutes} min read
            </span>
          </div>

          <h1 className="text-3xl font-bold tracking-tight text-[var(--text-primary)] sm:text-4xl lg:text-[2.5rem] lg:leading-[1.15]">
            {post.title}
          </h1>

          <p className="text-base leading-relaxed text-[var(--text-secondary)] sm:text-lg">
            {post.excerpt}
          </p>

          {post.tags.length > 0 ? (
            <div className="flex flex-wrap gap-2 pt-1">
              {post.tags.map((tag) => (
                <span
                  key={tag.slug}
                  className="font-mono text-xs text-[var(--text-secondary)]"
                >
                  #{tag.name}
                </span>
              ))}
            </div>
          ) : null}
        </header>

        {coverUrl ? (
          <div className="overflow-hidden rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)]">
            <OptimizedImage
              src={coverUrl}
              alt={post.title}
              priority
              className="aspect-video w-full object-cover"
            />
          </div>
        ) : null}

        {/* Server-sanitized HTML rendered safely via backend allowlist */}
        <div
          className="article-prose"
          dangerouslySetInnerHTML={{ __html: post.renderedHtml }}
        />

        <footer className="flex flex-col justify-between gap-4 border-t border-[var(--border-color)] pt-8 sm:flex-row sm:items-center">
          <Link
            href="/blog"
            className="inline-flex items-center gap-1.5 text-sm font-medium text-[var(--text-secondary)] transition-colors hover:text-[var(--text-primary)]"
          >
            <ArrowLeft className="h-4 w-4" aria-hidden="true" />
            All articles
          </Link>
          <Link
            href="/contact"
            className="inline-flex items-center gap-1.5 text-sm font-medium text-[var(--accent-primary)] hover:underline"
          >
            Have thoughts on this article? Contact me
            <ArrowUpRight className="h-4 w-4" aria-hidden="true" />
          </Link>
        </footer>
      </article>
    </>
  );
}

export default function BlogPostDetailPage({
  params,
}: {
  params: Promise<{ slug: string }>;
}) {
  return (
    <Suspense
      fallback={
        <div className="mx-auto max-w-3xl space-y-6 px-4 py-16 sm:px-6 lg:px-8">
          <Skeleton className="h-12 w-3/4" />
          <Skeleton className="h-64 w-full" />
        </div>
      }
    >
      <BlogPostDetailContent params={params} />
    </Suspense>
  );
}
