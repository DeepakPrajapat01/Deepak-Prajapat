"use client";

import { Cpu, Pencil, Plus, Trash2 } from "lucide-react";
import { useCallback, useEffect, useMemo, useState } from "react";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card, CardContent, CardHeader } from "@/components/ui/Card";
import { Dialog } from "@/components/ui/Dialog";
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/Feedback";
import { Input } from "@/components/ui/FormFields";
import { useToast } from "@/components/ui/ToastProvider";
import {
  createAdminSkill,
  deleteAdminSkill,
  listAdminSkills,
  updateAdminSkill,
} from "@/lib/api/admin-client";
import { ApiError } from "@/lib/api/http-client";
import type { AdminSkillResponse } from "@/types";

export default function AdminSkillsPage() {
  const { toast } = useToast();
  const [skills, setSkills] = useState<AdminSkillResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [dialogOpen, setDialogOpen] = useState(false);
  const [editing, setEditing] = useState<AdminSkillResponse | null>(null);
  const [name, setName] = useState("");
  const [category, setCategory] = useState("");
  const [proficiencyLabel, setProficiencyLabel] = useState("");
  const [displayOrder, setDisplayOrder] = useState(0);
  const [visible, setVisible] = useState(true);
  const [saving, setSaving] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      setSkills(await listAdminSkills());
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to load skills.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void Promise.resolve().then(() => load());
  }, [load]);

  const grouped = useMemo(() => {
    const map = new Map<string, AdminSkillResponse[]>();
    for (const s of [...skills].sort((a, b) => a.displayOrder - b.displayOrder)) {
      const list = map.get(s.category) ?? [];
      list.push(s);
      map.set(s.category, list);
    }
    return Array.from(map.entries());
  }, [skills]);

  function openNew() {
    setEditing(null);
    setName("");
    setCategory("");
    setProficiencyLabel("");
    setDisplayOrder(skills.length);
    setVisible(true);
    setDialogOpen(true);
  }

  function openEdit(skill: AdminSkillResponse) {
    setEditing(skill);
    setName(skill.name);
    setCategory(skill.category);
    setProficiencyLabel(skill.proficiencyLabel ?? "");
    setDisplayOrder(skill.displayOrder);
    setVisible(skill.visible);
    setDialogOpen(true);
  }

  async function handleSave(e: React.FormEvent) {
    e.preventDefault();
    setSaving(true);
    try {
      const payload = {
        name,
        category,
        proficiencyLabel: proficiencyLabel.trim() || null,
        displayOrder: Number(displayOrder) || 0,
        visible,
      };
      if (editing) {
        await updateAdminSkill(editing.id, payload);
        toast({ title: "Skill updated", variant: "success" });
      } else {
        await createAdminSkill(payload);
        toast({ title: "Skill added", variant: "success" });
      }
      setDialogOpen(false);
      await load();
    } catch (err) {
      toast({
        title: "Save failed",
        description: err instanceof ApiError ? err.detail : "Could not save skill.",
        variant: "error",
      });
    } finally {
      setSaving(false);
    }
  }

  async function handleDelete(id: string) {
    try {
      await deleteAdminSkill(id);
      toast({ title: "Skill deleted", variant: "info" });
      await load();
    } catch (err) {
      toast({
        title: "Delete failed",
        description: err instanceof ApiError ? err.detail : "Could not delete skill.",
        variant: "error",
      });
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-[var(--text-primary)]">
            Skills Management
          </h1>
          <p className="mt-1 text-sm text-[var(--text-secondary)]">
            Organize technologies by category, proficiency, and display order.
          </p>
        </div>
        <Button onClick={openNew}>
          <Plus className="h-4 w-4" aria-hidden="true" />
          Add Skill
        </Button>
      </div>

      {loading ? (
        <div className="grid gap-4 md:grid-cols-2">
          <Skeleton className="h-48" />
          <Skeleton className="h-48" />
        </div>
      ) : error ? (
        <ErrorState description={error} onRetry={load} />
      ) : skills.length === 0 ? (
        <EmptyState
          icon={<Cpu className="h-6 w-6" aria-hidden="true" />}
          title="No skills added yet"
          description="Add your backend, frontend, database, and DevOps skills."
          action={
            <Button onClick={openNew}>
              <Plus className="h-4 w-4" aria-hidden="true" />
              Add First Skill
            </Button>
          }
        />
      ) : (
        <div className="grid gap-5 md:grid-cols-2">
          {grouped.map(([cat, items]) => (
            <Card key={cat}>
              <CardHeader className="flex items-center justify-between">
                <h2 className="text-sm font-bold text-[var(--text-primary)]">{cat}</h2>
                <Badge variant="default">{items.length}</Badge>
              </CardHeader>
              <CardContent className="divide-y divide-[var(--border-color)]">
                {items.map((skill) => (
                  <div
                    key={skill.id}
                    className="flex items-center justify-between gap-3 py-3 first:pt-0 last:pb-0"
                  >
                    <div className="min-w-0">
                      <div className="flex items-center gap-2">
                        <span className="text-sm font-semibold text-[var(--text-primary)]">
                          {skill.name}
                        </span>
                        {skill.proficiencyLabel ? (
                          <Badge variant="cyan">{skill.proficiencyLabel}</Badge>
                        ) : null}
                        {!skill.visible ? <Badge variant="warning">Hidden</Badge> : null}
                      </div>
                      <p className="text-[11px] text-[var(--text-secondary)]">
                        Order: {skill.displayOrder}
                      </p>
                    </div>
                    <div className="flex items-center gap-1">
                      <Button variant="ghost" size="sm" onClick={() => openEdit(skill)}>
                        <Pencil className="h-3.5 w-3.5" aria-hidden="true" />
                      </Button>
                      <Button
                        variant="ghost"
                        size="sm"
                        className="text-rose-600 hover:bg-rose-500/10 dark:text-rose-400"
                        onClick={() => handleDelete(skill.id)}
                      >
                        <Trash2 className="h-3.5 w-3.5" aria-hidden="true" />
                      </Button>
                    </div>
                  </div>
                ))}
              </CardContent>
            </Card>
          ))}
        </div>
      )}

      <Dialog
        open={dialogOpen}
        onClose={() => setDialogOpen(false)}
        title={editing ? "Edit Skill" : "Add Skill"}
        maxWidthClass="max-w-md"
      >
        <form onSubmit={handleSave} className="space-y-4">
          <Input
            id="skill-name"
            label="Skill Name"
            required
            placeholder="Java 23, Next.js, PostgreSQL"
            value={name}
            onChange={(e) => setName(e.target.value)}
          />
          <Input
            id="skill-category"
            label="Category"
            required
            placeholder="Backend, Frontend, Cloud & DevOps"
            value={category}
            onChange={(e) => setCategory(e.target.value)}
          />
          <Input
            id="skill-proficiency"
            label="Proficiency Label"
            placeholder="Expert, Advanced, Production"
            value={proficiencyLabel}
            onChange={(e) => setProficiencyLabel(e.target.value)}
          />
          <div className="grid grid-cols-2 gap-4">
            <Input
              id="skill-order"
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
                  checked={visible}
                  onChange={(e) => setVisible(e.target.checked)}
                  className="h-4 w-4 accent-[var(--accent-primary)]"
                />
                Visible
              </label>
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="outline" onClick={() => setDialogOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" loading={saving}>
              Save Skill
            </Button>
          </div>
        </form>
      </Dialog>
    </div>
  );
}
