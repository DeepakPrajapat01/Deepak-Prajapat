"use client";

import { Briefcase, GraduationCap, Pencil, Plus, Trash2 } from "lucide-react";
import { useCallback, useEffect, useState } from "react";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card, CardContent } from "@/components/ui/Card";
import { Dialog } from "@/components/ui/Dialog";
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/Feedback";
import { Input, Textarea } from "@/components/ui/FormFields";
import { useToast } from "@/components/ui/ToastProvider";
import {
  createAdminEducation,
  createAdminExperience,
  deleteAdminEducation,
  deleteAdminExperience,
  listAdminEducation,
  listAdminExperience,
  updateAdminEducation,
  updateAdminExperience,
} from "@/lib/api/admin-client";
import { ApiError } from "@/lib/api/http-client";
import { formatMonthYear } from "@/lib/format";
import type { AdminEducationResponse, AdminExperienceResponse } from "@/types";

export default function AdminExperiencePage() {
  const { toast } = useToast();
  const [tab, setTab] = useState<"experience" | "education">("experience");
  const [experience, setExperience] = useState<AdminExperienceResponse[]>([]);
  const [education, setEducation] = useState<AdminEducationResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Experience Modal
  const [expOpen, setExpOpen] = useState(false);
  const [editingExp, setEditingExp] = useState<AdminExperienceResponse | null>(null);
  const [organization, setOrganization] = useState("");
  const [role, setRole] = useState("");
  const [location, setLocation] = useState("");
  const [expStart, setExpStart] = useState("");
  const [expEnd, setExpEnd] = useState("");
  const [expDesc, setExpDesc] = useState("");
  const [expOrder, setExpOrder] = useState(0);
  const [expVisible, setExpVisible] = useState(true);
  const [savingExp, setSavingExp] = useState(false);

  // Education Modal
  const [eduOpen, setEduOpen] = useState(false);
  const [editingEdu, setEditingEdu] = useState<AdminEducationResponse | null>(null);
  const [institution, setInstitution] = useState("");
  const [qualification, setQualification] = useState("");
  const [fieldOfStudy, setFieldOfStudy] = useState("");
  const [eduStart, setEduStart] = useState("");
  const [eduEnd, setEduEnd] = useState("");
  const [eduDesc, setEduDesc] = useState("");
  const [eduOrder, setEduOrder] = useState(0);
  const [eduVisible, setEduVisible] = useState(true);
  const [savingEdu, setSavingEdu] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [expData, eduData] = await Promise.all([
        listAdminExperience(),
        listAdminEducation(),
      ]);
      setExperience(expData);
      setEducation(eduData);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to load timeline records.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void Promise.resolve().then(() => load());
  }, [load]);

  function openNewExp() {
    setEditingExp(null);
    setOrganization("");
    setRole("");
    setLocation("");
    setExpStart("");
    setExpEnd("");
    setExpDesc("");
    setExpOrder(experience.length);
    setExpVisible(true);
    setExpOpen(true);
  }

  function openEditExp(item: AdminExperienceResponse) {
    setEditingExp(item);
    setOrganization(item.organization);
    setRole(item.role);
    setLocation(item.location ?? "");
    setExpStart(item.startDate);
    setExpEnd(item.endDate ?? "");
    setExpDesc(item.description);
    setExpOrder(item.displayOrder);
    setExpVisible(item.visible);
    setExpOpen(true);
  }

  async function handleSaveExp(e: React.FormEvent) {
    e.preventDefault();
    setSavingExp(true);
    try {
      const payload = {
        organization,
        role,
        location: location.trim() || null,
        startDate: expStart,
        endDate: expEnd.trim() || null,
        description: expDesc,
        displayOrder: Number(expOrder) || 0,
        visible: expVisible,
      };
      if (editingExp) {
        await updateAdminExperience(editingExp.id, payload);
        toast({ title: "Experience updated", variant: "success" });
      } else {
        await createAdminExperience(payload);
        toast({ title: "Experience added", variant: "success" });
      }
      setExpOpen(false);
      await load();
    } catch (err) {
      toast({
        title: "Save failed",
        description: err instanceof ApiError ? err.detail : "Check dates and required fields.",
        variant: "error",
      });
    } finally {
      setSavingExp(false);
    }
  }

  async function handleDeleteExp(id: string) {
    try {
      await deleteAdminExperience(id);
      toast({ title: "Experience deleted", variant: "info" });
      await load();
    } catch (err) {
      toast({
        title: "Delete failed",
        description: err instanceof ApiError ? err.detail : "Could not delete entry.",
        variant: "error",
      });
    }
  }

  function openNewEdu() {
    setEditingEdu(null);
    setInstitution("");
    setQualification("");
    setFieldOfStudy("");
    setEduStart("");
    setEduEnd("");
    setEduDesc("");
    setEduOrder(education.length);
    setEduVisible(true);
    setEduOpen(true);
  }

  function openEditEdu(item: AdminEducationResponse) {
    setEditingEdu(item);
    setInstitution(item.institution);
    setQualification(item.qualification);
    setFieldOfStudy(item.fieldOfStudy);
    setEduStart(item.startDate);
    setEduEnd(item.endDate ?? "");
    setEduDesc(item.description ?? "");
    setEduOrder(item.displayOrder);
    setEduVisible(item.visible);
    setEduOpen(true);
  }

  async function handleSaveEdu(e: React.FormEvent) {
    e.preventDefault();
    setSavingEdu(true);
    try {
      const payload = {
        institution,
        qualification,
        fieldOfStudy,
        startDate: eduStart,
        endDate: eduEnd.trim() || null,
        description: eduDesc.trim() || null,
        displayOrder: Number(eduOrder) || 0,
        visible: eduVisible,
      };
      if (editingEdu) {
        await updateAdminEducation(editingEdu.id, payload);
        toast({ title: "Education updated", variant: "success" });
      } else {
        await createAdminEducation(payload);
        toast({ title: "Education added", variant: "success" });
      }
      setEduOpen(false);
      await load();
    } catch (err) {
      toast({
        title: "Save failed",
        description: err instanceof ApiError ? err.detail : "Check dates and required fields.",
        variant: "error",
      });
    } finally {
      setSavingEdu(false);
    }
  }

  async function handleDeleteEdu(id: string) {
    try {
      await deleteAdminEducation(id);
      toast({ title: "Education deleted", variant: "info" });
      await load();
    } catch (err) {
      toast({
        title: "Delete failed",
        description: err instanceof ApiError ? err.detail : "Could not delete entry.",
        variant: "error",
      });
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-[var(--text-primary)]">
            Experience &amp; Education
          </h1>
          <p className="mt-1 text-sm text-[var(--text-secondary)]">
            Manage your professional work timeline and academic background.
          </p>
        </div>

        <Button onClick={tab === "experience" ? openNewExp : openNewEdu}>
          <Plus className="h-4 w-4" aria-hidden="true" />
          {tab === "experience" ? "Add Experience" : "Add Education"}
        </Button>
      </div>

      <div className="flex gap-2 border-b border-[var(--border-color)]">
        <button
          type="button"
          onClick={() => setTab("experience")}
          className={`inline-flex items-center gap-2 border-b-2 px-4 py-2.5 text-sm font-semibold transition-colors ${
            tab === "experience"
              ? "border-[var(--accent-primary)] text-[var(--accent-primary)]"
              : "border-transparent text-[var(--text-secondary)] hover:text-[var(--text-primary)]"
          }`}
        >
          <Briefcase className="h-4 w-4" aria-hidden="true" />
          Experience ({experience.length})
        </button>
        <button
          type="button"
          onClick={() => setTab("education")}
          className={`inline-flex items-center gap-2 border-b-2 px-4 py-2.5 text-sm font-semibold transition-colors ${
            tab === "education"
              ? "border-[var(--accent-primary)] text-[var(--accent-primary)]"
              : "border-transparent text-[var(--text-secondary)] hover:text-[var(--text-primary)]"
          }`}
        >
          <GraduationCap className="h-4 w-4" aria-hidden="true" />
          Education ({education.length})
        </button>
      </div>

      {loading ? (
        <div className="space-y-4">
          <Skeleton className="h-28" />
          <Skeleton className="h-28" />
        </div>
      ) : error ? (
        <ErrorState description={error} onRetry={load} />
      ) : tab === "experience" ? (
        experience.length === 0 ? (
          <EmptyState
            icon={<Briefcase className="h-6 w-6" aria-hidden="true" />}
            title="No experience entries yet"
            description="Add your roles, organizations, and key achievements."
            action={
              <Button onClick={openNewExp}>
                <Plus className="h-4 w-4" aria-hidden="true" />
                Add Experience
              </Button>
            }
          />
        ) : (
          <div className="space-y-4">
            {experience.map((item) => (
              <Card key={item.id}>
                <CardContent className="flex flex-col justify-between gap-4 sm:flex-row sm:items-start">
                  <div className="space-y-1.5">
                    <div className="flex flex-wrap items-center gap-2">
                      <h2 className="text-base font-bold text-[var(--text-primary)]">
                        {item.role}
                      </h2>
                      <Badge variant="cyan">
                        {formatMonthYear(item.startDate)} – {formatMonthYear(item.endDate)}
                      </Badge>
                      {!item.visible ? <Badge variant="warning">Hidden</Badge> : null}
                    </div>
                    <p className="text-sm font-medium text-[var(--accent-primary)]">
                      {item.organization}
                      {item.location ? ` · ${item.location}` : ""}
                    </p>
                    <p className="whitespace-pre-line text-sm text-[var(--text-secondary)]">
                      {item.description}
                    </p>
                  </div>
                  <div className="flex shrink-0 items-center gap-2">
                    <Button variant="outline" size="sm" onClick={() => openEditExp(item)}>
                      <Pencil className="h-3.5 w-3.5" aria-hidden="true" />
                      Edit
                    </Button>
                    <Button
                      variant="ghost"
                      size="sm"
                      className="text-rose-600 hover:bg-rose-500/10 dark:text-rose-400"
                      onClick={() => handleDeleteExp(item.id)}
                    >
                      <Trash2 className="h-3.5 w-3.5" aria-hidden="true" />
                    </Button>
                  </div>
                </CardContent>
              </Card>
            ))}
          </div>
        )
      ) : education.length === 0 ? (
        <EmptyState
          icon={<GraduationCap className="h-6 w-6" aria-hidden="true" />}
          title="No education entries yet"
          description="Add your degrees, certifications, or academic programs."
          action={
            <Button onClick={openNewEdu}>
              <Plus className="h-4 w-4" aria-hidden="true" />
              Add Education
            </Button>
          }
        />
      ) : (
        <div className="space-y-4">
          {education.map((item) => (
            <Card key={item.id}>
              <CardContent className="flex flex-col justify-between gap-4 sm:flex-row sm:items-start">
                <div className="space-y-1.5">
                  <div className="flex flex-wrap items-center gap-2">
                    <h2 className="text-base font-bold text-[var(--text-primary)]">
                      {item.qualification} — {item.fieldOfStudy}
                    </h2>
                    <Badge variant="default">
                      {formatMonthYear(item.startDate)} – {formatMonthYear(item.endDate)}
                    </Badge>
                    {!item.visible ? <Badge variant="warning">Hidden</Badge> : null}
                  </div>
                  <p className="text-sm font-medium text-[var(--accent-primary)]">
                    {item.institution}
                  </p>
                  {item.description ? (
                    <p className="text-sm text-[var(--text-secondary)]">
                      {item.description}
                    </p>
                  ) : null}
                </div>
                <div className="flex shrink-0 items-center gap-2">
                  <Button variant="outline" size="sm" onClick={() => openEditEdu(item)}>
                    <Pencil className="h-3.5 w-3.5" aria-hidden="true" />
                    Edit
                  </Button>
                  <Button
                    variant="ghost"
                    size="sm"
                    className="text-rose-600 hover:bg-rose-500/10 dark:text-rose-400"
                    onClick={() => handleDeleteEdu(item.id)}
                  >
                    <Trash2 className="h-3.5 w-3.5" aria-hidden="true" />
                  </Button>
                </div>
              </CardContent>
            </Card>
          ))}
        </div>
      )}

      {/* Experience Dialog */}
      <Dialog
        open={expOpen}
        onClose={() => setExpOpen(false)}
        title={editingExp ? "Edit Experience" : "Add Experience"}
      >
        <form onSubmit={handleSaveExp} className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-2">
            <Input
              id="exp-org"
              label="Organization"
              required
              value={organization}
              onChange={(e) => setOrganization(e.target.value)}
            />
            <Input
              id="exp-role"
              label="Job Title / Role"
              required
              value={role}
              onChange={(e) => setRole(e.target.value)}
            />
          </div>
          <div className="grid gap-4 sm:grid-cols-3">
            <Input
              id="exp-location"
              label="Location"
              placeholder="Remote / City"
              value={location}
              onChange={(e) => setLocation(e.target.value)}
            />
            <Input
              id="exp-start"
              label="Start Date"
              type="date"
              required
              value={expStart}
              onChange={(e) => setExpStart(e.target.value)}
            />
            <Input
              id="exp-end"
              label="End Date"
              type="date"
              hint="Leave empty if current"
              value={expEnd}
              onChange={(e) => setExpEnd(e.target.value)}
            />
          </div>
          <Textarea
            id="exp-desc"
            label="Description & Achievements"
            required
            rows={5}
            hint="Use separate lines for bulleted achievements."
            value={expDesc}
            onChange={(e) => setExpDesc(e.target.value)}
          />
          <div className="grid grid-cols-2 gap-4">
            <Input
              id="exp-order"
              label="Display Order"
              type="number"
              min={0}
              value={expOrder}
              onChange={(e) => setExpOrder(Number(e.target.value))}
            />
            <div className="flex items-end pb-2">
              <label className="inline-flex cursor-pointer items-center gap-2 text-sm text-[var(--text-primary)]">
                <input
                  type="checkbox"
                  checked={expVisible}
                  onChange={(e) => setExpVisible(e.target.checked)}
                  className="h-4 w-4 accent-[var(--accent-primary)]"
                />
                Visible publicly
              </label>
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="outline" onClick={() => setExpOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" loading={savingExp}>
              Save Experience
            </Button>
          </div>
        </form>
      </Dialog>

      {/* Education Dialog */}
      <Dialog
        open={eduOpen}
        onClose={() => setEduOpen(false)}
        title={editingEdu ? "Edit Education" : "Add Education"}
      >
        <form onSubmit={handleSaveEdu} className="space-y-4">
          <Input
            id="edu-inst"
            label="Institution"
            required
            value={institution}
            onChange={(e) => setInstitution(e.target.value)}
          />
          <div className="grid gap-4 sm:grid-cols-2">
            <Input
              id="edu-qual"
              label="Qualification / Degree"
              required
              placeholder="B.S., M.S., Certificate"
              value={qualification}
              onChange={(e) => setQualification(e.target.value)}
            />
            <Input
              id="edu-field"
              label="Field of Study"
              required
              placeholder="Computer Science"
              value={fieldOfStudy}
              onChange={(e) => setFieldOfStudy(e.target.value)}
            />
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <Input
              id="edu-start"
              label="Start Date"
              type="date"
              required
              value={eduStart}
              onChange={(e) => setEduStart(e.target.value)}
            />
            <Input
              id="edu-end"
              label="End Date"
              type="date"
              value={eduEnd}
              onChange={(e) => setEduEnd(e.target.value)}
            />
          </div>
          <Textarea
            id="edu-desc"
            label="Description"
            rows={3}
            value={eduDesc}
            onChange={(e) => setEduDesc(e.target.value)}
          />
          <div className="grid grid-cols-2 gap-4">
            <Input
              id="edu-order"
              label="Display Order"
              type="number"
              min={0}
              value={eduOrder}
              onChange={(e) => setEduOrder(Number(e.target.value))}
            />
            <div className="flex items-end pb-2">
              <label className="inline-flex cursor-pointer items-center gap-2 text-sm text-[var(--text-primary)]">
                <input
                  type="checkbox"
                  checked={eduVisible}
                  onChange={(e) => setEduVisible(e.target.checked)}
                  className="h-4 w-4 accent-[var(--accent-primary)]"
                />
                Visible publicly
              </label>
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="outline" onClick={() => setEduOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" loading={savingEdu}>
              Save Education
            </Button>
          </div>
        </form>
      </Dialog>
    </div>
  );
}
