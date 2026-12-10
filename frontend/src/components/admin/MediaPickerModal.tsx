"use client";

import { Check, Image as ImageIcon, Upload } from "lucide-react";
import { useCallback, useEffect, useState } from "react";
import { Button } from "@/components/ui/Button";
import { Dialog } from "@/components/ui/Dialog";
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/Feedback";
import { useToast } from "@/components/ui/ToastProvider";
import {
  buildAdminMediaContentUrl,
  listAdminMedia,
  uploadAdminMedia,
} from "@/lib/api/admin-client";
import { ApiError } from "@/lib/api/http-client";
import { formatFileSize } from "@/lib/format";
import type { AdminMediaResponse } from "@/types";

export function MediaPickerModal({
  open,
  onClose,
  selectedId,
  onSelect,
}: {
  open: boolean;
  onClose: () => void;
  selectedId: string | null;
  onSelect: (media: AdminMediaResponse) => void;
}) {
  const { toast } = useToast();
  const [items, setItems] = useState<AdminMediaResponse[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [uploading, setUploading] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await listAdminMedia({ page: 0, size: 48, visibility: "PUBLIC" });
      setItems(res.content.filter((m) => m.mimeType.startsWith("image/")));
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to load media library.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    if (open) {
      void Promise.resolve().then(() => load());
    }
  }, [open, load]);

  async function handleUpload(event: React.ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0];
    if (!file) return;
    if (!["image/jpeg", "image/png", "image/webp"].includes(file.type)) {
      toast({
        title: "Unsupported file",
        description: "Please upload a JPEG, PNG, or WebP image.",
        variant: "error",
      });
      return;
    }
    if (file.size > 5 * 1024 * 1024) {
      toast({
        title: "File too large",
        description: "Images must be 5 MB or smaller.",
        variant: "error",
      });
      return;
    }

    setUploading(true);
    try {
      const created = await uploadAdminMedia({
        file,
        purpose: "IMAGE",
        visibility: "PUBLIC",
        title: file.name.replace(/\.[^.]+$/, ""),
      });
      toast({ title: "Image uploaded", variant: "success" });
      onSelect(created);
      onClose();
    } catch (err) {
      toast({
        title: "Upload failed",
        description: err instanceof ApiError ? err.detail : "Could not upload image.",
        variant: "error",
      });
    } finally {
      setUploading(false);
      event.target.value = "";
    }
  }

  return (
    <Dialog
      open={open}
      onClose={onClose}
      title="Select Public Image"
      description="Choose an existing public image or upload a new one (max 5 MB, JPEG/PNG/WebP)."
      maxWidthClass="max-w-3xl"
    >
      <div className="space-y-5">
        <div className="flex items-center justify-between gap-4 rounded-xl border border-dashed border-[var(--border-color)] bg-[var(--bg-primary)] p-4">
          <div className="text-xs text-[var(--text-secondary)]">
            Uploaded images are stored in S3/MinIO as <strong>PUBLIC</strong> assets.
          </div>
          <label className="inline-flex cursor-pointer items-center gap-2 rounded-lg bg-[var(--accent-primary)] px-4 py-2 text-xs font-medium text-white transition-colors hover:bg-[var(--accent-primary-hover)]">
            <Upload className="h-3.5 w-3.5" aria-hidden="true" />
            <span>{uploading ? "Uploading..." : "Upload New Image"}</span>
            <input
              type="file"
              accept="image/jpeg,image/png,image/webp"
              disabled={uploading}
              onChange={handleUpload}
              className="sr-only"
            />
          </label>
        </div>

        {loading ? (
          <div className="grid grid-cols-2 gap-4 sm:grid-cols-3">
            <Skeleton className="aspect-video" />
            <Skeleton className="aspect-video" />
            <Skeleton className="aspect-video" />
          </div>
        ) : error ? (
          <ErrorState description={error} onRetry={load} />
        ) : items.length === 0 ? (
          <EmptyState
            icon={<ImageIcon className="h-6 w-6" aria-hidden="true" />}
            title="No public images found"
            description="Upload an image above to use it as a project thumbnail or blog cover."
          />
        ) : (
          <div className="grid grid-cols-2 gap-4 sm:grid-cols-3">
            {items.map((item) => {
              const isSelected = selectedId === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => {
                    onSelect(item);
                    onClose();
                  }}
                  className={`group relative overflow-hidden rounded-xl border text-left transition-all ${
                    isSelected
                      ? "border-[var(--accent-primary)] ring-2 ring-[var(--accent-primary)]/25"
                      : "border-[var(--border-color)] hover:border-[var(--accent-primary)]/50"
                  }`}
                >
                  <div className="aspect-video w-full overflow-hidden bg-[var(--bg-muted)]">
                    {/* eslint-disable-next-line @next/next/no-img-element */}
                    <img
                      src={buildAdminMediaContentUrl(item.id)}
                      alt={item.altText ?? item.title ?? item.originalFilename}
                      className="h-full w-full object-cover transition-transform group-hover:scale-105"
                    />
                  </div>
                  <div className="p-2.5">
                    <p className="truncate text-xs font-medium text-[var(--text-primary)]">
                      {item.title || item.originalFilename}
                    </p>
                    <p className="text-[11px] text-[var(--text-secondary)]">
                      {formatFileSize(item.fileSizeBytes)}
                    </p>
                  </div>
                  {isSelected ? (
                    <span className="absolute top-2 right-2 flex h-6 w-6 items-center justify-center rounded-full bg-[var(--accent-primary)] text-white shadow">
                      <Check className="h-3.5 w-3.5" aria-hidden="true" />
                    </span>
                  ) : null}
                </button>
              );
            })}
          </div>
        )}

        <div className="flex justify-end">
          <Button variant="outline" size="sm" onClick={onClose}>
            Cancel
          </Button>
        </div>
      </div>
    </Dialog>
  );
}
