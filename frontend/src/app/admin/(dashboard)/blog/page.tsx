"use client";

import {
  Archive,
  Eye,
  FileText,
  Globe,
  Image as ImageIcon,
  Pencil,
  Plus,
  Search,
  Tag,
  Trash2,
} from "lucide-react";
import { useCallback, useEffect, useState } from "react";
import { MediaPickerModal } from "@/components/admin/MediaPickerModal";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card, CardContent } from "@/components/ui/Card";
import { Dialog } from "@/components/ui/Dialog";
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/Feedback";
import { Input, Textarea } from "@/components/ui/FormFields";
import { useToast } from "@/components/ui/ToastProvider";
import {
  archiveAdminBlogPost,
  createAdminBlogCategory,
  createAdminBlogPost,
  createAdminBlogTag,
  deleteAdminBlogCategory,
  deleteAdminBlogPost,
  deleteAdminBlogTag,
  listAdminBlogCategories,
  listAdminBlogPosts,
  listAdminBlogTags,
  publishAdminBlogPost,
  unpublishAdminBlogPost,
  updateAdminBlogPost,
} from "@/lib/api/admin-client";
import { ApiError } from "@/lib/api/http-client";
import { formatDate, slugify } from "@/lib/format";
import type {
  AdminBlogCategoryResponse,
  AdminBlogPostResponse,
  AdminBlogTagResponse,
  BlogStatus,
} from "@/types";

function escapeHtml(text: string): string {
  return text
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;");
}

