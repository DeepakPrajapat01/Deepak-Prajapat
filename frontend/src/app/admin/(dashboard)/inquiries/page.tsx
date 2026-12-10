"use client";

import { Archive, Check, Inbox, MessageSquarePlus, Search } from "lucide-react";
import { useCallback, useEffect, useState } from "react";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card, CardContent } from "@/components/ui/Card";
import { Dialog } from "@/components/ui/Dialog";
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/Feedback";
import { Select, Textarea } from "@/components/ui/FormFields";
import { useToast } from "@/components/ui/ToastProvider";
import {
  addAdminInquiryNote,
  getAdminInquiryDetail,
  listAdminInquiries,
  updateAdminInquiry,
} from "@/lib/api/admin-client";
import { ApiError } from "@/lib/api/http-client";
import { formatDate } from "@/lib/format";
import type {
  AdminInquiryDetailResponse,
  AdminInquirySummaryResponse,
  InquiryPriority,
  InquiryStatus,
} from "@/types";

const ALLOWED_TRANSITIONS: Record<InquiryStatus, InquiryStatus[]> = {
  NEW: ["NEW", "CONTACTED", "IN_DISCUSSION", "CONVERTED", "REJECTED", "ARCHIVED"],
  CONTACTED: ["CONTACTED", "IN_DISCUSSION", "CONVERTED", "REJECTED", "ARCHIVED"],
  IN_DISCUSSION: ["IN_DISCUSSION", "CONTACTED", "CONVERTED", "REJECTED", "ARCHIVED"],
  CONVERTED: ["CONVERTED", "ARCHIVED"],
  REJECTED: ["REJECTED", "ARCHIVED"],
  ARCHIVED: ["ARCHIVED", "NEW"],
};

