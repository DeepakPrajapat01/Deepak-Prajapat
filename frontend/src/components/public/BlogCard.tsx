import { ArrowUpRight, BookOpen, Calendar, Clock } from "lucide-react";
import Link from "next/link";
import { OptimizedImage } from "@/components/OptimizedImage";
import { Badge } from "@/components/ui/Badge";
import { HoverCard } from "@/components/ui/Motion";
import { buildPublicMediaUrl } from "@/lib/api/media-urls";
import { formatDate } from "@/lib/format";
import type { PublicBlogPostSummary } from "@/types";

export function BlogCard({ post }: { post: PublicBlogPostSummary }) {
  const coverUrl = buildPublicMediaUrl(post.coverMediaId);

  return (
    <HoverCard className="h-full">
      <article className="group flex h-full flex-col overflow-hidden rounded-2xl border border-[var(--border-color)] bg-[var(--bg-card)] shadow-xs transition-all duration-200 hover:border-[#635BFF]/40 hover:shadow-lg hover:shadow-[#635BFF]/5">
        <Link
          href={`/blog/${post.slug}`}
          className="relative block aspect-[16/9] overflow-hidden bg-[var(--bg-muted)]"
        >
          {coverUrl ? (
            <OptimizedImage
              src={coverUrl}
              alt={post.title}
              className="h-full w-full object-cover transition-transform duration-300 group-hover:scale-[1.03]"
            />
          ) : (
            <div className="flex h-full w-full items-center justify-center bg-gradient-to-br from-[#22C7D6]/15 via-[#635BFF]/10 to-transparent">
              <BookOpen
                className="h-9 w-9 text-[#635BFF]/60 transition-transform duration-300 group-hover:scale-110"
                aria-hidden="true"
              />
            </div>
          )}
        </Link>

        <div className="flex flex-1 flex-col p-6">
          <div className="flex flex-wrap items-center gap-2 text-xs text-[var(--text-secondary)]">
            {post.categories.slice(0, 2).map((cat) => (
              <Badge key={cat.slug} variant="cyan">
                {cat.name}
              </Badge>
            ))}
            {post.publishedAt ? (
              <span className="inline-flex items-center gap-1">
                <Calendar className="h-3.5 w-3.5" aria-hidden="true" />
                {formatDate(post.publishedAt)}
              </span>
            ) : null}
            <span className="inline-flex items-center gap-1">
              <Clock className="h-3.5 w-3.5" aria-hidden="true" />
              {post.readingTimeMinutes} min read
            </span>
          </div>

          <Link href={`/blog/${post.slug}`} className="mt-3 block flex-1">
            <h3 className="text-lg font-bold tracking-tight text-[var(--text-primary)] transition-colors group-hover:text-[#635BFF]">
              {post.title}
            </h3>
            <p className="mt-2 line-clamp-3 text-sm leading-relaxed text-[var(--text-secondary)]">
              {post.excerpt}
            </p>
          </Link>

          <div className="mt-5 flex items-center justify-between gap-3 border-t border-[var(--border-color)] pt-4">
            <div className="flex flex-wrap gap-1.5">
              {post.tags.slice(0, 3).map((tag) => (
                <span
                  key={tag.slug}
                  className="text-xs font-medium text-[var(--text-secondary)]"
                >
                  #{tag.name}
                </span>
              ))}
            </div>
            <Link
              href={`/blog/${post.slug}`}
              className="inline-flex shrink-0 items-center gap-1 text-xs font-semibold text-[#635BFF] dark:text-[#9D97FF]"
            >
              Read article
              <ArrowUpRight className="h-3.5 w-3.5" aria-hidden="true" />
            </Link>
          </div>
        </div>
      </article>
    </HoverCard>
  );
}
