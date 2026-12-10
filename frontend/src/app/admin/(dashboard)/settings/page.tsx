"use client";

import {
  AlertCircle,
  CheckCircle2,
  Globe,
  Palette,
  RotateCcw,
  Save,
  Server,
  Sparkles,
  Trash2,
  Upload,
} from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useCallback, useEffect, useState } from "react";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card, CardContent, CardHeader } from "@/components/ui/Card";
import { Dialog } from "@/components/ui/Dialog";
import { ErrorState, Skeleton } from "@/components/ui/Feedback";
import { ThemeToggle } from "@/components/ui/ThemeToggle";
import { useToast } from "@/components/ui/ToastProvider";
import {
  buildAdminMediaContentUrl,
  getAdminBranding,
  removeAdminFavicon,
  updateAdminBranding,
  uploadAdminFavicon,
} from "@/lib/api/admin-client";
import { ApiError } from "@/lib/api/http-client";
import { buildPublicMediaUrl } from "@/lib/api/media-urls";
import { publicEnv } from "@/lib/env";
import type { AdminBrandingResponse } from "@/types";

const ALLOWED_FAVICON_TYPES = new Set([
  "image/png",
  "image/x-icon",
  "image/vnd.microsoft.icon",
  "image/webp",
]);

function isAllowedFaviconFile(file: File): boolean {
  if (ALLOWED_FAVICON_TYPES.has(file.type)) {
    return true;
  }
  const lower = file.name.toLowerCase();
  return lower.endsWith(".png") || lower.endsWith(".ico") || lower.endsWith(".webp");
}

function updateDocumentFavicon(url: string) {
  if (typeof document === "undefined") return;
  const links = document.querySelectorAll<HTMLLinkElement>("link[rel*='icon']");
  if (links.length === 0) {
    const link = document.createElement("link");
    link.rel = "icon";
    link.href = url;
    document.head.appendChild(link);
    return;
  }
  links.forEach((link) => {
    link.href = url;
  });
}