function renderSimpleMarkdownPreview(markdown: string): string {
  const escaped = escapeHtml(markdown);
  return escaped
    .replace(/^### (.*$)/gim, "<h3>$1</h3>")
    .replace(/^## (.*$)/gim, "<h2>$1</h2>")
    .replace(/^# (.*$)/gim, "<h1>$1</h1>")
    .replace(/\*\*(.*?)\*\*/g, "<strong>$1</strong>")
    .replace(/\*(.*?)\*/g, "<em>$1</em>")
    .replace(/`([^`]+)`/g, "<code>$1</code>")
    .replace(/\n\n/g, "</p><p>")
    .replace(/\n/g, "<br/>");
}

export default function AdminBlogPage() {
  const { toast } = useToast();
  const [posts, setPosts] = useState<AdminBlogPostResponse[]>([]);
  const [categories, setCategories] = useState<AdminBlogCategoryResponse[]>([]);
  const [tags, setTags] = useState<AdminBlogTagResponse[]>([]);
  const [statusFilter, setStatusFilter] = useState<BlogStatus | "ALL">("ALL");
  const [search, setSearch] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Post Editor Dialog
  const [dialogOpen, setDialogOpen] = useState(false);
  const [mediaPickerOpen, setMediaPickerOpen] = useState(false);
  const [editing, setEditing] = useState<AdminBlogPostResponse | null>(null);
  const [editorTab, setEditorTab] = useState<"write" | "preview">("write");

  const [title, setTitle] = useState("");
  const [slug, setSlug] = useState("");
  const [excerpt, setExcerpt] = useState("");
  const [body, setBody] = useState("");
  const [coverMediaId, setCoverMediaId] = useState<string | null>(null);
  const [seoTitle, setSeoTitle] = useState("");
  const [seoDescription, setSeoDescription] = useState("");
  const [canonicalUrl, setCanonicalUrl] = useState("");
  const [selectedCategoryIds, setSelectedCategoryIds] = useState<string[]>([]);
  const [selectedTagIds, setSelectedTagIds] = useState<string[]>([]);
  const [saving, setSaving] = useState(false);

  // Taxonomy Dialog
  const [taxonomyOpen, setTaxonomyOpen] = useState(false);
  const [newCategoryName, setNewCategoryName] = useState("");
  const [newTagName, setNewTagName] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [postsRes, catsRes, tagsRes] = await Promise.all([
        listAdminBlogPosts({
          page: 0,
          size: 50,
          status: statusFilter === "ALL" ? undefined : statusFilter,
          search: search.trim() || undefined,
        }),
        listAdminBlogCategories(0, 50),
        listAdminBlogTags(0, 50),
      ]);
      setPosts(postsRes.content);
      setCategories(catsRes.content);
      setTags(tagsRes.content);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to load blog posts.");
    } finally {
      setLoading(false);
    }
  }, [statusFilter, search]);

  useEffect(() => {
    void Promise.resolve().then(() => load());
  }, [load]);

  function openNew() {
    setEditing(null);
    setEditorTab("write");
    setTitle("");
    setSlug("");
    setExcerpt("");
    setBody("");
    setCoverMediaId(null);
    setSeoTitle("");
    setSeoDescription("");
    setCanonicalUrl("");
    setSelectedCategoryIds([]);
    setSelectedTagIds([]);
    setDialogOpen(true);
  }

  function openEdit(post: AdminBlogPostResponse) {
    setEditing(post);
    setEditorTab("write");
    setTitle(post.title);
    setSlug(post.slug);
    setExcerpt(post.excerpt);
    setBody(post.body);
    setCoverMediaId(post.coverMediaId);
    setSeoTitle(post.seoTitle ?? "");
    setSeoDescription(post.seoDescription ?? "");
    setCanonicalUrl(post.canonicalUrl ?? "");
    setSelectedCategoryIds(post.categories.map((c) => c.id));
    setSelectedTagIds(post.tags.map((t) => t.id));
    setDialogOpen(true);
  }

  async function handleSave(e: React.FormEvent) {
    e.preventDefault();
    setSaving(true);
    try {
      const payload = {
        title,
        slug: slug.trim() || slugify(title) || null,
        excerpt,
        body,
        coverMediaId,
        seoTitle: seoTitle.trim() || null,
        seoDescription: seoDescription.trim() || null,
        canonicalUrl: canonicalUrl.trim() || null,
        categoryIds: selectedCategoryIds,
        tagIds: selectedTagIds,
      };
      if (editing) {
        await updateAdminBlogPost(editing.id, payload);
        toast({ title: "Article updated", variant: "success" });
      } else {
        await createAdminBlogPost(payload);
        toast({ title: "Article created as Draft", variant: "success" });
      }
      setDialogOpen(false);
      await load();
    } catch (err) {
      toast({
        title: "Save failed",
        description: err instanceof ApiError ? err.detail : "Could not save article.",
        variant: "error",
      });
    } finally {
      setSaving(false);
    }
  }

  async function handleStatusAction(
    post: AdminBlogPostResponse,
    action: "publish" | "unpublish" | "archive",
  ) {
    try {
      if (action === "publish") await publishAdminBlogPost(post.id);
      else if (action === "unpublish") await unpublishAdminBlogPost(post.id);
      else await archiveAdminBlogPost(post.id);
      toast({ title: `Article ${action}ed`, variant: "success" });
      await load();
    } catch (err) {
      toast({
        title: "Action failed",
        description: err instanceof ApiError ? err.detail : "Could not update status.",
        variant: "error",
      });
    }
  }

  async function handleDelete(id: string) {
    try {
      await deleteAdminBlogPost(id);
      toast({ title: "Article deleted", variant: "info" });
      await load();
    } catch (err) {
      toast({
        title: "Delete failed",
        description: err instanceof ApiError ? err.detail : "Could not delete article.",
        variant: "error",
      });
    }
  }

  async function handleAddCategory(e: React.FormEvent) {
    e.preventDefault();
    if (!newCategoryName.trim()) return;
    try {
      await createAdminBlogCategory({
        name: newCategoryName.trim(),
        slug: slugify(newCategoryName),
        description: null,
      });
      setNewCategoryName("");
      const cats = await listAdminBlogCategories(0, 50);
      setCategories(cats.content);
      toast({ title: "Category added", variant: "success" });
    } catch (err) {
      toast({
        title: "Failed",
        description: err instanceof ApiError ? err.detail : "Could not add category.",
        variant: "error",
      });
    }
  }

  async function handleAddTag(e: React.FormEvent) {
    e.preventDefault();
    if (!newTagName.trim()) return;
    try {
      await createAdminBlogTag({
        name: newTagName.trim(),
        slug: slugify(newTagName),
      });
      setNewTagName("");
      const t = await listAdminBlogTags(0, 50);
      setTags(t.content);
      toast({ title: "Tag added", variant: "success" });
    } catch (err) {
      toast({
        title: "Failed",
        description: err instanceof ApiError ? err.detail : "Could not add tag.",
        variant: "error",
      });
    }
  }

  function toggleId(list: string[], id: string, setter: (next: string[]) => void) {
    setter(list.includes(id) ? list.filter((x) => x !== id) : [...list, id]);
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-[var(--text-primary)]">
            Blog Posts
          </h1>
          <p className="mt-1 text-sm text-[var(--text-secondary)]">
            Write Markdown articles, assign categories and tags, and manage publication status.
          </p>
        </div>

        <div className="flex flex-wrap gap-2">
          <Button variant="outline" onClick={() => setTaxonomyOpen(true)}>
            <Tag className="h-4 w-4" aria-hidden="true" />
            Categories &amp; Tags
          </Button>
          <Button onClick={openNew}>
            <Plus className="h-4 w-4" aria-hidden="true" />
            New Post
          </Button>
        </div>
      </div>

      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex flex-wrap gap-2">
          {(["ALL", "PUBLISHED", "DRAFT", "ARCHIVED"] as const).map((status) => (
            <button
              key={status}
              type="button"
              onClick={() => setStatusFilter(status)}
              className={`rounded-md px-3 py-1.5 text-xs font-medium transition-colors ${
                statusFilter === status
                  ? "bg-[var(--accent-primary)] text-white"
                  : "border border-[var(--border-color)] bg-[var(--bg-card)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]"
              }`}
            >
              {status === "ALL" ? "All Posts" : status}
            </button>
          ))}
        </div>

        <div className="relative w-full sm:w-64">
          <Search
            className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-[var(--text-secondary)]"
            aria-hidden="true"
          />
          <input
            type="search"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search posts..."
            aria-label="Search blog posts"
            className="w-full rounded-lg border border-[var(--border-color)] bg-[var(--bg-card)] py-2 pr-3 pl-9 text-sm text-[var(--text-primary)] focus:border-[var(--accent-primary)] focus:outline-none"
          />
        </div>
      </div>

      {loading ? (
        <div className="space-y-4">
          <Skeleton className="h-28" />
          <Skeleton className="h-28" />
        </div>
      ) : error ? (
        <ErrorState description={error} onRetry={load} />
      ) : posts.length === 0 ? (
        <EmptyState
          icon={<FileText className="h-6 w-6" aria-hidden="true" />}
          title="No blog posts found"
          description="Write your first technical article in Markdown."
          action={
            <Button onClick={openNew}>
              <Plus className="h-4 w-4" aria-hidden="true" />
              Create Article
            </Button>
          }
        />
      ) : (
        <div className="space-y-4">
          {posts.map((post) => (
            <Card key={post.id}>
              <CardContent className="flex flex-col justify-between gap-4 lg:flex-row lg:items-center">
                <div className="min-w-0 space-y-1.5">
                  <div className="flex flex-wrap items-center gap-2">
                    <h2 className="text-base font-bold text-[var(--text-primary)]">
                      {post.title}
                    </h2>
                    <Badge
                      variant={
                        post.status === "PUBLISHED"
                          ? "success"
                          : post.status === "DRAFT"
                            ? "warning"
                            : "default"
                      }
                    >
                      {post.status}
                    </Badge>
                    <span className="text-xs text-[var(--text-secondary)]">
                      {post.readingTimeMinutes} min read
                    </span>
                  </div>
                  <p className="line-clamp-2 text-sm text-[var(--text-secondary)]">
                    {post.excerpt}
                  </p>
                  <div className="flex flex-wrap items-center gap-2 text-xs text-[var(--text-secondary)]">
                    <span className="font-mono">/{post.slug}</span>
                    {post.publishedAt ? (
                      <span>· Published {formatDate(post.publishedAt)}</span>
                    ) : null}
                    {post.categories.map((c) => (
                      <Badge key={c.id} variant="cyan" className="text-[10px]">
                        {c.name}
                      </Badge>
                    ))}
                  </div>
                </div>

                <div className="flex flex-wrap items-center gap-2 lg:shrink-0">
                  {post.status !== "PUBLISHED" ? (
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => handleStatusAction(post, "publish")}
                    >
                      <Globe className="h-3.5 w-3.5" aria-hidden="true" />
                      Publish
                    </Button>
                  ) : (
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => handleStatusAction(post, "unpublish")}
                    >
                      Unpublish
                    </Button>
                  )}

                  {post.status !== "ARCHIVED" ? (
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={() => handleStatusAction(post, "archive")}
                      title="Archive article"
                    >
                      <Archive className="h-3.5 w-3.5" aria-hidden="true" />
                    </Button>
                  ) : null}

                  <Button variant="outline" size="sm" onClick={() => openEdit(post)}>
                    <Pencil className="h-3.5 w-3.5" aria-hidden="true" />
                    Edit
                  </Button>

                  <Button
                    variant="ghost"
                    size="sm"
                    className="text-rose-600 hover:bg-rose-500/10 dark:text-rose-400"
                    onClick={() => handleDelete(post.id)}
                  >
                    <Trash2 className="h-3.5 w-3.5" aria-hidden="true" />
                  </Button>
                </div>
              </CardContent>
            </Card>
          ))}
        </div>
      )}

      {/* Post Editor Dialog */}
      <Dialog
        open={dialogOpen}
        onClose={() => setDialogOpen(false)}
        title={editing ? "Edit Article" : "New Article"}
        maxWidthClass="max-w-4xl"
      >
        <form onSubmit={handleSave} className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-2">
            <Input
              id="post-title"
              label="Title"
              required
              value={title}
              onChange={(e) => {
                setTitle(e.target.value);
                if (!editing) setSlug(slugify(e.target.value));
              }}
            />
            <Input
              id="post-slug"
              label="Slug"
              placeholder="auto-generated-from-title"
              value={slug}
              onChange={(e) => setSlug(e.target.value)}
            />
          </div>

          <Textarea
            id="post-excerpt"
            label="Excerpt"
            required
            rows={2}
            value={excerpt}
            onChange={(e) => setExcerpt(e.target.value)}
          />

          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold uppercase tracking-wide text-[var(--text-primary)]">
                Article Body (Markdown) <span className="text-rose-500">*</span>
              </span>
              <div className="flex rounded-lg border border-[var(--border-color)] bg-[var(--bg-primary)] p-0.5">
                <button
                  type="button"
                  onClick={() => setEditorTab("write")}
                  className={`rounded-md px-3 py-1 text-xs font-medium ${
                    editorTab === "write"
                      ? "bg-[var(--accent-primary)] text-white"
                      : "text-[var(--text-secondary)]"
                  }`}
                >
                  Write
                </button>
                <button
                  type="button"
                  onClick={() => setEditorTab("preview")}
                  className={`inline-flex items-center gap-1 rounded-md px-3 py-1 text-xs font-medium ${
                    editorTab === "preview"
                      ? "bg-[var(--accent-primary)] text-white"
                      : "text-[var(--text-secondary)]"
                  }`}
                >
                  <Eye className="h-3 w-3" aria-hidden="true" />
                  Preview
                </button>
              </div>
            </div>

            {editorTab === "write" ? (
              <textarea
                id="post-body"
                required
                rows={12}
                value={body}
                onChange={(e) => setBody(e.target.value)}
                placeholder="# Heading&#10;&#10;Write your technical article in Markdown..."
                className="w-full rounded-lg border border-[var(--border-color)] bg-[var(--bg-card)] p-3.5 font-mono text-sm text-[var(--text-primary)] focus:border-[var(--accent-primary)] focus:outline-none"
              />
            ) : (
              <div
                className="article-prose min-h-[260px] rounded-xl border border-[var(--border-color)] bg-[var(--bg-primary)] p-5"
                dangerouslySetInnerHTML={{
                  __html: body
                    ? `<p>${renderSimpleMarkdownPreview(body)}</p>`
                    : "<p>Nothing to preview yet.</p>",
                }}
              />
            )}
          </div>

          <div className="rounded-xl border border-[var(--border-color)] bg-[var(--bg-primary)] p-4">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div>
                <p className="text-xs font-semibold uppercase tracking-wide text-[var(--text-primary)]">
                  Cover Image
                </p>
                <p className="text-xs text-[var(--text-secondary)]">
                  {coverMediaId ? `Media ID: ${coverMediaId}` : "No cover image selected"}
                </p>
              </div>
              <div className="flex items-center gap-2">
                {coverMediaId ? (
                  <Button variant="ghost" size="sm" onClick={() => setCoverMediaId(null)}>
                    Remove
                  </Button>
                ) : null}
                <Button
                  variant="outline"
                  size="sm"
                  onClick={() => setMediaPickerOpen(true)}
                >
                  <ImageIcon className="h-3.5 w-3.5" aria-hidden="true" />
                  Choose / Upload Cover
                </Button>
              </div>
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div className="rounded-xl border border-[var(--border-color)] p-3.5">
              <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-[var(--text-primary)]">
                Categories
              </p>
              {categories.length === 0 ? (
                <p className="text-xs text-[var(--text-secondary)]">No categories created yet.</p>
              ) : (
                <div className="flex flex-wrap gap-2">
                  {categories.map((cat) => (
                    <label
                      key={cat.id}
                      className="inline-flex cursor-pointer items-center gap-1.5 rounded-lg border border-[var(--border-color)] px-2.5 py-1 text-xs"
                    >
                      <input
                        type="checkbox"
                        checked={selectedCategoryIds.includes(cat.id)}
                        onChange={() =>
                          toggleId(selectedCategoryIds, cat.id, setSelectedCategoryIds)
                        }
                        className="accent-[var(--accent-primary)]"
                      />
                      {cat.name}
                    </label>
                  ))}
                </div>
              )}
            </div>

            <div className="rounded-xl border border-[var(--border-color)] p-3.5">
              <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-[var(--text-primary)]">
                Tags
              </p>
              {tags.length === 0 ? (
                <p className="text-xs text-[var(--text-secondary)]">No tags created yet.</p>
              ) : (
                <div className="flex flex-wrap gap-2">
                  {tags.map((tag) => (
                    <label
                      key={tag.id}
                      className="inline-flex cursor-pointer items-center gap-1.5 rounded-lg border border-[var(--border-color)] px-2.5 py-1 text-xs"
                    >
                      <input
                        type="checkbox"
                        checked={selectedTagIds.includes(tag.id)}
                        onChange={() => toggleId(selectedTagIds, tag.id, setSelectedTagIds)}
                        className="accent-[var(--accent-primary)]"
                      />
                      #{tag.name}
                    </label>
                  ))}
                </div>
              )}
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-3">
            <Input
              id="post-seo-title"
              label="SEO Title"
              value={seoTitle}
              onChange={(e) => setSeoTitle(e.target.value)}
            />
            <Input
              id="post-seo-desc"
              label="SEO Description"
              value={seoDescription}
              onChange={(e) => setSeoDescription(e.target.value)}
            />
            <Input
              id="post-canonical"
              label="Canonical URL"
              value={canonicalUrl}
              onChange={(e) => setCanonicalUrl(e.target.value)}
            />
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <Button variant="outline" onClick={() => setDialogOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" loading={saving}>
              Save Article
            </Button>
          </div>
        </form>
      </Dialog>

      {/* Taxonomy Dialog */}
      <Dialog
        open={taxonomyOpen}
        onClose={() => setTaxonomyOpen(false)}
        title="Manage Categories & Tags"
        maxWidthClass="max-w-2xl"
      >
        <div className="grid gap-6 sm:grid-cols-2">
          <div className="space-y-3">
            <h3 className="text-sm font-bold text-[var(--text-primary)]">Categories</h3>
            <form onSubmit={handleAddCategory} className="flex gap-2">
              <input
                type="text"
                value={newCategoryName}
                onChange={(e) => setNewCategoryName(e.target.value)}
                placeholder="New category..."
                className="flex-1 rounded-xl border border-[var(--border-color)] bg-[var(--bg-primary)] px-3 py-1.5 text-sm"
              />
              <Button type="submit" size="sm">
                Add
              </Button>
            </form>
            <div className="space-y-1.5">
              {categories.map((c) => (
                <div
                  key={c.id}
                  className="flex items-center justify-between rounded-lg border border-[var(--border-color)] px-3 py-1.5 text-xs"
                >
                  <span>{c.name}</span>
                  <button
                    type="button"
                    onClick={async () => {
                      await deleteAdminBlogCategory(c.id);
                      const res = await listAdminBlogCategories(0, 50);
                      setCategories(res.content);
                    }}
                    className="text-rose-500 hover:underline"
                  >
                    Delete
                  </button>
                </div>
              ))}
            </div>
          </div>

          <div className="space-y-3">
            <h3 className="text-sm font-bold text-[var(--text-primary)]">Tags</h3>
            <form onSubmit={handleAddTag} className="flex gap-2">
              <input
                type="text"
                value={newTagName}
                onChange={(e) => setNewTagName(e.target.value)}
                placeholder="New tag..."
                className="flex-1 rounded-xl border border-[var(--border-color)] bg-[var(--bg-primary)] px-3 py-1.5 text-sm"
              />
              <Button type="submit" size="sm">
                Add
              </Button>
            </form>
            <div className="space-y-1.5">
              {tags.map((t) => (
                <div
                  key={t.id}
                  className="flex items-center justify-between rounded-lg border border-[var(--border-color)] px-3 py-1.5 text-xs"
                >
                  <span>#{t.name}</span>
                  <button
                    type="button"
                    onClick={async () => {
                      await deleteAdminBlogTag(t.id);
                      const res = await listAdminBlogTags(0, 50);
                      setTags(res.content);
                    }}
                    className="text-rose-500 hover:underline"
                  >
                    Delete
                  </button>
                </div>
              ))}
            </div>
          </div>
        </div>
      </Dialog>

      <MediaPickerModal
        open={mediaPickerOpen}
        onClose={() => setMediaPickerOpen(false)}
        selectedId={coverMediaId}
        onSelect={(media) => setCoverMediaId(media.id)}
      />
    </div>
  );
}
