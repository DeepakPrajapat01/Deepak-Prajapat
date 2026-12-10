"use client";

import {
  CheckCircle2,
  ExternalLink,
  Eye,
  FileText,
  Image as ImageIcon,
  Pencil,
  Plus,
  RotateCcw,
  Save,
  Trash2,
  Upload,
  User,
} from "lucide-react";
import { useCallback, useEffect, useMemo, useState } from "react";
import { MediaPickerModal } from "@/components/admin/MediaPickerModal";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card, CardContent, CardHeader } from "@/components/ui/Card";
import { Dialog } from "@/components/ui/Dialog";
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/Feedback";
import { Input, Select, Textarea } from "@/components/ui/FormFields";
import { useToast } from "@/components/ui/ToastProvider";
import {
  buildAdminMediaContentUrl,
  createAdminSocialLink,
  deleteAdminSocialLink,
  getAdminProfile,
  listAdminResumes,
  listAdminSocialLinks,
  selectAdminResume,
  updateAdminProfile,
  updateAdminSocialLink,
  uploadAdminMedia,
  uploadAdminResume,
} from "@/lib/api/admin-client";
import { ApiError } from "@/lib/api/http-client";
import { buildPublicResumeUrl } from "@/lib/api/media-urls";
import { formatDate, formatFileSize, getInitials } from "@/lib/format";
import type {
  AdminMediaResponse,
  AdminResumeResponse,
  AdminSocialLinkResponse,
  PortraitMode,
} from "@/types";

const INITIAL_SHORT_BIO_DRAFT =
  "I'm a Computer Science engineering student and software developer interested in building reliable, scalable, and user-focused applications. I enjoy working across backend engineering, full-stack development, and modern application architecture. I focus on solving real problems and writing maintainable code.";

interface ProfileSnapshot {
  fullName: string;
  headline: string;
  shortBio: string;
  longBio: string;
  locationDisplay: string;
  availabilityStatus: string;
  availabilityMessage: string;
  publicEmail: string;
  portraitMediaId: string | null;
  portraitMode: PortraitMode;
}

const EMPTY_SNAPSHOT: ProfileSnapshot = {
  fullName: "",
  headline: "",
  shortBio: INITIAL_SHORT_BIO_DRAFT,
  longBio: "",
  locationDisplay: "",
  availabilityStatus: "AVAILABLE",
  availabilityMessage: "",
  publicEmail: "",
  portraitMediaId: null,
  portraitMode: "STOCK",
};

