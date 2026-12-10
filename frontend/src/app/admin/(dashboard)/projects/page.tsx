"use client";

import {
  Archive,
  ExternalLink,
  FolderGit2,
  FolderKanban,
  Globe,
  Image as ImageIcon,
  Pencil,
  Plus,
  Sparkles,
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
  archiveAdminProject,
  buildAdminMediaContentUrl,
  createAdminProject,
  deleteAdminProject,
  listAdminProjects,
  publishAdminProject,
  unpublishAdminProject,
  updateAdminProject,
} from "@/lib/api/admin-client";
import { ApiError } from "@/lib/api/http-client";
import { slugify } from "@/lib/format";
import type { AdminProjectResponse, ProjectStatus } from "@/types";

export default function AdminProjectsPage() {
  const { toast } = useToast();
  const [projects, setProjects] = useState<AdminProjectResponse[]>([]);
  const [statusFilter, setStatusFilter] = useState<ProjectStatus | "ALL">("ALL");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [dialogOpen, setDialogOpen] = useState(false);
  const [mediaPickerOpen, setMediaPickerOpen] = useState(false);
  const [editing, setEditing] = useState<AdminProjectResponse | null>(null);

  const [title, setTitle] = useState("");
  const [slug, setSlug] = useState("");
  const [summary, setSummary] = useState("");
  const [problemStatement, setProblemStatement] = useState("");
  const [solution, setSolution] = useState("");
  const [content, setContent] = useState("");
  const [thumbnailMediaId, setThumbnailMediaId] = useState<string | null>(null);
  const [repositoryUrl, setRepositoryUrl] = useState("");
  const [liveUrl, setLiveUrl] = useState("");
  const [featured, setFeatured] = useState(false);
  const [displayOrder, setDisplayOrder] = useState(0);
  const [technologiesInput, setTechnologiesInput] = useState("");
  const [seoTitle, setSeoTitle] = useState("");
  const [seoDescription, setSeoDescription] = useState("");
  const [saving, setSaving] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await listAdminProjects({
        page: 0,
        size: 50,
        status: statusFilter === "ALL" ? undefined : statusFilter,
      });
      setProjects(res.content);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to load projects.");
    } finally {
      setLoading(false);
    }
  }, [statusFilter]);

  useEffect(() => {
    void Promise.resolve().then(() => load());
  }, [load]);

  function openNew() {
    setEditing(null);
    setTitle("");
    setSlug("");
    setSummary("");
    setProblemStatement("");
    setSolution("");
    setContent("");
    setThumbnailMediaId(null);
    setRepositoryUrl("");
    setLiveUrl("");
    setFeatured(false);
    setDisplayOrder(projects.length);
    setTechnologiesInput("");
    setSeoTitle("");
    setSeoDescription("");
    setDialogOpen(true);
  }

  function openEdit(p: AdminProjectResponse) {
    setEditing(p);
    setTitle(p.title);
    setSlug(p.slug);
    setSummary(p.summary);
    setProblemStatement(p.problemStatement ?? "");
    setSolution(p.solution ?? "");
    setContent(p.content);
    setThumbnailMediaId(p.thumbnailMediaId);
    setRepositoryUrl(p.repositoryUrl ?? "");
    setLiveUrl(p.liveUrl ?? "");
    setFeatured(p.featured);
    setDisplayOrder(p.displayOrder);
    setTechnologiesInput(p.technologies.join(", "));
    setSeoTitle(p.seoTitle ?? "");
    setSeoDescription(p.seoDescription ?? "");
    setDialogOpen(true);
  }

  async function handleSave(e: React.FormEvent) {
    e.preventDefault();
    setSaving(true);
    try {
      const technologies = technologiesInput
        .split(",")
        .map((t) => t.trim())
        .filter(Boolean);

      const payload = {
        title,
        slug: slug.trim() || slugify(title),
        summary,
        problemStatement: problemStatement.trim() || null,
        solution: solution.trim() || null,
        content,
        thumbnailMediaId,
        repositoryUrl: repositoryUrl.trim() || null,
        liveUrl: liveUrl.trim() || null,
        featured,
        displayOrder: Number(displayOrder) || 0,
        seoTitle: seoTitle.trim() || null,
        seoDescription: seoDescription.trim() || null,
        technologies,
        media: editing?.media ?? [],
      };

      if (editing) {
        await updateAdminProject(editing.id, payload);
        toast({ title: "Project updated", variant: "success" });
      } else {
        await createAdminProject(payload);
        toast({ title: "Project created as Draft", variant: "success" });
      }
      setDialogOpen(false);
      await load();
    } catch (err) {
      toast({
        title: "Save failed",
        description: err instanceof ApiError ? err.detail : "Could not save project.",
        variant: "error",
      });
    } finally {
      setSaving(false);
    }
  }

  async function handleToggleFeature(p: AdminProjectResponse) {
    try {
      await updateAdminProject(p.id, {
        title: p.title,
        slug: p.slug,
        summary: p.summary,
        problemStatement: p.problemStatement,
        solution: p.solution,
        content: p.content,
        thumbnailMediaId: p.thumbnailMediaId,
        repositoryUrl: p.repositoryUrl,
        liveUrl: p.liveUrl,
        featured: !p.featured,
        displayOrder: p.displayOrder,
        seoTitle: p.seoTitle,
        seoDescription: p.seoDescription,
        technologies: p.technologies,
        media: p.media,
      });
      toast({
        title: p.featured ? "Removed from featured" : "Marked as featured",
        variant: "success",
      });
      await load();
    } catch (err) {
      toast({
        title: "Update failed",
        description: err instanceof ApiError ? err.detail : "Could not update project.",
        variant: "error",
      });
    }
  }

  async function handleStatusAction(
    p: AdminProjectResponse,
    action: "publish" | "unpublish" | "archive",
  ) {
    try {
      if (action === "publish") await publishAdminProject(p.id);
      else if (action === "unpublish") await unpublishAdminProject(p.id);
      else await archiveAdminProject(p.id);
      toast({ title: `Project ${action}ed`, variant: "success" });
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
      await deleteAdminProject(id);
      toast({ title: "Project deleted", variant: "info" });
      await load();
    } catch (err) {
      toast({
        title: "Delete failed",
        description: err instanceof ApiError ? err.detail : "Could not delete project.",
        variant: "error",
      });
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-[var(--text-primary)]">
            Projects Management
          </h1>
          <p className="mt-1 text-sm text-[var(--text-secondary)]">
            Create, edit, feature, and publish engineering case studies.
          </p>
        </div>
        <Button onClick={openNew}>
          <Plus className="h-4 w-4" aria-hidden="true" />
          New Project
        </Button>
      </div>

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
            {status === "ALL" ? "All Projects" : status}
          </button>
        ))}
      </div>

      {loading ? (
        <div className="space-y-4">
          <Skeleton className="h-32" />
          <Skeleton className="h-32" />
        </div>
      ) : error ? (
        <ErrorState description={error} onRetry={load} />
      ) : projects.length === 0 ? (
        <EmptyState
          icon={<FolderKanban className="h-6 w-6" aria-hidden="true" />}
          title="No projects found"
          description="Create your first project case study to showcase on your portfolio."
          action={
            <Button onClick={openNew}>
              <Plus className="h-4 w-4" aria-hidden="true" />
              Create Project
            </Button>
          }
        />
      ) : (
        <div className="space-y-4">
          {projects.map((p) => (
            <Card key={p.id}>
              <CardContent className="flex flex-col justify-between gap-5 lg:flex-row lg:items-center">
                <div className="flex min-w-0 items-start gap-4">
                  <div className="hidden h-20 w-32 shrink-0 overflow-hidden rounded-xl border border-[var(--border-color)] bg-[var(--bg-muted)] sm:block">
                    {p.thumbnailMediaId ? (
                      /* eslint-disable-next-line @next/next/no-img-element */
                      <img
                        src={buildAdminMediaContentUrl(p.thumbnailMediaId)}
                        alt={p.title}
                        className="h-full w-full object-cover"
                      />
                    ) : (
                      <div className="flex h-full w-full items-center justify-center text-[var(--text-secondary)]">
                        <ImageIcon className="h-5 w-5" aria-hidden="true" />
                      </div>
                    )}
                  </div>

                  <div className="min-w-0 space-y-1.5">
                    <div className="flex flex-wrap items-center gap-2">
                      <h2 className="text-base font-bold text-[var(--text-primary)]">
                        {p.title}
                      </h2>
                      <Badge
                        variant={
                          p.status === "PUBLISHED"
                            ? "success"
                            : p.status === "DRAFT"
                              ? "warning"
                              : "default"
                        }
                      >
                        {p.status}
                      </Badge>
                      {p.featured ? (
                        <Badge variant="accent">
                          <Sparkles className="h-3 w-3" aria-hidden="true" />
                          Featured
                        </Badge>
                      ) : null}
                    </div>
                    <p className="line-clamp-2 text-sm text-[var(--text-secondary)]">
                      {p.summary}
                    </p>
                    <div className="flex flex-wrap items-center gap-2 text-xs text-[var(--text-secondary)]">
                      <span className="font-mono">/{p.slug}</span>
                      {p.technologies.slice(0, 4).map((tech) => (
                        <Badge key={tech} variant="default" className="font-mono text-[10px]">
                          {tech}
                        </Badge>
                      ))}
                    </div>
                  </div>
                </div>

                <div className="flex flex-wrap items-center gap-2 lg:shrink-0">
                  <Button
                    variant={p.featured ? "secondary" : "outline"}
                    size="sm"
                    onClick={() => handleToggleFeature(p)}
                  >
                    <Sparkles className="h-3.5 w-3.5" aria-hidden="true" />
                    {p.featured ? "Unfeature" : "Feature"}
                  </Button>

                  {p.status !== "PUBLISHED" ? (
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => handleStatusAction(p, "publish")}
                    >
                      <Globe className="h-3.5 w-3.5" aria-hidden="true" />
                      Publish
                    </Button>
                  ) : (
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => handleStatusAction(p, "unpublish")}
                    >
                      Unpublish
                    </Button>
                  )}

                  {p.status !== "ARCHIVED" ? (
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={() => handleStatusAction(p, "archive")}
                      title="Archive project"
                    >
                      <Archive className="h-3.5 w-3.5" aria-hidden="true" />
                    </Button>
                  ) : null}

                  <Button variant="outline" size="sm" onClick={() => openEdit(p)}>
                    <Pencil className="h-3.5 w-3.5" aria-hidden="true" />
                    Edit
                  </Button>

                  <Button
                    variant="ghost"
                    size="sm"
                    className="text-rose-600 hover:bg-rose-500/10 dark:text-rose-400"
                    onClick={() => handleDelete(p.id)}
                  >
                    <Trash2 className="h-3.5 w-3.5" aria-hidden="true" />
                  </Button>
                </div>
              </CardContent>
            </Card>
          ))}
        </div>
      )}

      <Dialog
        open={dialogOpen}
        onClose={() => setDialogOpen(false)}
        title={editing ? "Edit Project" : "New Project"}
        maxWidthClass="max-w-3xl"
      >
        <form onSubmit={handleSave} className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-2">
            <Input
              id="proj-title"
              label="Title"
              required
              value={title}
              onChange={(e) => {
                setTitle(e.target.value);
                if (!editing) setSlug(slugify(e.target.value));
              }}
            />
            <Input
              id="proj-slug"
              label="Slug"
              required
              placeholder="distributed-task-queue"
              value={slug}
              onChange={(e) => setSlug(e.target.value)}
            />
          </div>

          <Textarea
            id="proj-summary"
            label="Summary"
            required
            rows={2}
            value={summary}
            onChange={(e) => setSummary(e.target.value)}
          />

          <div className="grid gap-4 sm:grid-cols-2">
            <Textarea
              id="proj-problem"
              label="Problem Statement"
              rows={3}
              value={problemStatement}
              onChange={(e) => setProblemStatement(e.target.value)}
            />
            <Textarea
              id="proj-solution"
              label="Solution"
              rows={3}
              value={solution}
              onChange={(e) => setSolution(e.target.value)}
            />
          </div>

          <Textarea
            id="proj-content"
            label="Architecture & Implementation Details"
            required
            rows={5}
            value={content}
            onChange={(e) => setContent(e.target.value)}
          />

          <div className="rounded-xl border border-[var(--border-color)] bg-[var(--bg-primary)] p-4">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div>
                <p className="text-xs font-semibold uppercase tracking-wide text-[var(--text-primary)]">
                  Cover Image
                </p>
                <p className="text-xs text-[var(--text-secondary)]">
                  {thumbnailMediaId
                    ? `Selected media ID: ${thumbnailMediaId}`
                    : "No cover image selected"}
                </p>
              </div>
              <div className="flex items-center gap-2">
                {thumbnailMediaId ? (
                  <Button
                    variant="ghost"
                    size="sm"
                    onClick={() => setThumbnailMediaId(null)}
                  >
                    Remove
                  </Button>
                ) : null}
                <Button
                  variant="outline"
                  size="sm"
                  onClick={() => setMediaPickerOpen(true)}
                >
                  <ImageIcon className="h-3.5 w-3.5" aria-hidden="true" />
                  Choose / Upload Image
                </Button>
              </div>
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <Input
              id="proj-repo"
              label="GitHub Repository URL"
              type="url"
              placeholder="https://github.com/..."
              value={repositoryUrl}
              onChange={(e) => setRepositoryUrl(e.target.value)}
            />
            <Input
              id="proj-live"
              label="Live Demo URL"
              type="url"
              placeholder="https://..."
              value={liveUrl}
              onChange={(e) => setLiveUrl(e.target.value)}
            />
          </div>

          <Input
            id="proj-tech"
            label="Technologies (comma-separated)"
            placeholder="Java 23, Spring Boot, PostgreSQL, Next.js"
            value={technologiesInput}
            onChange={(e) => setTechnologiesInput(e.target.value)}
          />

          <div className="grid gap-4 sm:grid-cols-2">
            <Input
              id="proj-seo-title"
              label="SEO Title"
              value={seoTitle}
              onChange={(e) => setSeoTitle(e.target.value)}
            />
            <Input
              id="proj-seo-desc"
              label="SEO Description"
              value={seoDescription}
              onChange={(e) => setSeoDescription(e.target.value)}
            />
          </div>

          <div className="grid grid-cols-2 gap-4">
            <Input
              id="proj-order"
              label="Display Order"
              type="number"
              min={0}
              value={displayOrder}
              onChange={(e) => setDisplayOrder(Number(e.target.value))}
            />
            <div className="flex items-end pb-2">
              <label className="inline-flex cursor-pointer items-center gap-2 text-sm text-[var(--text-primary)]">
                <input
                  type="checkbox"
                  checked={featured}
                  onChange={(e) => setFeatured(e.target.checked)}
                  className="h-4 w-4 accent-[var(--accent-primary)]"
                />
                Feature on Home page
              </label>
            </div>
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <Button variant="outline" onClick={() => setDialogOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" loading={saving}>
              Save Project
            </Button>
          </div>
        </form>
      </Dialog>

      <MediaPickerModal
        open={mediaPickerOpen}
        onClose={() => setMediaPickerOpen(false)}
        selectedId={thumbnailMediaId}
        onSelect={(media) => setThumbnailMediaId(media.id)}
      />

      {/* Unused icon references avoided */}
      <span className="hidden">
        <FolderGit2 />
        <ExternalLink />
      </span>
    </div>
  );
}
