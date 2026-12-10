import { ArrowLeft, ArrowUpRight, Calendar, FolderGit2 } from "lucide-react";
import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import { JsonLd } from "@/components/JsonLd";
import { OptimizedImage } from "@/components/OptimizedImage";
import { Skeleton } from "@/components/ui/Feedback";
import {
  buildPublicMediaUrl,
  getPublicBranding,
  getPublicProfile,
  getPublicProjectBySlug,
} from "@/lib/api/public-client";
import { publicEnv } from "@/lib/env";
import { formatDate } from "@/lib/format";
import { buildFaviconMetadata, buildPageMetadata, buildProjectMetadata } from "@/lib/seo/metadata";
import { buildProjectJsonLd } from "@/lib/seo/structured-data";

export async function generateMetadata({
  params,
}: {
  params: Promise<{ slug: string }>;
}): Promise<Metadata> {
  const { slug } = await params;
  const [project, profile, branding] = await Promise.all([
    getPublicProjectBySlug(slug),
    getPublicProfile(),
    getPublicBranding(),
  ]);
  const siteName = profile?.fullName ?? publicEnv.appName;
  const icons = buildFaviconMetadata(branding, publicEnv.apiBaseUrl);
  if (!project) {
    return buildPageMetadata({
      siteUrl: publicEnv.siteUrl,
      siteName,
      path: `/projects/${slug}`,
      title: "Project Not Found",
      description: "The requested project could not be found.",
      icons,
    });
  }
  return buildProjectMetadata(project, publicEnv.siteUrl, siteName, undefined, icons);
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
            className="inline-flex items-center gap-1.5 text-sm font-medium text-[var(--text-secondary)] transition-colors hover:text-[var(--accent-primary)]"
          >
            <ArrowLeft className="h-4 w-4" aria-hidden="true" />
            Back to projects
          </Link>
        </div>

        <header className="space-y-5">
          <div className="flex flex-wrap items-center gap-3 font-mono text-xs text-[var(--text-secondary)]">
            {project.featured ? (
              <span className="rounded-md border border-[var(--accent-primary)]/25 bg-[var(--accent-primary)]/8 px-2 py-0.5 font-medium text-[var(--accent-primary)]">
                Featured Case Study
              </span>
            ) : null}
            {project.publishedAt ? (
              <span className="inline-flex items-center gap-1.5 tabular-nums">
                <Calendar className="h-3.5 w-3.5" aria-hidden="true" />
                Published {formatDate(project.publishedAt)}
              </span>
            ) : null}
          </div>

          <h1 className="text-3xl font-bold tracking-tight text-[var(--text-primary)] sm:text-5xl">
            {project.title}
          </h1>
          <p className="max-w-3xl text-base leading-relaxed text-[var(--text-secondary)] sm:text-lg">
            {project.summary}
          </p>

          {project.technologies.length > 0 ? (
            <ul className="flex flex-wrap gap-1.5">
              {project.technologies.map((tech) => (
                <li
                  key={tech}
                  className="rounded-md border border-[var(--border-color)] bg-[var(--bg-card)] px-2.5 py-1 font-mono text-xs text-[var(--text-secondary)]"
                >
                  {tech}
                </li>
              ))}
            </ul>
          ) : null}

          <div className="flex flex-wrap items-center gap-3 pt-1">
            {project.liveUrl ? (
              <a
                href={project.liveUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex h-10 items-center gap-2 rounded-lg bg-[var(--accent-primary)] px-5 text-sm font-medium text-white transition-colors hover:bg-[var(--accent-primary-hover)]"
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
                className="inline-flex h-10 items-center gap-2 rounded-lg border border-[var(--border-color)] bg-[var(--bg-card)] px-5 text-sm font-medium text-[var(--text-primary)] transition-colors hover:border-[var(--text-secondary)]/40"
              >
                <FolderGit2 className="h-4 w-4" aria-hidden="true" />
                Source Code
              </a>
            ) : null}
          </div>
        </header>

        {thumbnailUrl ? (
          <div className="overflow-hidden rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)]">
            <OptimizedImage
              src={thumbnailUrl}
              alt={project.title}
              priority
              className="aspect-video w-full object-cover"
            />
          </div>
        ) : null}

        {project.problemStatement || project.solution ? (
          <div className="grid gap-6 md:grid-cols-2">
            {project.problemStatement ? (
              <section className="rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)] p-6">
                <h2 className="font-mono text-xs font-medium tracking-wider text-[var(--accent-primary)] uppercase">
                  The Problem
                </h2>
                <p className="mt-3 whitespace-pre-line text-sm leading-relaxed text-[var(--text-secondary)]">
                  {project.problemStatement}
                </p>
              </section>
            ) : null}

            {project.solution ? (
              <section className="rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)] p-6">
                <h2 className="font-mono text-xs font-medium tracking-wider text-[var(--accent-secondary)] uppercase">
                  Engineering Approach
                </h2>
                <p className="mt-3 whitespace-pre-line text-sm leading-relaxed text-[var(--text-secondary)]">
                  {project.solution}
                </p>
              </section>
            ) : null}
          </div>
        ) : null}

        <section className="rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)] p-6 sm:p-8">
          <h2 className="text-lg font-semibold tracking-tight text-[var(--text-primary)]">
            Architecture &amp; Implementation
          </h2>
          <div className="mt-4 max-w-[68ch] whitespace-pre-line text-base leading-relaxed text-[var(--text-secondary)]">
            {project.content}
          </div>
        </section>

        {project.media.length > 0 ? (
          <section className="space-y-4">
            <h2 className="text-lg font-semibold tracking-tight text-[var(--text-primary)]">
              Gallery
            </h2>
            <div className="grid gap-5 sm:grid-cols-2">
              {project.media.map((item) => (
                <figure
                  key={item.deliveryUrl}
                  className="overflow-hidden rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)]"
                >
                  <OptimizedImage
                    src={item.deliveryUrl}
                    alt={item.altText ?? item.title ?? project.title}
                    width={item.width ?? 1200}
                    height={item.height ?? 675}
                    className="aspect-video w-full object-cover"
                  />
                  {item.caption ? (
                    <figcaption className="border-t border-[var(--border-color)] px-4 py-2.5 text-xs text-[var(--text-secondary)]">
                      {item.caption}
                    </figcaption>
                  ) : null}
                </figure>
              ))}
            </div>
          </section>
        ) : null}

        <footer className="flex flex-col justify-between gap-4 border-t border-[var(--border-color)] pt-8 sm:flex-row sm:items-center">
          <Link
            href="/projects"
            className="inline-flex items-center gap-1.5 text-sm font-medium text-[var(--text-secondary)] transition-colors hover:text-[var(--text-primary)]"
          >
            <ArrowLeft className="h-4 w-4" aria-hidden="true" />
            All case studies
          </Link>
          <Link
            href="/contact"
            className="inline-flex items-center gap-1.5 text-sm font-medium text-[var(--accent-primary)] hover:underline"
          >
            Interested in this architecture? Get in touch
            <ArrowUpRight className="h-4 w-4" aria-hidden="true" />
          </Link>
        </footer>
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