export default function AdminInquiriesPage() {
  const { toast } = useToast();
  const [inquiries, setInquiries] = useState<AdminInquirySummaryResponse[]>([]);
  const [statusFilter, setStatusFilter] = useState<InquiryStatus | "ALL">("ALL");
  const [search, setSearch] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [detail, setDetail] = useState<AdminInquiryDetailResponse | null>(null);
  const [noteText, setNoteText] = useState("");
  const [addingNote, setAddingNote] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await listAdminInquiries({
        page: 0,
        size: 50,
        status: statusFilter === "ALL" ? undefined : statusFilter,
        search: search.trim() || undefined,
      });
      setInquiries(res.content);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to load inquiries.");
    } finally {
      setLoading(false);
    }
  }, [statusFilter, search]);

  useEffect(() => {
    void Promise.resolve().then(() => load());
  }, [load]);

  async function openInquiry(id: string) {
    try {
      const res = await getAdminInquiryDetail(id);
      setDetail(res);
      setNoteText("");
    } catch (err) {
      toast({
        title: "Could not load inquiry",
        description: err instanceof ApiError ? err.detail : "Try again.",
        variant: "error",
      });
    }
  }

  async function handleUpdateStatus(
    id: string,
    status?: InquiryStatus,
    priority?: InquiryPriority,
  ) {
    try {
      const updated = await updateAdminInquiry(id, { status, priority });
      setDetail(updated);
      toast({ title: "Inquiry updated", variant: "success" });
      await load();
    } catch (err) {
      toast({
        title: "Update failed",
        description: err instanceof ApiError ? err.detail : "Invalid status transition.",
        variant: "error",
      });
    }
  }

  async function handleAddNote(e: React.FormEvent) {
    e.preventDefault();
    if (!detail || !noteText.trim()) return;
    setAddingNote(true);
    try {
      await addAdminInquiryNote(detail.id, noteText.trim());
      setNoteText("");
      setDetail(await getAdminInquiryDetail(detail.id));
      toast({ title: "Note added", variant: "success" });
    } catch (err) {
      toast({
        title: "Failed to add note",
        description: err instanceof ApiError ? err.detail : "Could not save note.",
        variant: "error",
      });
    } finally {
      setAddingNote(false);
    }
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-[var(--text-primary)]">
          Contact Inquiries
        </h1>
        <p className="mt-1 text-sm text-[var(--text-secondary)]">
          Review incoming messages, update status/priority, and record private follow-up notes.
        </p>
      </div>

      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex flex-wrap gap-2">
          {(["ALL", "NEW", "CONTACTED", "IN_DISCUSSION", "CONVERTED", "ARCHIVED"] as const).map(
            (s) => (
              <button
                key={s}
                type="button"
                onClick={() => setStatusFilter(s)}
                className={`rounded-md px-3 py-1.5 text-xs font-medium transition-colors ${
                  statusFilter === s
                    ? "bg-[var(--accent-primary)] text-white"
                    : "border border-[var(--border-color)] bg-[var(--bg-card)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]"
                }`}
              >
                {s === "ALL" ? "All" : s.replace(/_/g, " ")}
              </button>
            ),
          )}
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
            placeholder="Search sender or subject..."
            aria-label="Search inquiries"
            className="w-full rounded-lg border border-[var(--border-color)] bg-[var(--bg-card)] py-2 pr-3 pl-9 text-sm text-[var(--text-primary)] focus:border-[var(--accent-primary)] focus:outline-none"
          />
        </div>
      </div>

      {loading ? (
        <div className="space-y-3">
          <Skeleton className="h-24" />
          <Skeleton className="h-24" />
        </div>
      ) : error ? (
        <ErrorState description={error} onRetry={load} />
      ) : inquiries.length === 0 ? (
        <EmptyState
          icon={<Inbox className="h-6 w-6" aria-hidden="true" />}
          title="No inquiries match this filter"
          description="Incoming messages from the public /contact page appear here."
        />
      ) : (
        <div className="space-y-3">
          {inquiries.map((inq) => (
            <Card key={inq.id} className="transition-colors hover:border-[var(--accent-primary)]/40">
              <CardContent className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
                <button
                  type="button"
                  onClick={() => openInquiry(inq.id)}
                  className="min-w-0 flex-1 text-left"
                >
                  <div className="flex flex-wrap items-center gap-2">
                    <h2 className="text-sm font-bold text-[var(--text-primary)]">
                      {inq.subject}
                    </h2>
                    <Badge variant={inq.status === "NEW" ? "warning" : "default"}>
                      {inq.status.replace(/_/g, " ")}
                    </Badge>
                    <Badge variant="cyan">{inq.inquiryType}</Badge>
                    {inq.priority === "HIGH" ? (
                      <Badge variant="danger">HIGH</Badge>
                    ) : null}
                  </div>
                  <p className="mt-1 text-xs text-[var(--text-secondary)]">
                    From <strong className="text-[var(--text-primary)]">{inq.name}</strong> (
                    {inq.email}){inq.company ? ` · ${inq.company}` : ""} ·{" "}
                    {formatDate(inq.submittedAt)}
                  </p>
                </button>

                <div className="flex shrink-0 flex-wrap items-center gap-2">
                  {inq.status === "NEW" ? (
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => handleUpdateStatus(inq.id, "CONTACTED")}
                    >
                      <Check className="h-3.5 w-3.5" aria-hidden="true" />
                      Mark Read / Contacted
                    </Button>
                  ) : null}
                  {inq.status !== "ARCHIVED" ? (
                    <Button
                      variant="ghost"
                      size="sm"
                      title="Archive inquiry"
                      onClick={() => handleUpdateStatus(inq.id, "ARCHIVED")}
                    >
                      <Archive className="h-3.5 w-3.5" aria-hidden="true" />
                    </Button>
                  ) : null}
                  <Button variant="primary" size="sm" onClick={() => openInquiry(inq.id)}>
                    Read
                  </Button>
                </div>
              </CardContent>
            </Card>
          ))}
        </div>
      )}

      <Dialog
        open={Boolean(detail)}
        onClose={() => setDetail(null)}
        title={detail?.subject ?? "Inquiry Details"}
        description={
          detail
            ? `${detail.name} (${detail.email})${detail.company ? ` · ${detail.company}` : ""}`
            : undefined
        }
        maxWidthClass="max-w-2xl"
      >
        {detail ? (
          <div className="space-y-6">
            <div className="rounded-xl border border-[var(--border-color)] bg-[var(--bg-primary)] p-4">
              <p className="whitespace-pre-line text-sm leading-relaxed text-[var(--text-primary)]">
                {detail.message}
              </p>
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <Select
                id="inq-status"
                label="Status"
                value={detail.status}
                onChange={(e) =>
                  handleUpdateStatus(detail.id, e.target.value as InquiryStatus, undefined)
                }
              >
                {ALLOWED_TRANSITIONS[detail.status].map((s) => (
                  <option key={s} value={s}>
                    {s.replace(/_/g, " ")}
                  </option>
                ))}
              </Select>
              <Select
                id="inq-priority"
                label="Priority"
                value={detail.priority}
                onChange={(e) =>
                  handleUpdateStatus(detail.id, undefined, e.target.value as InquiryPriority)
                }
              >
                <option value="LOW">LOW</option>
                <option value="NORMAL">NORMAL</option>
                <option value="HIGH">HIGH</option>
              </Select>
            </div>

            <div className="space-y-3 border-t border-[var(--border-color)] pt-4">
              <h3 className="text-xs font-semibold uppercase tracking-wide text-[var(--text-primary)]">
                Private Admin Notes ({detail.notes.length})
              </h3>
              {detail.notes.length > 0 ? (
                <div className="space-y-2">
                  {detail.notes.map((n) => (
                    <div
                      key={n.id}
                      className="rounded-xl border border-[var(--border-color)] bg-[var(--bg-primary)] p-3 text-xs"
                    >
                      <p className="text-[var(--text-primary)]">{n.note}</p>
                      <p className="mt-1 text-[11px] text-[var(--text-secondary)]">
                        {formatDate(n.createdAt)}
                      </p>
                    </div>
                  ))}
                </div>
              ) : null}

              <form onSubmit={handleAddNote} className="space-y-2">
                <Textarea
                  id="inq-note"
                  label="Add Private Note"
                  rows={2}
                  placeholder="Record call summary or follow-up reminder..."
                  value={noteText}
                  onChange={(e) => setNoteText(e.target.value)}
                />
                <Button type="submit" size="sm" loading={addingNote}>
                  <MessageSquarePlus className="h-3.5 w-3.5" aria-hidden="true" />
                  Add Note
                </Button>
              </form>
            </div>
          </div>
        ) : null}
      </Dialog>
    </div>
  );
}
