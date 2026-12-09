"use client";

import { CheckCircle2, ExternalLink, FileText, Pencil, Plus, Save, Trash2, Upload } from "lucide-react";
import { useCallback, useEffect, useState } from "react";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card, CardContent, CardHeader } from "@/components/ui/Card";
import { Dialog } from "@/components/ui/Dialog";
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/Feedback";
import { Input, Select, Textarea } from "@/components/ui/FormFields";
import { useToast } from "@/components/ui/ToastProvider";
import {
  createAdminSocialLink,
  deleteAdminSocialLink,
  getAdminProfile,
  listAdminResumes,
  listAdminSocialLinks,
  selectAdminResume,
  updateAdminProfile,
  updateAdminSocialLink,
  uploadAdminResume,
} from "@/lib/api/admin-client";
import { ApiError } from "@/lib/api/http-client";
import { buildPublicResumeUrl } from "@/lib/api/media-urls";
import { formatDate, formatFileSize } from "@/lib/format";
import type { AdminResumeResponse, AdminSocialLinkResponse } from "@/types";

export default function AdminProfilePage() {
  const { toast } = useToast();
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Profile fields
  const [fullName, setFullName] = useState("");
  const [headline, setHeadline] = useState("");
  const [shortBio, setShortBio] = useState("");
  const [longBio, setLongBio] = useState("");
  const [locationDisplay, setLocationDisplay] = useState("");
  const [availabilityStatus, setAvailabilityStatus] = useState("AVAILABLE");
  const [availabilityMessage, setAvailabilityMessage] = useState("");
  const [publicEmail, setPublicEmail] = useState("");
  const [savingProfile, setSavingProfile] = useState(false);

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
        setFullName(profile.fullName);
        setHeadline(profile.headline);
        setShortBio(profile.shortBio);
        setLongBio(profile.longBio);
        setLocationDisplay(profile.locationDisplay ?? "");
        setAvailabilityStatus(profile.availabilityStatus);
        setAvailabilityMessage(profile.availabilityMessage ?? "");
        setPublicEmail(profile.publicEmail ?? "");
      } catch (err) {
        // 404 is valid when profile has not been created yet
        if (!(err instanceof ApiError && err.status === 404)) {
          throw err;
        }
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to load profile data.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void Promise.resolve().then(() => loadAll());
  }, [loadAll]);

  async function handleSaveProfile(e: React.FormEvent) {
    e.preventDefault();
    setSavingProfile(true);
    try {
      await updateAdminProfile({
        fullName,
        headline,
        shortBio,
        longBio,
        locationDisplay: locationDisplay.trim() || null,
        availabilityStatus,
        availabilityMessage: availabilityMessage.trim() || null,
        publicEmail: publicEmail.trim() || null,
      });
      toast({ title: "Profile updated", variant: "success" });
    } catch (err) {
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

  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-[var(--text-primary)]">
          Profile, Social Links &amp; Resume
        </h1>
        <p className="mt-1 text-sm text-[var(--text-secondary)]">
          Manage your public developer identity, availability, social profiles, and downloadable PDF resume.
        </p>
      </div>

      {/* Profile Form */}
      <Card>
        <CardHeader>
          <h2 className="text-base font-bold text-[var(--text-primary)]">
            Developer Profile
          </h2>
        </CardHeader>
        <CardContent>
          <form onSubmit={handleSaveProfile} className="space-y-5">
            <div className="grid gap-4 sm:grid-cols-2">
              <Input
                id="profile-fullName"
                label="Full Name"
                required
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
              />
              <Input
                id="profile-headline"
                label="Designation / Headline"
                required
                placeholder="Senior Full-Stack & Backend Engineer"
                value={headline}
                onChange={(e) => setHeadline(e.target.value)}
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
                placeholder="San Francisco, CA / Remote"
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
              />
            </div>

            <Input
              id="profile-availabilityMessage"
              label="Availability Message"
              placeholder="Open to Senior Backend or Staff Full-Stack roles"
              value={availabilityMessage}
              onChange={(e) => setAvailabilityMessage(e.target.value)}
            />

            <Textarea
              id="profile-shortBio"
              label="Short Bio (Hero)"
              required
              rows={2}
              value={shortBio}
              onChange={(e) => setShortBio(e.target.value)}
            />

            <Textarea
              id="profile-longBio"
              label="Long Bio (About Section)"
              required
              rows={6}
              value={longBio}
              onChange={(e) => setLongBio(e.target.value)}
            />

            <Button type="submit" loading={savingProfile}>
              <Save className="h-4 w-4" aria-hidden="true" />
              Save Profile
            </Button>
          </form>
        </CardContent>
      </Card>

      {/* Resume Management */}
      <Card>
        <CardHeader className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h2 className="text-base font-bold text-[var(--text-primary)]">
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
            className="inline-flex items-center gap-1.5 text-xs font-semibold text-[#635BFF] hover:underline dark:text-[#9D97FF]"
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
            <label className="inline-flex h-10 cursor-pointer items-center justify-center gap-2 rounded-xl bg-[#635BFF] px-5 text-sm font-semibold text-white hover:bg-[#5249F5]">
              <Upload className="h-4 w-4" aria-hidden="true" />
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
            <h2 className="text-base font-bold text-[var(--text-primary)]">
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
          <div className="grid grid-cols-2 gap-4">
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
                  className="h-4 w-4 accent-[#635BFF]"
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
