import { ArrowUpRight, BookOpen } from "lucide-react";
import Link from "next/link";
import { OptimizedImage } from "@/components/OptimizedImage";
import { HoverCard } from "@/components/ui/Motion";
import { buildPublicMediaUrl } from "@/lib/api/media-urls";
import { formatDate } from "@/lib/format";
import type { PublicBlogPostSummary } from "@/types";

export function BlogCard({
  post,
  variant = "card",
}: {
  post: PublicBlogPostSummary;
  variant?: "card" | "row";
}) {
  const coverUrl = buildPublicMediaUrl(post.coverMediaId);

  if (variant === "row") {
    return (
      <article className="group border-b border-[var(--border-color)] py-5 first:pt-0 last:border-b-0 last:pb-0">
        <Link
          href={`/blog/${post.slug}`}
          className="grid gap-3 transition-colors md:grid-cols-12 md:items-baseline md:gap-6"
        >
          <div className="flex flex-wrap items-center gap-x-3 gap-y-1 font-mono text-xs text-[var(--text-secondary)] tabular-nums md:col-span-3">
            {post.publishedAt ? <span>{formatDate(post.publishedAt)}</span> : null}
            <span>·</span>
            <span>{post.readingTimeMinutes} min read</span>
          </div>

          <div className="md:col-span-9">
            <div className="flex items-start justify-between gap-4">
              <h3 className="text-base font-semibold tracking-tight text-[var(--text-primary)] transition-colors group-hover:text-[var(--accent-primary)] sm:text-lg">
                {post.title}
              </h3>
              <ArrowUpRight
                className="mt-1 h-4 w-4 shrink-0 text-[var(--text-secondary)] transition-transform duration-150 group-hover:translate-x-0.5 group-hover:-translate-y-0.5 group-hover:text-[var(--accent-primary)]"
                aria-hidden="true"
              />
            </div>

            <p className="mt-1.5 line-clamp-2 max-w-2xl text-sm leading-relaxed text-[var(--text-secondary)]">
              {post.excerpt}
            </p>

            {post.categories.length > 0 || post.tags.length > 0 ? (
              <div className="mt-2.5 flex flex-wrap items-center gap-2">
                {post.categories.slice(0, 2).map((cat) => (
                  <span
                    key={cat.slug}
                    className="rounded-md border border-[var(--border-color)] bg-[var(--bg-muted)] px-2 py-0.5 font-mono text-[11px] text-[var(--text-secondary)]"
                  >
                    {cat.name}
                  </span>
                ))}
                {post.tags.slice(0, 3).map((tag) => (
                  <span
                    key={tag.slug}
                    className="font-mono text-[11px] text-[var(--text-secondary)]/80"
                  >
                    #{tag.name}
                  </span>
                ))}
              </div>
            ) : null}
          </div>
        </Link>
      </article>
    );
  }

  return (
    <HoverCard className="h-full">
      <article className="group flex h-full flex-col overflow-hidden rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)] transition-colors duration-200 hover:border-[var(--accent-primary)]/40">
        {coverUrl ? (
          <Link
            href={`/blog/${post.slug}`}
            className="relative block aspect-[16/9] overflow-hidden border-b border-[var(--border-color)] bg-[var(--bg-muted)]"
          >
            <OptimizedImage
              src={coverUrl}
              alt={post.title}
              className="h-full w-full object-cover transition-transform duration-500 ease-out group-hover:scale-[1.03]"
            />
          </Link>
        ) : (
          <Link
            href={`/blog/${post.slug}`}
            className="flex aspect-[16/9] items-center justify-center border-b border-[var(--border-color)] bg-[var(--bg-muted)]"
          >
            <div className="flex h-10 w-10 items-center justify-center rounded-lg border border-[var(--border-color)] bg-[var(--bg-card)] text-[var(--text-secondary)]">
              <BookOpen className="h-4 w-4" aria-hidden="true" />
            </div>
          </Link>
        )}

        <div className="flex flex-1 flex-col p-5 sm:p-6">
          <div className="flex flex-wrap items-center gap-2 font-mono text-[11px] text-[var(--text-secondary)] tabular-nums">
            {post.publishedAt ? <span>{formatDate(post.publishedAt)}</span> : null}
            {post.publishedAt ? <span>·</span> : null}
            <span>{post.readingTimeMinutes} min read</span>
          </div>

          <Link href={`/blog/${post.slug}`} className="mt-2.5 block flex-1">
            <h3 className="text-base font-semibold tracking-tight text-[var(--text-primary)] transition-colors group-hover:text-[var(--accent-primary)] sm:text-lg">
              {post.title}
            </h3>
            <p className="mt-2 line-clamp-3 text-sm leading-relaxed text-[var(--text-secondary)]">
              {post.excerpt}
            </p>
          </Link>

          <div className="mt-5 flex items-center justify-between gap-3 border-t border-[var(--border-color)] pt-4">
            <div className="flex flex-wrap gap-1.5">
              {post.categories.slice(0, 2).map((cat) => (
                <span
                  key={cat.slug}
                  className="rounded-md border border-[var(--border-color)] bg-[var(--bg-primary)] px-2 py-0.5 font-mono text-[11px] text-[var(--text-secondary)]"
                >
                  {cat.name}
                </span>
              ))}
            </div>
            <Link
              href={`/blog/${post.slug}`}
              className="group/link inline-flex shrink-0 items-center gap-1 text-xs font-semibold text-[var(--text-primary)] transition-colors hover:text-[var(--accent-primary)]"
            >
              Read
              <ArrowUpRight
                className="h-3.5 w-3.5 transition-transform duration-150 group-hover/link:translate-x-0.5 group-hover/link:-translate-y-0.5"
                aria-hidden="true"
              />
            </Link>
          </div>
        </div>
      </article>
    </HoverCard>
  );
}