export default function AdminSettingsPage() {
  const router = useRouter();
  const { toast } = useToast();

  const [branding, setBranding] = useState<AdminBrandingResponse | null>(null);
  const [loadingBranding, setLoadingBranding] = useState(true);
  const [brandingError, setBrandingError] = useState<string | null>(null);

  const [pendingMediaId, setPendingMediaId] = useState<string | null>(null);
  const [uploading, setUploading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [removing, setRemoving] = useState(false);
  const [confirmRemoveOpen, setConfirmRemoveOpen] = useState(false);

  const loadBranding = useCallback(async () => {
    setLoadingBranding(true);
    setBrandingError(null);
    try {
      const data = await getAdminBranding();
      setBranding(data);
      setPendingMediaId(data.faviconMediaId);
    } catch (err) {
      setBrandingError(err instanceof Error ? err.message : "Failed to load website branding.");
    } finally {
      setLoadingBranding(false);
    }
  }, []);

  useEffect(() => {
    void Promise.resolve().then(() => loadBranding());
  }, [loadBranding]);

  const savedMediaId = branding?.faviconMediaId ?? null;
  const hasUnsavedFavicon = pendingMediaId !== savedMediaId;

  const previewUrl = pendingMediaId
    ? buildAdminMediaContentUrl(pendingMediaId)
    : "/default-favicon.svg";

  async function handleFaviconUpload(event: React.ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0];
    if (!file) return;

    if (!isAllowedFaviconFile(file)) {
      toast({
        title: "Unsupported favicon format",
        description: "Please upload a PNG, ICO, or WebP file. SVG is not allowed.",
        variant: "error",
      });
      event.target.value = "";
      return;
    }

    if (file.size === 0) {
      toast({
        title: "Empty file",
        description: "The selected file is empty.",
        variant: "error",
      });
      event.target.value = "";
      return;
    }

    if (file.size > 1_048_576) {
      toast({
        title: "Favicon too large",
        description: "Favicon must be 1 MB or smaller.",
        variant: "error",
      });
      event.target.value = "";
      return;
    }

    setUploading(true);
    try {
      const uploaded = await uploadAdminFavicon(file);
      setPendingMediaId(uploaded.id);
      toast({
        title: "Favicon uploaded",
        description: "Preview updated. Click Save Favicon to apply it to the website.",
        variant: "success",
      });
    } catch (err) {
      toast({
        title: "Upload failed",
        description: err instanceof ApiError ? err.detail : "Could not upload favicon.",
        variant: "error",
      });
    } finally {
      setUploading(false);
      event.target.value = "";
    }
  }

  async function handleSaveFavicon() {
    setSaving(true);
    try {
      const updated = await updateAdminBranding(pendingMediaId);
      setBranding(updated);
      setPendingMediaId(updated.faviconMediaId);

      const liveUrl = updated.faviconMediaId
        ? `${buildPublicMediaUrl(updated.faviconMediaId)}?v=${updated.faviconVersion}`
        : "/default-favicon.svg";
      updateDocumentFavicon(liveUrl);
      router.refresh();

      toast({
        title: "Favicon updated",
        description: "Your website tab icon has been updated across all pages.",
        variant: "success",
      });
    } catch (err) {
      toast({
        title: "Failed to save favicon",
        description: err instanceof ApiError ? err.detail : "Please try again.",
        variant: "error",
      });
    } finally {
      setSaving(false);
    }
  }

  async function handleConfirmRemove() {
    setRemoving(true);
    try {
      const updated = await removeAdminFavicon();
      setBranding(updated);
      setPendingMediaId(null);
      setConfirmRemoveOpen(false);

      updateDocumentFavicon("/default-favicon.svg");
      router.refresh();

      toast({
        title: "Custom favicon removed",
        description: "The default website favicon has been restored.",
        variant: "info",
      });
    } catch (err) {
      toast({
        title: "Failed to remove favicon",
        description: err instanceof ApiError ? err.detail : "Please try again.",
        variant: "error",
      });
    } finally {
      setRemoving(false);
    }
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-[var(--text-primary)]">
          Site Settings &amp; Branding
        </h1>
        <p className="mt-1 text-sm text-[var(--text-secondary)]">
          Manage your website favicon, runtime configuration, and theme preferences.
        </p>
      </div>

      {/* Website Branding / Dynamic Favicon */}
      <Card>
        <CardHeader className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <Sparkles className="h-4 w-4 text-[var(--accent-primary)]" aria-hidden="true" />
            <div>
              <h2 className="text-base font-semibold text-[var(--text-primary)]">
                Website Branding — Dynamic Favicon
              </h2>
              <p className="text-xs text-[var(--text-secondary)]">
                Controls the browser tab icon across all public and admin pages.
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2">
            {hasUnsavedFavicon ? (
              <Badge variant="warning">Unsaved change</Badge>
            ) : savedMediaId ? (
              <Badge variant="success">
                <CheckCircle2 className="h-3 w-3" aria-hidden="true" />
                Custom Favicon Active (v{branding?.faviconVersion ?? 1})
              </Badge>
            ) : (
              <Badge variant="neutral">Default Favicon Active</Badge>
            )}
          </div>
        </CardHeader>

        <CardContent>
          {loadingBranding ? (
            <div className="space-y-4">
              <Skeleton className="h-28 w-full" />
            </div>
          ) : brandingError ? (
            <ErrorState description={brandingError} onRetry={loadBranding} />
          ) : (
            <div className="space-y-6">
              {/* Light & Dark Preview */}
              <div className="grid gap-4 sm:grid-cols-2">
                <div className="rounded-xl border border-[#E4E6EC] bg-[#FAFAFB] p-4">
                  <p className="mb-3 font-mono text-[11px] font-medium tracking-wider text-[#5A6072] uppercase">
                    Light Mode Preview
                  </p>
                  <div className="flex items-center gap-4">
                    <div className="flex h-12 w-12 items-center justify-center rounded-lg border border-[#E4E6EC] bg-white p-1.5 shadow-xs">
                      {/* eslint-disable-next-line @next/next/no-img-element */}
                      <img
                        src={previewUrl}
                        alt="Favicon preview on light background"
                        className="h-8 w-8 object-contain"
                      />
                    </div>
                    <div className="flex items-center gap-2 rounded-t-lg border border-b-0 border-[#E4E6EC] bg-white px-3 py-2">
                      {/* eslint-disable-next-line @next/next/no-img-element */}
                      <img
                        src={previewUrl}
                        alt=""
                        className="h-4 w-4 object-contain"
                      />
                      <span className="max-w-[140px] truncate text-xs font-medium text-[#111318]">
                        {publicEnv.appName}
                      </span>
                    </div>
                  </div>
                </div>

                <div className="rounded-xl border border-[#1F2636] bg-[#0B0D12] p-4">
                  <p className="mb-3 font-mono text-[11px] font-medium tracking-wider text-[#8E96AA] uppercase">
                    Dark Mode Preview
                  </p>
                  <div className="flex items-center gap-4">
                    <div className="flex h-12 w-12 items-center justify-center rounded-lg border border-[#1F2636] bg-[#121620] p-1.5 shadow-xs">
                      {/* eslint-disable-next-line @next/next/no-img-element */}
                      <img
                        src={previewUrl}
                        alt="Favicon preview on dark background"
                        className="h-8 w-8 object-contain"
                      />
                    </div>
                    <div className="flex items-center gap-2 rounded-t-lg border border-b-0 border-[#1F2636] bg-[#121620] px-3 py-2">
                      {/* eslint-disable-next-line @next/next/no-img-element */}
                      <img
                        src={previewUrl}
                        alt=""
                        className="h-4 w-4 object-contain"
                      />
                      <span className="max-w-[140px] truncate text-xs font-medium text-[#F2F4F8]">
                        {publicEnv.appName}
                      </span>
                    </div>
                  </div>
                </div>
              </div>

              {/* Actions */}
              <div className="flex flex-wrap items-center gap-2.5">
                <label className="inline-flex h-9 cursor-pointer items-center gap-2 rounded-lg border border-[var(--border-color)] bg-[var(--bg-card)] px-4 text-xs font-medium text-[var(--text-primary)] transition-colors hover:border-[var(--accent-primary)]/40 hover:bg-[var(--bg-muted)]">
                  <Upload className="h-3.5 w-3.5 text-[var(--accent-primary)]" aria-hidden="true" />
                  <span>
                    {uploading
                      ? "Uploading..."
                      : pendingMediaId
                        ? "Replace Favicon"
                        : "Upload Favicon"}
                  </span>
                  <input
                    type="file"
                    accept="image/png,image/x-icon,image/vnd.microsoft.icon,image/webp,.ico"
                    disabled={uploading || saving || removing}
                    onChange={handleFaviconUpload}
                    className="sr-only"
                  />
                </label>

                <Button
                  type="button"
                  size="sm"
                  loading={saving}
                  disabled={!hasUnsavedFavicon || uploading}
                  onClick={handleSaveFavicon}
                >
                  <Save className="h-3.5 w-3.5" aria-hidden="true" />
                  Save Favicon
                </Button>

                {hasUnsavedFavicon ? (
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    disabled={saving || uploading}
                    onClick={() => setPendingMediaId(savedMediaId)}
                  >
                    <RotateCcw className="h-3.5 w-3.5" aria-hidden="true" />
                    Discard
                  </Button>
                ) : null}

                {savedMediaId ? (
                  <Button
                    type="button"
                    variant="ghost"
                    size="sm"
                    disabled={uploading || saving || removing}
                    className="text-rose-600 hover:bg-rose-500/10 dark:text-rose-400"
                    onClick={() => setConfirmRemoveOpen(true)}
                  >
                    <Trash2 className="h-3.5 w-3.5" aria-hidden="true" />
                    Remove Favicon
                  </Button>
                ) : null}
              </div>

              <p className="text-xs text-[var(--text-secondary)]">
                Supported formats: <strong>PNG</strong>, <strong>ICO</strong>, or{" "}
                <strong>WebP</strong> (max 1 MB). Recommended dimensions:{" "}
                <span className="font-mono">32×32 px</span>,{" "}
                <span className="font-mono">64×64 px</span>, or square{" "}
                <span className="font-mono">512×512 px</span>. SVG uploads are rejected for security.
              </p>
            </div>
          )}
        </CardContent>
      </Card>

      <div
        role="note"
        className="flex items-start gap-3 rounded-xl border border-amber-500/25 bg-amber-500/8 p-4 text-sm text-amber-800 dark:text-amber-200"
      >
        <AlertCircle className="mt-0.5 h-5 w-5 shrink-0" aria-hidden="true" />
        <div>
          <p className="font-semibold">Additional Global Site Settings</p>
          <p className="mt-1 text-xs opacity-90">
            Personal identity, biography, portrait, resume, and social links are managed in{" "}
            <Link href="/admin/profile" className="font-semibold underline">
              Profile, Portrait &amp; Biography
            </Link>
            .
          </p>
        </div>
      </div>

      <div className="grid gap-6 md:grid-cols-2">
        <Card>
          <CardHeader className="flex items-center gap-2.5">
            <Globe className="h-4 w-4 text-[var(--accent-primary)]" aria-hidden="true" />
            <h2 className="text-base font-bold text-[var(--text-primary)]">
              Environment Configuration
            </h2>
          </CardHeader>
          <CardContent className="space-y-3 text-sm">
            <div className="flex flex-col gap-1 border-b border-[var(--border-color)] pb-2.5 sm:flex-row sm:items-center sm:justify-between">
              <span className="text-[var(--text-secondary)]">Application Name</span>
              <span className="font-medium text-[var(--text-primary)]">
                {publicEnv.appName}
              </span>
            </div>
            <div className="flex flex-col gap-1 border-b border-[var(--border-color)] pb-2.5 sm:flex-row sm:items-center sm:justify-between">
              <span className="text-[var(--text-secondary)]">Canonical Site URL</span>
              <span className="font-mono text-xs break-all text-[var(--text-primary)] sm:text-right">
                {publicEnv.siteUrl}
              </span>
            </div>
            <div className="flex flex-col gap-1 sm:flex-row sm:items-center sm:justify-between">
              <span className="text-[var(--text-secondary)]">API Base URL</span>
              <span className="font-mono text-xs break-all text-[var(--text-primary)] sm:text-right">
                {publicEnv.apiBaseUrl}
              </span>
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex items-center gap-2.5">
            <Palette className="h-4 w-4 text-[var(--accent-secondary)]" aria-hidden="true" />
            <h2 className="text-base font-bold text-[var(--text-primary)]">
              Appearance &amp; Session
            </h2>
          </CardHeader>
          <CardContent className="space-y-4 text-sm">
            <div className="flex items-center justify-between">
              <div>
                <p className="font-medium text-[var(--text-primary)]">Color Theme</p>
                <p className="text-xs text-[var(--text-secondary)]">
                  Toggle light or dark mode for this browser
                </p>
              </div>
              <ThemeToggle />
            </div>
            <div className="flex items-center justify-between border-t border-[var(--border-color)] pt-3">
              <div className="flex items-center gap-2">
                <Server className="h-4 w-4 text-emerald-500" aria-hidden="true" />
                <span className="text-[var(--text-secondary)]">Auth Mode</span>
              </div>
              <Badge variant="success">HTTP Session + CSRF</Badge>
            </div>
          </CardContent>
        </Card>
      </div>

      <Dialog
        open={confirmRemoveOpen}
        onClose={() => setConfirmRemoveOpen(false)}
        title="Remove Custom Favicon"
        description="Are you sure you want to remove the custom favicon? The website will immediately revert to the default favicon."
        maxWidthClass="max-w-md"
      >
        <div className="flex justify-end gap-2 pt-2">
          <Button
            type="button"
            variant="outline"
            disabled={removing}
            onClick={() => setConfirmRemoveOpen(false)}
          >
            Cancel
          </Button>
          <Button
            type="button"
            variant="danger"
            loading={removing}
            onClick={handleConfirmRemove}
          >
            Remove Favicon
          </Button>
        </div>
      </Dialog>
    </div>
  );
}
