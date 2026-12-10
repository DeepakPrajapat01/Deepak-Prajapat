"use client";

import {
  ArrowRight,
  CheckCircle2,
  FileText,
  FolderKanban,
  Image as ImageIcon,
  Inbox,
  Plus,
  UserCircle,
} from "lucide-react";
import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { useAdminUser } from "@/components/admin/AdminShell";
import { Badge } from "@/components/ui/Badge";
import { Card, CardContent, CardHeader } from "@/components/ui/Card";
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/Feedback";
import {
  listAdminBlogPosts,
  listAdminInquiries,
  listAdminProjects,
} from "@/lib/api/admin-client";
import { formatDate } from "@/lib/format";
import type { AdminInquirySummaryResponse } from "@/types";

interface DashboardStats {
  totalProjects: number;
  publishedProjects: number;
  totalPosts: number;
  publishedPosts: number;
  newInquiries: number;
  recentInquiries: AdminInquirySummaryResponse[];
}

export default function AdminOverviewPage() {
  const user = useAdminUser();
  const [stats, setStats] = useState<DashboardStats | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [allProjects, pubProjects, allPosts, pubPosts, newInq] =
        await Promise.all([
          listAdminProjects({ page: 0, size: 1 }),
          listAdminProjects({ page: 0, size: 1, status: "PUBLISHED" }),
          listAdminBlogPosts({ page: 0, size: 1 }),
          listAdminBlogPosts({ page: 0, size: 1, status: "PUBLISHED" }),
          listAdminInquiries({ page: 0, size: 5, status: "NEW" }),
        ]);
      setStats({
        totalProjects: allProjects.totalElements,
        publishedProjects: pubProjects.totalElements,
        totalPosts: allPosts.totalElements,
        publishedPosts: pubPosts.totalElements,
        newInquiries: newInq.totalElements,
        recentInquiries: newInq.content,
      });
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to load dashboard metrics.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void Promise.resolve().then(() => load());
  }, [load]);

  const metricCards = stats
    ? [
        {
          label: "Total Projects",
          value: stats.totalProjects,
          sub: `${stats.publishedProjects} published`,
          icon: FolderKanban,
          href: "/admin/projects",
          color: "text-[var(--accent-primary)]",
        },
        {
          label: "Published Projects",
          value: stats.publishedProjects,
          sub: `${Math.max(0, stats.totalProjects - stats.publishedProjects)} draft/archived`,
          icon: CheckCircle2,
          href: "/admin/projects",
          color: "text-emerald-500",
        },
        {
          label: "Total Blog Posts",
          value: stats.totalPosts,
          sub: `${stats.publishedPosts} published`,
          icon: FileText,
          href: "/admin/blog",
          color: "text-[var(--accent-secondary)]",
        },
        {
          label: "Published Blog Posts",
          value: stats.publishedPosts,
          sub: `${Math.max(0, stats.totalPosts - stats.publishedPosts)} draft/archived`,
          icon: FileText,
          href: "/admin/blog",
          color: "text-emerald-500",
        },
        {
          label: "New Contact Inquiries",
          value: stats.newInquiries,
          sub: "Awaiting response",
          icon: Inbox,
          href: "/admin/inquiries",
          color: "text-amber-500",
        },
      ]
    : [];

  return (
    <div className="space-y-8">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-[var(--text-primary)] sm:text-3xl">
            Welcome back{user?.displayName ? `, ${user.displayName}` : ""}
          </h1>
          <p className="mt-1 text-sm text-[var(--text-secondary)]">
            Live overview of your portfolio content, media, and incoming inquiries.
          </p>
        </div>

        <div className="flex flex-wrap gap-2.5">
          <Link
            href="/admin/projects"
            className="inline-flex h-9 items-center gap-1.5 rounded-lg bg-[var(--accent-primary)] px-4 text-xs font-medium text-white transition-colors hover:bg-[var(--accent-primary-hover)]"
          >
            <Plus className="h-3.5 w-3.5" aria-hidden="true" />
            New Project
          </Link>
          <Link
            href="/admin/blog"
            className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-[var(--border-color)] bg-[var(--bg-card)] px-4 text-xs font-medium text-[var(--text-primary)] transition-colors hover:border-[var(--accent-primary)]/40"
          >
            <Plus className="h-3.5 w-3.5" aria-hidden="true" />
            New Post
          </Link>
        </div>
      </div>

      {loading ? (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-5">
          <Skeleton className="h-28" />
          <Skeleton className="h-28" />
          <Skeleton className="h-28" />
          <Skeleton className="h-28" />
          <Skeleton className="h-28" />
        </div>
      ) : error ? (
        <ErrorState description={error} onRetry={load} />
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-5">
          {metricCards.map((item) => {
            const Icon = item.icon;
            return (
              <Link
                key={item.label}
                href={item.href}
                className="group rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)] p-5 transition-colors hover:border-[var(--accent-primary)]/40"
              >
                <div className="flex items-center justify-between">
                  <span className="text-xs font-medium text-[var(--text-secondary)]">
                    {item.label}
                  </span>
                  <Icon className={`h-4 w-4 ${item.color}`} aria-hidden="true" />
                </div>
                <p className="mt-3 text-3xl font-bold tracking-tight text-[var(--text-primary)] tabular-nums">
                  {item.value}
                </p>
                <p className="mt-1 text-xs text-[var(--text-secondary)]">{item.sub}</p>
              </Link>
            );
          })}
        </div>
      )}

      <div className="grid gap-6 lg:grid-cols-12">
        <Card className="min-w-0 lg:col-span-7">
          <CardHeader className="flex items-center justify-between">
            <div>
              <h2 className="text-base font-bold text-[var(--text-primary)]">
                New Contact Inquiries
              </h2>
              <p className="text-xs text-[var(--text-secondary)]">
                Latest unread messages from the public contact form
              </p>
            </div>
            <Link
              href="/admin/inquiries"
              className="inline-flex items-center gap-1 text-xs font-medium text-[var(--accent-primary)] hover:underline"
            >
              View all
              <ArrowRight className="h-3.5 w-3.5" aria-hidden="true" />
            </Link>
          </CardHeader>
          <CardContent>
            {loading ? (
              <div className="space-y-3">
                <Skeleton className="h-14" />
                <Skeleton className="h-14" />
              </div>
            ) : !stats || stats.recentInquiries.length === 0 ? (
              <EmptyState
                title="Inbox clear"
                description="There are no new inquiries waiting for review."
              />
            ) : (
              <div className="divide-y divide-[var(--border-color)]">
                {stats.recentInquiries.map((inq) => (
                  <Link
                    key={inq.id}
                    href="/admin/inquiries"
                    className="flex items-start justify-between gap-4 py-3.5 transition-colors first:pt-0 last:pb-0 hover:bg-[var(--bg-muted)]/40"
                  >
                    <div className="min-w-0">
                      <p className="truncate text-sm font-semibold text-[var(--text-primary)]">
                        {inq.subject}
                      </p>
                      <p className="mt-0.5 truncate text-xs text-[var(--text-secondary)]">
                        {inq.name} ({inq.email})
                        {inq.company ? ` · ${inq.company}` : ""}
                      </p>
                    </div>
                    <div className="flex shrink-0 flex-col items-end gap-1">
                      <Badge variant="warning">{inq.inquiryType}</Badge>
                      <span className="text-[11px] text-[var(--text-secondary)]">
                        {formatDate(inq.submittedAt)}
                      </span>
                    </div>
                  </Link>
                ))}
              </div>
            )}
          </CardContent>
        </Card>

        <Card className="min-w-0 lg:col-span-5">
          <CardHeader>
            <h2 className="text-base font-bold text-[var(--text-primary)]">
              Quick Management
            </h2>
            <p className="text-xs text-[var(--text-secondary)]">
              Jump directly to common portfolio workflows
            </p>
          </CardHeader>
          <CardContent className="space-y-2.5">
            {[
              {
                href: "/admin/profile",
                title: "Update Profile & Resume",
                desc: "Bio, availability status, social links, and PDF resume",
                icon: UserCircle,
              },
              {
                href: "/admin/projects",
                title: "Manage Projects",
                desc: "Create case studies, toggle featured, publish/unpublish",
                icon: FolderKanban,
              },
              {
                href: "/admin/media",
                title: "Media Library",
                desc: "Upload and organize S3-backed images",
                icon: ImageIcon,
              },
              {
                href: "/admin/blog",
                title: "Write & Publish Articles",
                desc: "Markdown editor, categories, tags, and SEO fields",
                icon: FileText,
              },
            ].map((item) => {
              const Icon = item.icon;
              return (
                <Link
                  key={item.href}
                  href={item.href}
                  className="flex items-center gap-3.5 rounded-lg border border-[var(--border-color)] bg-[var(--bg-primary)] p-3.5 transition-colors hover:border-[var(--accent-primary)]/40"
                >
                  <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-[var(--accent-primary)]/10 text-[var(--accent-primary)]">
                    <Icon className="h-4 w-4" aria-hidden="true" />
                  </span>
                  <div className="min-w-0 flex-1">
                    <p className="text-sm font-semibold text-[var(--text-primary)]">
                      {item.title}
                    </p>
                    <p className="truncate text-xs text-[var(--text-secondary)]">
                      {item.desc}
                    </p>
                  </div>
                  <ArrowRight
                    className="h-4 w-4 shrink-0 text-[var(--text-secondary)]"
                    aria-hidden="true"
                  />
                </Link>
              );
            })}
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