export default function AdminProfilePage() {
  const { toast } = useToast();
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Profile fields
  const [savedSnapshot, setSavedSnapshot] = useState<ProfileSnapshot>(EMPTY_SNAPSHOT);
  const [fullName, setFullName] = useState(EMPTY_SNAPSHOT.fullName);
  const [headline, setHeadline] = useState(EMPTY_SNAPSHOT.headline);
  const [shortBio, setShortBio] = useState(EMPTY_SNAPSHOT.shortBio);
  const [longBio, setLongBio] = useState(EMPTY_SNAPSHOT.longBio);
  const [locationDisplay, setLocationDisplay] = useState(EMPTY_SNAPSHOT.locationDisplay);
  const [availabilityStatus, setAvailabilityStatus] = useState(EMPTY_SNAPSHOT.availabilityStatus);
  const [availabilityMessage, setAvailabilityMessage] = useState(EMPTY_SNAPSHOT.availabilityMessage);
  const [publicEmail, setPublicEmail] = useState(EMPTY_SNAPSHOT.publicEmail);
  const [portraitMediaId, setPortraitMediaId] = useState<string | null>(EMPTY_SNAPSHOT.portraitMediaId);
  const [portraitMode, setPortraitMode] = useState<PortraitMode>(EMPTY_SNAPSHOT.portraitMode);

  const [bioTab, setBioTab] = useState<"edit" | "preview">("edit");
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [savingProfile, setSavingProfile] = useState(false);

  // Portrait upload & picker
  const [uploadingPortrait, setUploadingPortrait] = useState(false);
  const [portraitPickerOpen, setPortraitPickerOpen] = useState(false);

  // Social Links
  const [socialLinks, setSocialLinks] = useState<AdminSocialLinkResponse[]>([]);
  const [socialDialogOpen, setSocialDialogOpen] = useState(false);
  const [editingSocial, setEditingSocial] = useState<AdminSocialLinkResponse | null>(null);
  const [socialPlatform, setSocialPlatform] = useState("");
  const [socialLabel, setSocialLabel] = useState("");
  const [socialUrl, setSocialUrl] = useState("");
  const [socialOrder, setSocialOrder] = useState(0);
  const [socialVisible, setSocialVisible] = useState(true);
  const [savingSocial, setSavingSocial] = useState(false);

  // Resumes
  const [resumes, setResumes] = useState<AdminResumeResponse[]>([]);
  const [resumeLabel, setResumeLabel] = useState("");
  const [uploadingResume, setUploadingResume] = useState(false);

  const applySnapshot = useCallback((snap: ProfileSnapshot) => {
    setFullName(snap.fullName);
    setHeadline(snap.headline);
    setShortBio(snap.shortBio);
    setLongBio(snap.longBio);
    setLocationDisplay(snap.locationDisplay);
    setAvailabilityStatus(snap.availabilityStatus);
    setAvailabilityMessage(snap.availabilityMessage);
    setPublicEmail(snap.publicEmail);
    setPortraitMediaId(snap.portraitMediaId);
    setPortraitMode(snap.portraitMode);
    setFieldErrors({});
  }, []);

  const loadAll = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [linksData, resumesData] = await Promise.all([
        listAdminSocialLinks(),
        listAdminResumes(),
      ]);
      setSocialLinks(linksData);
      setResumes(resumesData);

      try {
        const profile = await getAdminProfile();
        const resolvedMode: PortraitMode =
          profile.portraitMode ?? (profile.portraitMediaId ? "UPLOADED" : "STOCK");
        const snap: ProfileSnapshot = {
          fullName: profile.fullName,
          headline: profile.headline,
          shortBio: profile.shortBio,
          longBio: profile.longBio,
          locationDisplay: profile.locationDisplay ?? "",
          availabilityStatus: profile.availabilityStatus,
          availabilityMessage: profile.availabilityMessage ?? "",
          publicEmail: profile.publicEmail ?? "",
          portraitMediaId: profile.portraitMediaId ?? null,
          portraitMode: resolvedMode,
        };
        setSavedSnapshot(snap);
        applySnapshot(snap);
      } catch (err) {
        if (err instanceof ApiError && err.status === 404) {
          setSavedSnapshot(EMPTY_SNAPSHOT);
          applySnapshot(EMPTY_SNAPSHOT);
        } else {
          throw err;
        }
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to load profile data.");
    } finally {
      setLoading(false);
    }
  }, [applySnapshot]);

  useEffect(() => {
    void Promise.resolve().then(() => loadAll());
  }, [loadAll]);

  const hasUnsavedChanges = useMemo(() => {
    return (
      fullName !== savedSnapshot.fullName ||
      headline !== savedSnapshot.headline ||
      shortBio !== savedSnapshot.shortBio ||
      longBio !== savedSnapshot.longBio ||
      locationDisplay !== savedSnapshot.locationDisplay ||
      availabilityStatus !== savedSnapshot.availabilityStatus ||
      availabilityMessage !== savedSnapshot.availabilityMessage ||
      publicEmail !== savedSnapshot.publicEmail ||
      portraitMediaId !== savedSnapshot.portraitMediaId ||
      portraitMode !== savedSnapshot.portraitMode
    );
  }, [
    fullName,
    headline,
    shortBio,
    longBio,
    locationDisplay,
    availabilityStatus,
    availabilityMessage,
    publicEmail,
    portraitMediaId,
    portraitMode,
    savedSnapshot,
  ]);

  async function persistPortraitChange(
    nextMediaId: string | null,
    nextMode: PortraitMode,
    actionLabel: string,
  ): Promise<boolean> {
    if (
      !savedSnapshot.fullName.trim() ||
      !savedSnapshot.headline.trim() ||
      !savedSnapshot.shortBio.trim() ||
      !savedSnapshot.longBio.trim()
    ) {
      return false;
    }

    const updated = await updateAdminProfile({
      fullName: savedSnapshot.fullName.trim(),
      headline: savedSnapshot.headline.trim(),
      shortBio: savedSnapshot.shortBio.trim(),
      longBio: savedSnapshot.longBio.trim(),
      locationDisplay: savedSnapshot.locationDisplay.trim() || null,
      availabilityStatus: savedSnapshot.availabilityStatus,
      availabilityMessage: savedSnapshot.availabilityMessage.trim() || null,
      publicEmail: savedSnapshot.publicEmail.trim() || null,
      portraitMediaId: nextMode === "UPLOADED" ? nextMediaId : null,
      portraitMode: nextMode,
    });

    const persistedMediaId = updated.portraitMediaId ?? null;
    const persistedMode = updated.portraitMode ?? nextMode;
    setPortraitMediaId(persistedMediaId);
    setPortraitMode(persistedMode);
    setSavedSnapshot((prev) => ({
      ...prev,
      portraitMediaId: persistedMediaId,
      portraitMode: persistedMode,
    }));
    toast({
      title: actionLabel,
      description: "Your profile portrait update is now live on the public site.",
      variant: "success",
    });
    return true;
  }

  async function handlePortraitUpload(event: React.ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0];
    if (!file) return;

    if (!["image/jpeg", "image/png", "image/webp"].includes(file.type)) {
      toast({
        title: "Unsupported image format",
        description: "Please upload a JPEG, PNG, or WebP portrait image.",
        variant: "error",
      });
      event.target.value = "";
      return;
    }
    if (file.size > 5 * 1024 * 1024) {
      toast({
        title: "Image too large",
        description: "Portrait images must be 5 MB or smaller.",
        variant: "error",
      });
      event.target.value = "";
      return;
    }

    setUploadingPortrait(true);
    try {
      const uploaded = await uploadAdminMedia({
        file,
        purpose: "IMAGE",
        visibility: "PUBLIC",
        title: fullName.trim() ? `${fullName.trim()} Portrait` : "Profile Portrait",
        altText: fullName.trim() ? `${fullName.trim()} portrait` : "Profile portrait",
      });
      setPortraitMediaId(uploaded.id);
      setPortraitMode("UPLOADED");
      const persisted = await persistPortraitChange(
        uploaded.id,
        "UPLOADED",
        "Portrait uploaded & published",
      );
      if (!persisted) {
        toast({
          title: "Portrait uploaded",
          description: "Preview updated. Click Save Profile to publish it to the homepage.",
          variant: "success",
        });
      }
    } catch (err) {
      toast({
        title: "Portrait upload failed",
        description: err instanceof ApiError ? err.detail : "Could not upload image.",
        variant: "error",
      });
    } finally {
      setUploadingPortrait(false);
      event.target.value = "";
    }
  }

  async function handleSelectPortraitFromLibrary(media: AdminMediaResponse) {
    setPortraitMediaId(media.id);
    setPortraitMode("UPLOADED");
    try {
      const persisted = await persistPortraitChange(
        media.id,
        "UPLOADED",
        "Portrait updated & published",
      );
      if (!persisted) {
        toast({
          title: "Portrait selected",
          description: "Preview updated. Click Save Profile to apply changes.",
          variant: "info",
        });
      }
    } catch (err) {
      toast({
        title: "Failed to publish portrait",
        description: err instanceof ApiError ? err.detail : "Could not update profile.",
        variant: "error",
      });
    }
  }

  async function handleRemovePortrait() {
    setPortraitMediaId(null);
    setPortraitMode("NONE");
    try {
      const persisted = await persistPortraitChange(
        null,
        "NONE",
        "Portrait removed",
      );
      if (!persisted) {
        toast({
          title: "Portrait removed",
          description: "Your initials placeholder will be shown after saving.",
          variant: "info",
        });
      }
    } catch (err) {
      toast({
        title: "Failed to remove portrait",
        description: err instanceof ApiError ? err.detail : "Could not update profile.",
        variant: "error",
      });
    }
  }

  async function handleUseStockPortrait() {
    setPortraitMediaId(null);
    setPortraitMode("STOCK");
    try {
      const persisted = await persistPortraitChange(
        null,
        "STOCK",
        "Stock portrait restored",
      );
      if (!persisted) {
        toast({
          title: "Temporary stock portrait selected",
          description: "Click Save Profile to apply changes.",
          variant: "info",
        });
      }
    } catch (err) {
      toast({
        title: "Failed to restore stock portrait",
        description: err instanceof ApiError ? err.detail : "Could not update profile.",
        variant: "error",
      });
    }
  }

  async function handleSaveProfile(e: React.FormEvent) {
    e.preventDefault();
    const nextErrors: Record<string, string> = {};
    if (!fullName.trim()) nextErrors.fullName = "Full name is required.";
    if (!headline.trim()) nextErrors.headline = "Headline is required.";
    if (!shortBio.trim()) {
      nextErrors.shortBio = "Short bio is required.";
    } else if (shortBio.trim().length > 500) {
      nextErrors.shortBio = "Short bio must not exceed 500 characters.";
    }
    if (!longBio.trim()) {
      nextErrors.longBio = "Detailed biography is required.";
    } else if (longBio.trim().length > 20000) {
      nextErrors.longBio = "Detailed biography must not exceed 20,000 characters.";
    }
    if (publicEmail.trim() && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(publicEmail.trim())) {
      nextErrors.publicEmail = "Please enter a valid email address.";
    }

    if (Object.keys(nextErrors).length > 0) {
      setFieldErrors(nextErrors);
      setBioTab("edit");
      toast({
        title: "Please check required fields",
        description: "Fix the highlighted validation errors before saving.",
        variant: "error",
      });
      return;
    }

    setFieldErrors({});
    setSavingProfile(true);
    try {
      const updated = await updateAdminProfile({
        fullName: fullName.trim(),
        headline: headline.trim(),
        shortBio: shortBio.trim(),
        longBio: longBio.trim(),
        locationDisplay: locationDisplay.trim() || null,
        availabilityStatus,
        availabilityMessage: availabilityMessage.trim() || null,
        publicEmail: publicEmail.trim() || null,
        portraitMediaId: portraitMode === "UPLOADED" ? portraitMediaId : null,
        portraitMode,
      });

      const nextSnapshot: ProfileSnapshot = {
        fullName: updated.fullName,
        headline: updated.headline,
        shortBio: updated.shortBio,
        longBio: updated.longBio,
        locationDisplay: updated.locationDisplay ?? "",
        availabilityStatus: updated.availabilityStatus,
        availabilityMessage: updated.availabilityMessage ?? "",
        publicEmail: updated.publicEmail ?? "",
        portraitMediaId: updated.portraitMediaId ?? null,
        portraitMode: updated.portraitMode ?? portraitMode,
      };
      setSavedSnapshot(nextSnapshot);
      applySnapshot(nextSnapshot);
      toast({
        title: "Profile saved",
        description: "Your portrait and biography are now live on the public site.",
        variant: "success",
      });
    } catch (err) {
      if (err instanceof ApiError && err.fieldErrors) {
        setFieldErrors(err.fieldErrors);
      }
      toast({
        title: "Failed to save profile",
        description: err instanceof ApiError ? err.detail : "Check required fields.",
        variant: "error",
      });
    } finally {
      setSavingProfile(false);
    }
  }

  function openNewSocial() {
    setEditingSocial(null);
    setSocialPlatform("");
    setSocialLabel("");
    setSocialUrl("");
    setSocialOrder(socialLinks.length);
    setSocialVisible(true);
    setSocialDialogOpen(true);
  }

  function openEditSocial(link: AdminSocialLinkResponse) {
    setEditingSocial(link);
    setSocialPlatform(link.platform);
    setSocialLabel(link.label);
    setSocialUrl(link.url);
    setSocialOrder(link.displayOrder);
    setSocialVisible(link.visible);
    setSocialDialogOpen(true);
  }

  async function handleSaveSocial(e: React.FormEvent) {
    e.preventDefault();
    setSavingSocial(true);
    try {
      const payload = {
        platform: socialPlatform,
        label: socialLabel,
        url: socialUrl,
        displayOrder: Number(socialOrder) || 0,
        visible: socialVisible,
      };
      if (editingSocial) {
        await updateAdminSocialLink(editingSocial.id, payload);
        toast({ title: "Social link updated", variant: "success" });
      } else {
        await createAdminSocialLink(payload);
        toast({ title: "Social link added", variant: "success" });
      }
      setSocialDialogOpen(false);
      setSocialLinks(await listAdminSocialLinks());
    } catch (err) {
      toast({
        title: "Failed to save social link",
        description: err instanceof ApiError ? err.detail : "Please check your inputs.",
        variant: "error",
      });
    } finally {
      setSavingSocial(false);
    }
  }

  async function handleDeleteSocial(id: string) {
    try {
      await deleteAdminSocialLink(id);
      toast({ title: "Social link deleted", variant: "info" });
      setSocialLinks(await listAdminSocialLinks());
    } catch (err) {
      toast({
        title: "Delete failed",
        description: err instanceof ApiError ? err.detail : "Could not delete social link.",
        variant: "error",
      });
    }
  }

  async function handleResumeUpload(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0];
    if (!file) return;
    if (file.type !== "application/pdf") {
      toast({
        title: "Invalid file type",
        description: "Resume must be a PDF file.",
        variant: "error",
      });
      return;
    }
    if (file.size > 10 * 1024 * 1024) {
      toast({
        title: "File too large",
        description: "Resume PDF must be 10 MB or smaller.",
        variant: "error",
      });
      return;
    }

    setUploadingResume(true);
    try {
      await uploadAdminResume(file, resumeLabel);
      setResumeLabel("");
      setResumes(await listAdminResumes());
      toast({ title: "Resume uploaded", variant: "success" });
    } catch (err) {
      toast({
        title: "Resume upload failed",
        description: err instanceof ApiError ? err.detail : "Could not upload resume.",
        variant: "error",
      });
    } finally {
      setUploadingResume(false);
      e.target.value = "";
    }
  }

  async function handleSelectResume(id: string) {
    try {
      await selectAdminResume(id);
      setResumes(await listAdminResumes());
      toast({ title: "Active public resume updated", variant: "success" });
    } catch (err) {
      toast({
        title: "Selection failed",
        description: err instanceof ApiError ? err.detail : "Could not activate resume.",
        variant: "error",
      });
    }
  }

  if (loading) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-12 w-1/3" />
        <Skeleton className="h-96 w-full" />
      </div>
    );
  }

  if (error) {
    return <ErrorState description={error} onRetry={loadAll} />;
  }

  const uploadedPortraitPreviewUrl =
    portraitMode === "UPLOADED" && portraitMediaId
      ? buildAdminMediaContentUrl(portraitMediaId)
      : null;

  return (
    <div className="space-y-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-[var(--text-primary)]">
            Profile, Portrait &amp; Biography
          </h1>
          <p className="mt-1 text-sm text-[var(--text-secondary)]">
            Manage your portrait, short &amp; detailed biography, availability, resume, and social links.
          </p>
        </div>
        {hasUnsavedChanges ? (
          <Badge variant="warning">Unsaved changes</Badge>
        ) : null}
      </div>

      <form onSubmit={handleSaveProfile} noValidate className="space-y-8">
        {/* Profile Photograph Management */}
        <Card>
          <CardHeader className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 className="text-base font-semibold text-[var(--text-primary)]">
                Profile Photograph
              </h2>
              <p className="text-xs text-[var(--text-secondary)]">
                Displayed in the homepage hero section. Stored in your S3-compatible Media Library.
              </p>
            </div>
            {portraitMode === "UPLOADED" && portraitMediaId ? (
              <Badge variant="success">Personal Portrait Active</Badge>
            ) : portraitMode === "STOCK" ? (
              <Badge variant="warning">Temporary Stock Portrait</Badge>
            ) : (
              <Badge variant="neutral">Removed (Initials Placeholder)</Badge>
            )}
          </CardHeader>
          <CardContent>
            <div className="flex flex-col gap-6 sm:flex-row sm:items-start">
              {/* Preview Frame */}
              <div className="w-44 shrink-0 overflow-hidden rounded-xl border border-[var(--border-color)] bg-[var(--bg-primary)] p-1.5">
                {uploadedPortraitPreviewUrl ? (
                  <div className="aspect-[4/5] w-full overflow-hidden rounded-lg bg-[var(--bg-muted)]">
                    {/* eslint-disable-next-line @next/next/no-img-element */}
                    <img
                      src={uploadedPortraitPreviewUrl}
                      alt={fullName ? `${fullName} portrait preview` : "Portrait preview"}
                      className="h-full w-full object-cover object-top"
                    />
                  </div>
                ) : portraitMode === "STOCK" ? (
                  <div className="aspect-[4/5] w-full overflow-hidden rounded-lg bg-[var(--bg-muted)]">
                    {/* eslint-disable-next-line @next/next/no-img-element */}
                    <img
                      src="/images/temporary-portrait.jpg"
                      alt="Temporary developer stock portrait"
                      className="h-full w-full object-cover object-top"
                    />
                  </div>
                ) : (
                  <div className="flex aspect-[4/5] w-full flex-col items-center justify-center rounded-lg border border-dashed border-[var(--border-color)] bg-[var(--bg-muted)]/60">
                    <span className="font-mono text-2xl font-semibold text-[var(--text-primary)]">
                      {getInitials(fullName || "Portfolio")}
                    </span>
                    <span className="mt-1 text-[11px] text-[var(--text-secondary)]">
                      No portrait
                    </span>
                  </div>
                )}
              </div>

              {/* Controls & Status */}
              <div className="flex-1 space-y-4">
                {portraitMode === "STOCK" ? (
                  <div className="rounded-lg border border-amber-500/25 bg-amber-500/8 px-4 py-3 text-xs leading-relaxed text-amber-800 dark:text-amber-300">
                    <strong>Temporary stock image active:</strong> This stock photograph is a temporary placeholder and is not presented as your personal identity. Upload your own portrait below when ready.
                  </div>
                ) : portraitMode === "NONE" ? (
                  <div className="rounded-lg border border-[var(--border-color)] bg-[var(--bg-primary)] px-4 py-3 text-xs leading-relaxed text-[var(--text-secondary)]">
                    Portrait removed. The homepage will display a neutral initials placeholder until you upload or select an image.
                  </div>
                ) : (
                  <div className="rounded-lg border border-emerald-500/25 bg-emerald-500/8 px-4 py-3 text-xs leading-relaxed text-emerald-800 dark:text-emerald-300">
                    Your uploaded personal portrait is selected (Media ID:{" "}
                    <span className="font-mono">{portraitMediaId}</span>).
                  </div>
                )}

                <div className="flex flex-wrap items-center gap-2.5">
                  <label className="inline-flex h-9 cursor-pointer items-center gap-2 rounded-lg bg-[var(--accent-primary)] px-4 text-xs font-medium text-white transition-colors hover:bg-[var(--accent-primary-hover)]">
                    <Upload className="h-3.5 w-3.5" aria-hidden="true" />
                    <span>
                      {uploadingPortrait
                        ? "Uploading..."
                        : portraitMode === "UPLOADED"
                          ? "Replace Portrait"
                          : "Upload Portrait"}
                    </span>
                    <input
                      type="file"
                      accept="image/jpeg,image/png,image/webp"
                      disabled={uploadingPortrait}
                      onChange={handlePortraitUpload}
                      className="sr-only"
                    />
                  </label>

                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    onClick={() => setPortraitPickerOpen(true)}
                  >
                    <ImageIcon className="h-3.5 w-3.5" aria-hidden="true" />
                    Choose from Media Library
                  </Button>

                  {portraitMode !== "NONE" ? (
                    <Button
                      type="button"
                      variant="ghost"
                      size="sm"
                      className="text-rose-600 hover:bg-rose-500/10 dark:text-rose-400"
                      onClick={handleRemovePortrait}
                    >
                      <Trash2 className="h-3.5 w-3.5" aria-hidden="true" />
                      Remove Portrait
                    </Button>
                  ) : (
                    <Button
                      type="button"
                      variant="ghost"
                      size="sm"
                      onClick={handleUseStockPortrait}
                    >
                      <User className="h-3.5 w-3.5" aria-hidden="true" />
                      Use Temporary Stock
                    </Button>
                  )}
                </div>

                <p className="text-xs text-[var(--text-secondary)]">
                  Recommended: 4:5 portrait ratio (e.g. 800×1000 px), JPEG/PNG/WebP, max 5 MB.
                </p>
              </div>
            </div>
          </CardContent>
        </Card>

        {/* Personal Information & Biography */}
        <Card>
          <CardHeader className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 className="text-base font-semibold text-[var(--text-primary)]">
                Personal Information &amp; Biography
              </h2>
              <p className="text-xs text-[var(--text-secondary)]">
                Short bio appears in the Homepage Hero; Detailed biography appears on the About page.
              </p>
            </div>
            <div className="inline-flex rounded-lg border border-[var(--border-color)] bg-[var(--bg-primary)] p-0.5">
              <button
                type="button"
                onClick={() => setBioTab("edit")}
                className={`inline-flex items-center gap-1.5 rounded-md px-3 py-1 text-xs font-medium transition-colors ${
                  bioTab === "edit"
                    ? "bg-[var(--bg-card)] text-[var(--text-primary)] shadow-xs"
                    : "text-[var(--text-secondary)] hover:text-[var(--text-primary)]"
                }`}
              >
                <Pencil className="h-3 w-3" aria-hidden="true" />
                Edit
              </button>
              <button
                type="button"
                onClick={() => setBioTab("preview")}
                className={`inline-flex items-center gap-1.5 rounded-md px-3 py-1 text-xs font-medium transition-colors ${
                  bioTab === "preview"
                    ? "bg-[var(--bg-card)] text-[var(--text-primary)] shadow-xs"
                    : "text-[var(--text-secondary)] hover:text-[var(--text-primary)]"
                }`}
              >
                <Eye className="h-3 w-3" aria-hidden="true" />
                Preview
              </button>
            </div>
          </CardHeader>

          <CardContent className="space-y-5">
            {bioTab === "edit" ? (
              <>
                <div className="grid gap-4 sm:grid-cols-2">
                  <Input
                    id="profile-fullName"
                    label="Full Name"
                    required
                    value={fullName}
                    onChange={(e) => setFullName(e.target.value)}
                    error={fieldErrors.fullName}
                  />
                  <Input
                    id="profile-headline"
                    label="Professional Headline"
                    required
                    placeholder="Software Engineer · Backend & Full-Stack"
                    value={headline}
                    onChange={(e) => setHeadline(e.target.value)}
                    error={fieldErrors.headline}
                  />
                </div>

                <div className="grid gap-4 sm:grid-cols-3">
                  <Select
                    id="profile-availabilityStatus"
                    label="Availability Status"
                    required
                    value={availabilityStatus}
                    onChange={(e) => setAvailabilityStatus(e.target.value)}
                  >
                    <option value="AVAILABLE">Available</option>
                    <option value="OPEN_TO_OPPORTUNITIES">Open to Opportunities</option>
                    <option value="BUSY">Busy / Limited</option>
                    <option value="NOT_AVAILABLE">Not Available</option>
                  </Select>
                  <Input
                    id="profile-location"
                    label="Location"
                    placeholder="Bengaluru, India / Remote"
                    value={locationDisplay}
                    onChange={(e) => setLocationDisplay(e.target.value)}
                  />
                  <Input
                    id="profile-email"
                    label="Public Email"
                    type="email"
                    placeholder="you@domain.com"
                    value={publicEmail}
                    onChange={(e) => setPublicEmail(e.target.value)}
                    error={fieldErrors.publicEmail}
                  />
                </div>

                <Input
                  id="profile-availabilityMessage"
                  label="Availability Message"
                  placeholder="Open to software engineering roles and backend collaborations"
                  value={availabilityMessage}
                  onChange={(e) => setAvailabilityMessage(e.target.value)}
                />

                <div>
                  <Textarea
                    id="profile-shortBio"
                    label="Short Bio (Homepage Hero)"
                    required
                    rows={3}
                    maxLength={500}
                    value={shortBio}
                    onChange={(e) => setShortBio(e.target.value)}
                    error={fieldErrors.shortBio}
                  />
                  <p className="mt-1 text-right font-mono text-[11px] text-[var(--text-secondary)]">
                    {shortBio.length} / 500
                  </p>
                </div>

                <div>
                  <Textarea
                    id="profile-longBio"
                    label="Detailed Biography (About Page)"
                    required
                    rows={8}
                    maxLength={20000}
                    placeholder="Describe your software engineering interests, backend and full-stack experience, technologies you work with, architectural approach, and engineering goals..."
                    value={longBio}
                    onChange={(e) => setLongBio(e.target.value)}
                    error={fieldErrors.longBio}
                  />
                  <p className="mt-1 text-right font-mono text-[11px] text-[var(--text-secondary)]">
                    {longBio.length} / 20000
                  </p>
                </div>
              </>
            ) : (
              <div className="space-y-6 rounded-xl border border-[var(--border-color)] bg-[var(--bg-primary)] p-6">
                <div>
                  <p className="font-mono text-[11px] font-medium tracking-wider text-[var(--accent-primary)] uppercase">
                    Homepage Hero Preview
                  </p>
                  <h3 className="mt-2 text-2xl font-bold text-[var(--text-primary)]">
                    {fullName || "Your Name"}
                  </h3>
                  <p className="text-sm font-medium text-[var(--accent-primary)]">
                    {headline || "Your Headline"}
                  </p>
                  <p className="mt-3 max-w-xl text-sm leading-relaxed text-[var(--text-secondary)]">
                    {shortBio || "No short bio entered yet."}
                  </p>
                </div>

                <div className="border-t border-[var(--border-color)] pt-5">
                  <p className="font-mono text-[11px] font-medium tracking-wider text-[var(--accent-primary)] uppercase">
                    About Page Detailed Biography Preview
                  </p>
                  <div className="mt-3 max-w-[65ch] whitespace-pre-line text-sm leading-relaxed text-[var(--text-secondary)]">
                    {longBio || "No detailed biography entered yet."}
                  </div>
                </div>
              </div>
            )}

            <div className="flex flex-wrap items-center gap-3 border-t border-[var(--border-color)] pt-4">
              <Button type="submit" loading={savingProfile}>
                <Save className="h-4 w-4" aria-hidden="true" />
                Save Changes
              </Button>
              {hasUnsavedChanges ? (
                <Button
                  type="button"
                  variant="outline"
                  onClick={() => {
                    applySnapshot(savedSnapshot);
                    toast({ title: "Unsaved changes discarded", variant: "info" });
                  }}
                >
                  <RotateCcw className="h-3.5 w-3.5" aria-hidden="true" />
                  Cancel Unsaved Changes
                </Button>
              ) : null}
            </div>
          </CardContent>
        </Card>
      </form>

      {/* Resume Management */}
      <Card>
        <CardHeader className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h2 className="text-base font-semibold text-[var(--text-primary)]">
              Resume Versions (PDF)
            </h2>
            <p className="text-xs text-[var(--text-secondary)]">
              Upload PDF versions and choose which one is served at /api/v1/public/resume
            </p>
          </div>
          <a
            href={buildPublicResumeUrl()}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex items-center gap-1.5 text-xs font-medium text-[var(--accent-primary)] hover:underline"
          >
            Preview Active Resume
            <ExternalLink className="h-3.5 w-3.5" aria-hidden="true" />
          </a>
        </CardHeader>
        <CardContent className="space-y-5">
          <div className="flex flex-col gap-3 rounded-xl border border-dashed border-[var(--border-color)] bg-[var(--bg-primary)] p-4 sm:flex-row sm:items-end">
            <div className="flex-1">
              <Input
                id="resume-version-label"
                label="Version Label (Optional)"
                placeholder="e.g. 2026-Q4 Backend"
                value={resumeLabel}
                onChange={(e) => setResumeLabel(e.target.value)}
              />
            </div>
            <label className="inline-flex h-9 cursor-pointer items-center justify-center gap-2 rounded-lg bg-[var(--accent-primary)] px-4 text-xs font-medium text-white transition-colors hover:bg-[var(--accent-primary-hover)]">
              <Upload className="h-3.5 w-3.5" aria-hidden="true" />
              <span>{uploadingResume ? "Uploading..." : "Upload PDF"}</span>
              <input
                type="file"
                accept="application/pdf"
                disabled={uploadingResume}
                onChange={handleResumeUpload}
                className="sr-only"
              />
            </label>
          </div>

          {resumes.length === 0 ? (
            <EmptyState
              icon={<FileText className="h-6 w-6" aria-hidden="true" />}
              title="No resumes uploaded"
              description="Upload a PDF resume above to enable the public Download Resume button."
            />
          ) : (
            <div className="divide-y divide-[var(--border-color)] rounded-xl border border-[var(--border-color)]">
              {resumes.map((res) => (
                <div
                  key={res.id}
                  className="flex flex-wrap items-center justify-between gap-4 p-4"
                >
                  <div className="min-w-0">
                    <div className="flex items-center gap-2">
                      <p className="truncate text-sm font-semibold text-[var(--text-primary)]">
                        {res.versionLabel || res.originalFilename}
                      </p>
                      {res.isCurrentPublic ? (
                        <Badge variant="success">
                          <CheckCircle2 className="h-3 w-3" aria-hidden="true" />
                          Active Public
                        </Badge>
                      ) : null}
                    </div>
                    <p className="mt-0.5 text-xs text-[var(--text-secondary)]">
                      {res.originalFilename} · {formatFileSize(res.fileSizeBytes)} · Uploaded{" "}
                      {formatDate(res.createdAt)}
                    </p>
                  </div>
                  {!res.isCurrentPublic ? (
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => handleSelectResume(res.id)}
                    >
                      Set as Active
                    </Button>
                  ) : null}
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>

      {/* Social Links */}
      <Card>
        <CardHeader className="flex items-center justify-between">
          <div>
            <h2 className="text-base font-semibold text-[var(--text-primary)]">
              Social Links
            </h2>
            <p className="text-xs text-[var(--text-secondary)]">
              Displayed in the Hero, About, Contact, and Footer sections
            </p>
          </div>
          <Button size="sm" onClick={openNewSocial}>
            <Plus className="h-4 w-4" aria-hidden="true" />
            Add Link
          </Button>
        </CardHeader>
        <CardContent>
          {socialLinks.length === 0 ? (
            <EmptyState
              title="No social links yet"
              description="Add GitHub, LinkedIn, or other developer profiles."
            />
          ) : (
            <div className="divide-y divide-[var(--border-color)]">
              {socialLinks.map((link) => (
                <div
                  key={link.id}
                  className="flex flex-wrap items-center justify-between gap-4 py-3.5 first:pt-0 last:pb-0"
                >
                  <div className="min-w-0">
                    <div className="flex items-center gap-2">
                      <span className="text-sm font-semibold text-[var(--text-primary)]">
                        {link.label}
                      </span>
                      <Badge variant="default">{link.platform}</Badge>
                      {!link.visible ? <Badge variant="warning">Hidden</Badge> : null}
                    </div>
                    <p className="truncate text-xs text-[var(--text-secondary)]">
                      {link.url}
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={() => openEditSocial(link)}
                    >
                      <Pencil className="h-3.5 w-3.5" aria-hidden="true" />
                      Edit
                    </Button>
                    <Button
                      variant="ghost"
                      size="sm"
                      className="text-rose-600 hover:bg-rose-500/10 dark:text-rose-400"
                      onClick={() => handleDeleteSocial(link.id)}
                    >
                      <Trash2 className="h-3.5 w-3.5" aria-hidden="true" />
                      Delete
                    </Button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>

      <MediaPickerModal
        open={portraitPickerOpen}
        onClose={() => setPortraitPickerOpen(false)}
        selectedId={portraitMediaId}
        onSelect={handleSelectPortraitFromLibrary}
      />

      <Dialog
        open={socialDialogOpen}
        onClose={() => setSocialDialogOpen(false)}
        title={editingSocial ? "Edit Social Link" : "Add Social Link"}
        maxWidthClass="max-w-lg"
      >
        <form onSubmit={handleSaveSocial} className="space-y-4">
          <Input
            id="social-platform"
            label="Platform"
            required
            placeholder="GitHub, LinkedIn, X, Website"
            value={socialPlatform}
            onChange={(e) => setSocialPlatform(e.target.value)}
          />
          <Input
            id="social-label"
            label="Display Label"
            required
            placeholder="GitHub"
            value={socialLabel}
            onChange={(e) => setSocialLabel(e.target.value)}
          />
          <Input
            id="social-url"
            label="URL"
            type="url"
            required
            placeholder="https://github.com/username"
            value={socialUrl}
            onChange={(e) => setSocialUrl(e.target.value)}
          />
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <Input
              id="social-order"
              label="Display Order"
              type="number"
              min={0}
              value={socialOrder}
              onChange={(e) => setSocialOrder(Number(e.target.value))}
            />
            <div className="flex items-end pb-2">
              <label className="inline-flex cursor-pointer items-center gap-2 text-sm text-[var(--text-primary)]">
                <input
                  type="checkbox"
                  checked={socialVisible}
                  onChange={(e) => setSocialVisible(e.target.checked)}
                  className="h-4 w-4 accent-[var(--accent-primary)]"
                />
                Visible publicly
              </label>
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button
              variant="outline"
              onClick={() => setSocialDialogOpen(false)}
            >
              Cancel
            </Button>
            <Button type="submit" loading={savingSocial}>
              Save Link
            </Button>
          </div>
        </form>
      </Dialog>
    </div>
  );
}
