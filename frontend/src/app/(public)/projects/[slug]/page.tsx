import { ArrowLeft, ArrowUpRight, Calendar, FolderGit2, Sparkles } from "lucide-react";
import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import { JsonLd } from "@/components/JsonLd";
import { OptimizedImage } from "@/components/OptimizedImage";
import { Badge } from "@/components/ui/Badge";
import { Skeleton } from "@/components/ui/Feedback";
import {
  buildPublicMediaUrl,
  getPublicProfile,
  getPublicProjectBySlug,
} from "@/lib/api/public-client";
import { publicEnv } from "@/lib/env";
import { formatDate } from "@/lib/format";
import { buildPageMetadata, buildProjectMetadata } from "@/lib/seo/metadata";
import { buildProjectJsonLd } from "@/lib/seo/structured-data";

export async function generateMetadata({
  params,
}: {
  params: Promise<{ slug: string }>;
}): Promise<Metadata> {
  const { slug } = await params;
  const [project, profile] = await Promise.all([
    getPublicProjectBySlug(slug),
    getPublicProfile(),
  ]);
  const siteName = profile?.fullName ?? publicEnv.appName;
  if (!project) {
    return buildPageMetadata({
      siteUrl: publicEnv.siteUrl,
      siteName,
      path: `/projects/${slug}`,
      title: "Project Not Found",
      description: "The requested project could not be found.",
    });
  }
  return buildProjectMetadata(project, publicEnv.siteUrl, siteName);
}

async function ProjectDetailContent({
  params,
}: {
  params: Promise<{ slug: string }>;
}) {
  const { slug } = await params;
  const [project, profile] = await Promise.all([
    getPublicProjectBySlug(slug),
    getPublicProfile(),
  ]);

  if (!project) {
    notFound();
  }

  const thumbnailUrl = buildPublicMediaUrl(project.thumbnailMediaId);
  const projectJsonLd = buildProjectJsonLd(
    project,
    publicEnv.siteUrl,
    profile?.fullName ?? publicEnv.appName,
  );

  return (
    <>
      <JsonLd data={projectJsonLd} />
      <article className="mx-auto max-w-4xl space-y-10 px-4 py-12 sm:px-6 sm:py-16 lg:px-8">
        <div>
          <Link
            href="/projects"
            className="inline-flex items-center gap-1.5 text-sm font-medium text-[var(--text-secondary)] transition-colors hover:text-[#635BFF]"
          >
            <ArrowLeft className="h-4 w-4" aria-hidden="true" />
            Back to projects
          </Link>
        </div>

        <header className="space-y-5">
          <div className="flex flex-wrap items-center gap-2.5">
            {project.featured ? (
              <Badge variant="accent">
                <Sparkles className="h-3 w-3" aria-hidden="true" />
                Featured Case Study
              </Badge>
            ) : null}
            {project.publishedAt ? (
              <span className="inline-flex items-center gap-1.5 text-xs text-[var(--text-secondary)]">
                <Calendar className="h-3.5 w-3.5" aria-hidden="true" />
                Published {formatDate(project.publishedAt)}
              </span>
            ) : null}
          </div>

          <h1 className="text-3xl font-extrabold tracking-tight text-[var(--text-primary)] sm:text-5xl">
            {project.title}
          </h1>
          <p className="text-lg leading-relaxed text-[var(--text-secondary)]">
            {project.summary}
          </p>

          {project.technologies.length > 0 ? (
            <div className="flex flex-wrap gap-2">
              {project.technologies.map((tech) => (
                <Badge key={tech} variant="default" className="font-mono text-xs">
                  {tech}
                </Badge>
              ))}
            </div>
          ) : null}

          <div className="flex flex-wrap items-center gap-3 pt-2">
            {project.liveUrl ? (
              <a
                href={project.liveUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex h-10 items-center gap-2 rounded-xl bg-[#635BFF] px-5 text-sm font-semibold text-white shadow-sm hover:bg-[#5249F5]"
              >
                Live Demo
                <ArrowUpRight className="h-4 w-4" aria-hidden="true" />
              </a>
            ) : null}
            {project.repositoryUrl ? (
              <a
                href={project.repositoryUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex h-10 items-center gap-2 rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)] px-5 text-sm font-semibold text-[var(--text-primary)] hover:border-[#635BFF]/40"
              >
                <FolderGit2 className="h-4 w-4" aria-hidden="true" />
                Source Code
              </a>
            ) : null}
          </div>
        </header>

        {thumbnailUrl ? (
          <div className="overflow-hidden rounded-2xl border border-[var(--border-color)] bg-[var(--bg-card)] shadow-sm">
            <OptimizedImage
              src={thumbnailUrl}
              alt={project.title}
              priority
              className="aspect-video w-full object-cover"
            />
          </div>
        ) : null}

        {(project.problemStatement || project.solution) ? (
          <div className="grid gap-6 md:grid-cols-2">
            {project.problemStatement ? (
              <section className="rounded-2xl border border-[var(--border-color)] bg-[var(--bg-card)] p-6">
                <h2 className="text-sm font-bold tracking-wide text-[#635BFF] uppercase dark:text-[#9D97FF]">
                  The Problem
                </h2>
                <p className="mt-3 whitespace-pre-line text-sm leading-relaxed text-[var(--text-secondary)]">
                  {project.problemStatement}
                </p>
              </section>
            ) : null}

            {project.solution ? (
              <section className="rounded-2xl border border-[var(--border-color)] bg-[var(--bg-card)] p-6">
                <h2 className="text-sm font-bold tracking-wide text-[#22C7D6] uppercase">
                  The Solution
                </h2>
                <p className="mt-3 whitespace-pre-line text-sm leading-relaxed text-[var(--text-secondary)]">
                  {project.solution}
                </p>
              </section>
            ) : null}
          </div>
        ) : null}

        <section className="rounded-2xl border border-[var(--border-color)] bg-[var(--bg-card)] p-6 sm:p-8">
          <h2 className="text-xl font-bold text-[var(--text-primary)]">
            Architecture & Implementation
          </h2>
          <div className="mt-4 whitespace-pre-line text-base leading-relaxed text-[var(--text-secondary)]">
            {project.content}
          </div>
        </section>

        {project.media.length > 0 ? (
          <section className="space-y-4">
            <h2 className="text-xl font-bold text-[var(--text-primary)]">Gallery</h2>
            <div className="grid gap-5 sm:grid-cols-2">
              {project.media.map((item) => (
                <figure
                  key={item.deliveryUrl}
                  className="overflow-hidden rounded-2xl border border-[var(--border-color)] bg-[var(--bg-card)]"
                >
                  <OptimizedImage
                    src={item.deliveryUrl}
                    alt={item.altText ?? item.title ?? project.title}
                    width={item.width ?? 1200}
                    height={item.height ?? 675}
                    className="aspect-video w-full object-cover"
                  />
                  {item.caption ? (
                    <figcaption className="px-4 py-3 text-xs text-[var(--text-secondary)]">
                      {item.caption}
                    </figcaption>
                  ) : null}
                </figure>
              ))}
            </div>
          </section>
        ) : null}
      </article>
    </>
  );
}

export default function ProjectDetailPage({
  params,
}: {
  params: Promise<{ slug: string }>;
}) {
  return (
    <Suspense
      fallback={
        <div className="mx-auto max-w-4xl space-y-6 px-4 py-16 sm:px-6 lg:px-8">
          <Skeleton className="h-12 w-2/3" />
          <Skeleton className="aspect-video w-full" />
        </div>
      }
    >
      <ProjectDetailContent params={params} />
    </Suspense>
  );
}
