"use client";

import { Search } from "lucide-react";
import { useMemo, useState } from "react";
import { EmptyState } from "@/components/ui/Feedback";
import type { PublicBlogCategory, PublicBlogPostSummary, PublicBlogTag } from "@/types";
import { BlogCard } from "./BlogCard";

export function BlogBrowser({
  posts,
  categories,
  tags,
}: {
  posts: PublicBlogPostSummary[];
  categories: PublicBlogCategory[];
  tags: PublicBlogTag[];
}) {
  const [query, setQuery] = useState("");
  const [selectedCategory, setSelectedCategory] = useState<string>("ALL");
  const [selectedTag, setSelectedTag] = useState<string>("ALL");

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return posts.filter((post) => {
      if (
        selectedCategory !== "ALL" &&
        !post.categories.some((c) => c.slug === selectedCategory)
      ) {
        return false;
      }
      if (selectedTag !== "ALL" && !post.tags.some((t) => t.slug === selectedTag)) {
        return false;
      }
      if (!q) return true;
      return (
        post.title.toLowerCase().includes(q) ||
        post.excerpt.toLowerCase().includes(q) ||
        post.tags.some((t) => t.name.toLowerCase().includes(q))
      );
    });
  }, [posts, query, selectedCategory, selectedTag]);

  if (posts.length === 0) {
    return (
      <EmptyState
        title="No articles published yet"
        description="Technical articles and architecture notes will appear here once published."
      />
    );
  }

  return (
    <div className="space-y-8">
      <div className="space-y-3.5 rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)] p-3.5">
        <div className="flex flex-col gap-3 sm:flex-row sm:items-center">
          <div className="relative flex-1">
            <Search
              className="pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 text-[var(--text-secondary)]"
              aria-hidden="true"
            />
            <input
              type="search"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search articles by title, summary, or tag..."
              aria-label="Search blog posts"
              className="w-full rounded-lg border border-[var(--border-color)] bg-[var(--bg-primary)] py-2 pr-4 pl-10 text-sm text-[var(--text-primary)] placeholder:text-[var(--text-secondary)]/70 focus:border-[var(--accent-primary)] focus:outline-none"
            />
          </div>

          {tags.length > 0 ? (
            <select
              aria-label="Filter by tag"
              value={selectedTag}
              onChange={(e) => setSelectedTag(e.target.value)}
              className="rounded-lg border border-[var(--border-color)] bg-[var(--bg-primary)] px-3 py-2 text-sm text-[var(--text-primary)] focus:border-[var(--accent-primary)] focus:outline-none"
            >
              <option value="ALL">All Tags</option>
              {tags.map((tag) => (
                <option key={tag.slug} value={tag.slug}>
                  #{tag.name}
                </option>
              ))}
            </select>
          ) : null}
        </div>

        {categories.length > 0 ? (
          <div className="flex flex-wrap gap-1.5">
            <button
              type="button"
              onClick={() => setSelectedCategory("ALL")}
              className={`rounded-md px-2.5 py-1 text-xs font-medium transition-colors ${
                selectedCategory === "ALL"
                  ? "bg-[var(--accent-primary)] text-white"
                  : "border border-[var(--border-color)] bg-[var(--bg-primary)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]"
              }`}
            >
              All Topics
            </button>
            {categories.map((cat) => (
              <button
                key={cat.slug}
                type="button"
                onClick={() => setSelectedCategory(cat.slug)}
                className={`rounded-md px-2.5 py-1 text-xs font-medium transition-colors ${
                  selectedCategory === cat.slug
                    ? "bg-[var(--accent-primary)] text-white"
                    : "border border-[var(--border-color)] bg-[var(--bg-primary)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]"
                }`}
              >
                {cat.name}
              </button>
            ))}
          </div>
        ) : null}
      </div>

      {filtered.length === 0 ? (
        <EmptyState
          title="No matching articles"
          description="Try clearing your search or selecting another topic."
        />
      ) : (
        <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-3">
          {filtered.map((post) => (
            <BlogCard key={post.slug} post={post} />
          ))}
        </div>
      )}
    </div>
  );
}
