"use client";

import { Copy, FileText, Image as ImageIcon, Pencil, Search, Trash2, Upload } from "lucide-react";
import { useCallback, useEffect, useMemo, useState } from "react";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card, CardContent } from "@/components/ui/Card";
import { Dialog } from "@/components/ui/Dialog";
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/Feedback";
import { Input, Select } from "@/components/ui/FormFields";
import { useToast } from "@/components/ui/ToastProvider";
import {
  buildAdminMediaContentUrl,
  deleteAdminMedia,
  listAdminMedia,
  updateAdminMediaMetadata,
  uploadAdminMedia,
} from "@/lib/api/admin-client";
import { ApiError } from "@/lib/api/http-client";
import { formatFileSize } from "@/lib/format";
import type { AdminMediaResponse, MediaVisibility } from "@/types";

export default function AdminMediaPage() {
  const { toast } = useToast();
  const [items, setItems] = useState<AdminMediaResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [uploading, setUploading] = useState(false);
  const [typeFilter, setTypeFilter] = useState<"ALL" | "IMAGE" | "DOCUMENT">("ALL");
  const [search, setSearch] = useState("");

  const [editing, setEditing] = useState<AdminMediaResponse | null>(null);
  const [metaTitle, setMetaTitle] = useState("");
  const [metaAlt, setMetaAlt] = useState("");
  const [metaCaption, setMetaCaption] = useState("");
  const [metaVisibility, setMetaVisibility] = useState<MediaVisibility>("PUBLIC");
  const [savingMeta, setSavingMeta] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await listAdminMedia({ page: 0, size: 48 });
      setItems(res.content);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to load media library.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void Promise.resolve().then(() => load());
  }, [load]);

  const filteredItems = useMemo(() => {
    const q = search.trim().toLowerCase();
    return items.filter((item) => {
      const isImg = item.mimeType.startsWith("image/");
      if (typeFilter === "IMAGE" && !isImg) return false;
      if (typeFilter === "DOCUMENT" && isImg) return false;
      if (!q) return true;
      return (
        (item.title ?? "").toLowerCase().includes(q) ||
        item.originalFilename.toLowerCase().includes(q)
      );
    });
  }, [items, typeFilter, search]);

  async function handleUpload(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0];
    if (!file) return;

    const isImage = ["image/jpeg", "image/png", "image/webp"].includes(file.type);
    const isPdf = file.type === "application/pdf";

    if (!isImage && !isPdf) {
      toast({
        title: "Unsupported file type",
        description: "Allowed: JPEG, PNG, WebP (max 5 MB) or PDF (max 10 MB).",
        variant: "error",
      });
      return;
    }

    if (isImage && file.size > 5 * 1024 * 1024) {
      toast({ title: "Image exceeds 5 MB limit", variant: "error" });
      return;
    }
    if (isPdf && file.size > 10 * 1024 * 1024) {
      toast({ title: "PDF exceeds 10 MB limit", variant: "error" });
      return;
    }

    setUploading(true);
    try {
      await uploadAdminMedia({
        file,
        purpose: isPdf ? "DOCUMENT" : "IMAGE",
        visibility: isPdf ? "PRIVATE" : "PUBLIC",
        title: file.name.replace(/\.[^.]+$/, ""),
      });
      toast({ title: "Media uploaded", variant: "success" });
      await load();
    } catch (err) {
      toast({
        title: "Upload failed",
        description: err instanceof ApiError ? err.detail : "Could not upload media.",
        variant: "error",
      });
    } finally {
      setUploading(false);
      e.target.value = "";
    }
  }

  function openEdit(item: AdminMediaResponse) {
    setEditing(item);
    setMetaTitle(item.title ?? "");
    setMetaAlt(item.altText ?? "");
    setMetaCaption(item.caption ?? "");
    setMetaVisibility(item.visibility);
  }

  async function handleSaveMeta(e: React.FormEvent) {
    e.preventDefault();
    if (!editing) return;
    setSavingMeta(true);
    try {
      await updateAdminMediaMetadata(editing.id, {
        title: metaTitle.trim() || null,
        altText: metaAlt.trim() || null,
        caption: metaCaption.trim() || null,
        visibility: metaVisibility,
      });
      toast({ title: "Metadata updated", variant: "success" });
      setEditing(null);
      await load();
    } catch (err) {
      toast({
        title: "Update failed",
        description: err instanceof ApiError ? err.detail : "Could not update metadata.",
        variant: "error",
      });
    } finally {
      setSavingMeta(false);
    }
  }

  async function handleDelete(item: AdminMediaResponse) {
    try {
      await deleteAdminMedia(item.id);
      toast({ title: "Media deleted", variant: "info" });
      await load();
    } catch (err) {
      toast({
        title: "Cannot delete media",
        description:
          err instanceof ApiError
            ? err.detail
            : "This asset may still be referenced by a project or blog post.",
        variant: "error",
      });
    }
  }

  async function copyUrl(item: AdminMediaResponse) {
    const url = item.publicUrl || buildAdminMediaContentUrl(item.id);
    await navigator.clipboard.writeText(url);
    toast({ title: "URL copied to clipboard", variant: "success" });
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-[var(--text-primary)]">
            Media Library
          </h1>
          <p className="mt-1 text-sm text-[var(--text-secondary)]">
            Upload, preview, and manage S3-backed images (JPEG/PNG/WebP up to 5 MB) and PDFs.
          </p>
        </div>

        <label className="inline-flex h-9 cursor-pointer items-center gap-2 rounded-lg bg-[var(--accent-primary)] px-4 text-xs font-medium text-white transition-colors hover:bg-[var(--accent-primary-hover)]">
          <Upload className="h-4 w-4" aria-hidden="true" />
          <span>{uploading ? "Uploading..." : "Upload File"}</span>
          <input
            type="file"
            accept="image/jpeg,image/png,image/webp,application/pdf"
            disabled={uploading}
            onChange={handleUpload}
            className="sr-only"
          />
        </label>
      </div>

      {items.length > 0 ? (
        <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex flex-wrap gap-2">
            {(
              [
                { value: "ALL", label: "All Files" },
                { value: "IMAGE", label: "Images" },
                { value: "DOCUMENT", label: "Documents" },
              ] as const
            ).map((opt) => (
              <button
                key={opt.value}
                type="button"
                onClick={() => setTypeFilter(opt.value)}
                className={`rounded-md px-3 py-1.5 text-xs font-medium transition-colors ${
                  typeFilter === opt.value
                    ? "bg-[var(--accent-primary)] text-white"
                    : "border border-[var(--border-color)] bg-[var(--bg-card)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]"
                }`}
              >
                {opt.label}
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
              placeholder="Search files..."
              aria-label="Search media library"
              className="w-full rounded-lg border border-[var(--border-color)] bg-[var(--bg-card)] py-2 pr-3 pl-9 text-sm text-[var(--text-primary)] focus:border-[var(--accent-primary)] focus:outline-none"
            />
          </div>
        </div>
      ) : null}

      {loading ? (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
          <Skeleton className="h-56" />
          <Skeleton className="h-56" />
          <Skeleton className="h-56" />
          <Skeleton className="h-56" />
        </div>
      ) : error ? (
        <ErrorState description={error} onRetry={load} />
      ) : items.length === 0 ? (
        <EmptyState
          icon={<ImageIcon className="h-6 w-6" aria-hidden="true" />}
          title="Media library is empty"
          description="Upload images or PDF documents to reuse across projects and blog posts."
        />
      ) : filteredItems.length === 0 ? (
        <EmptyState
          icon={<ImageIcon className="h-6 w-6" aria-hidden="true" />}
          title="No matching files"
          description="Try clearing your search or selecting a different file type."
        />
      ) : (
        <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
          {filteredItems.map((item) => {
            const isImage = item.mimeType.startsWith("image/");
            return (
              <Card key={item.id} className="overflow-hidden">
                <div className="relative aspect-video bg-[var(--bg-muted)]">
                  {isImage ? (
                    /* eslint-disable-next-line @next/next/no-img-element */
                    <img
                      src={buildAdminMediaContentUrl(item.id)}
                      alt={item.altText ?? item.title ?? item.originalFilename}
                      className="h-full w-full object-cover"
                    />
                  ) : (
                    <div className="flex h-full w-full flex-col items-center justify-center text-[var(--text-secondary)]">
                      <FileText className="h-8 w-8" aria-hidden="true" />
                      <span className="mt-1 text-xs">{item.mimeType}</span>
                    </div>
                  )}
                  <div className="absolute top-2 left-2 flex gap-1.5">
                    <Badge variant={item.visibility === "PUBLIC" ? "success" : "default"}>
                      {item.visibility}
                    </Badge>
                    {item.usage?.inUse ? <Badge variant="accent">In Use</Badge> : null}
                  </div>
                </div>

                <CardContent className="space-y-3 p-4">
                  <div>
                    <p className="truncate text-sm font-semibold text-[var(--text-primary)]">
                      {item.title || item.originalFilename}
                    </p>
                    <p className="text-xs text-[var(--text-secondary)]">
                      {formatFileSize(item.fileSizeBytes)}
                      {item.width && item.height ? ` · ${item.width}×${item.height}` : ""}
                    </p>
                  </div>

                  <div className="flex items-center justify-between gap-1 border-t border-[var(--border-color)] pt-3">
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={() => copyUrl(item)}
                      title="Copy URL"
                    >
                      <Copy className="h-3.5 w-3.5" aria-hidden="true" />
                    </Button>
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={() => openEdit(item)}
                      title="Edit metadata"
                    >
                      <Pencil className="h-3.5 w-3.5" aria-hidden="true" />
                    </Button>
                    <Button
                      variant="ghost"
                      size="sm"
                      disabled={item.usage?.inUse}
                      title={
                        item.usage?.inUse
                          ? "In use by project or blog post"
                          : "Delete media"
                      }
                      className="text-rose-600 hover:bg-rose-500/10 dark:text-rose-400"
                      onClick={() => handleDelete(item)}
                    >
                      <Trash2 className="h-3.5 w-3.5" aria-hidden="true" />
                    </Button>
                  </div>
                </CardContent>
              </Card>
            );
          })}
        </div>
      )}

      <Dialog
        open={Boolean(editing)}
        onClose={() => setEditing(null)}
        title="Edit Media Metadata"
        maxWidthClass="max-w-md"
      >
        <form onSubmit={handleSaveMeta} className="space-y-4">
          <Input
            id="media-title"
            label="Title"
            value={metaTitle}
            onChange={(e) => setMetaTitle(e.target.value)}
          />
          <Input
            id="media-alt"
            label="Alt Text"
            value={metaAlt}
            onChange={(e) => setMetaAlt(e.target.value)}
          />
          <Input
            id="media-caption"
            label="Caption"
            value={metaCaption}
            onChange={(e) => setMetaCaption(e.target.value)}
          />
          <Select
            id="media-visibility"
            label="Visibility"
            value={metaVisibility}
            onChange={(e) => setMetaVisibility(e.target.value as MediaVisibility)}
          >
            <option value="PUBLIC">PUBLIC</option>
            <option value="PRIVATE">PRIVATE</option>
          </Select>
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="outline" onClick={() => setEditing(null)}>
              Cancel
            </Button>
            <Button type="submit" loading={savingMeta}>
              Save Metadata
            </Button>
          </div>
        </form>
      </Dialog>
    </div>
  );
}
