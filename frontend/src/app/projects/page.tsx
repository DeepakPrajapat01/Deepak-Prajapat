import type { Metadata } from "next";
import Link from "next/link";
import { Suspense } from "react";
import { OptimizedImage } from "@/components/OptimizedImage";
import { buildPublicMediaUrl, getPublicProjects } from "@/lib/api/public-client";
import { publicEnv } from "@/lib/env";
import { buildPageMetadata } from "@/lib/seo/metadata";

export const metadata: Metadata = buildPageMetadata({
  siteUrl: publicEnv.siteUrl,
  siteName: publicEnv.appName,
  path: "/projects",
  title: "Projects",
  description: "Published software engineering projects, architecture case studies, and live work.",
  type: "website",
});

async function ProjectsListContent() {
  const projectsPage = await getPublicProjects(0, 50);

  if (projectsPage.content.length === 0) {
    return (
      <p className="text-sm text-neutral-600 dark:text-neutral-400">
        No published projects are available yet.
      </p>
    );
  }

  return (
    <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
      {projectsPage.content.map((project, index) => (
        <article
          key={project.slug}
          className="flex flex-col space-y-3 rounded-lg border border-neutral-200 p-4 dark:border-neutral-800"
        >
          <OptimizedImage
            src={buildPublicMediaUrl(project.thumbnailMediaId)}
            alt={`${project.title} thumbnail`}
            priority={index === 0}
            sizes="(max-width: 640px) 100vw, (max-width: 1024px) 50vw, 33vw"
          />
          <h2 className="text-lg font-semibold text-neutral-900 dark:text-neutral-50">
            <Link
              href={`/projects/${encodeURIComponent(project.slug)}`}
              className="hover:underline"
            >
              {project.title}
            </Link>
          </h2>
          <p className="text-sm text-neutral-600 dark:text-neutral-400">
            {project.summary}
          </p>
        </article>
      ))}
    </div>
  );
}

export default function ProjectsPage() {
  return (
    <main className="mx-auto flex w-full max-w-5xl flex-1 flex-col gap-8 px-6 py-16">
      <header className="space-y-2">
        <h1 className="text-3xl font-semibold tracking-tight text-neutral-900 dark:text-neutral-50">
          Projects
        </h1>
        <p className="text-base text-neutral-600 dark:text-neutral-400">
          Selected engineering projects and technical case studies.
        </p>
      </header>
      <Suspense fallback={<p className="text-sm text-neutral-500">Loading projects…</p>}>
        <ProjectsListContent />
      </Suspense>
    </main>
  );
}
