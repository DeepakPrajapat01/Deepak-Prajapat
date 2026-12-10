import type { Metadata } from "next";
import { Suspense } from "react";
import { ProjectsBrowser } from "@/components/public/ProjectsBrowser";
import { Skeleton } from "@/components/ui/Feedback";
import { getPublicBranding, getPublicProfile, getPublicProjects } from "@/lib/api/public-client";
import { publicEnv } from "@/lib/env";
import { buildFaviconMetadata, buildPageMetadata } from "@/lib/seo/metadata";

export async function generateMetadata(): Promise<Metadata> {
  const [profile, branding] = await Promise.all([
    getPublicProfile(),
    getPublicBranding(),
  ]);
  return buildPageMetadata({
    siteUrl: publicEnv.siteUrl,
    siteName: profile?.fullName ?? publicEnv.appName,
    path: "/projects",
    title: "Projects",
    description:
      "Case studies, architecture breakdowns, and production software engineering work.",
    icons: buildFaviconMetadata(branding, publicEnv.apiBaseUrl),
  });
}

async function ProjectsListContent() {
  const projectsPage = await getPublicProjects(0, 50);

  return (
    <div className="mx-auto max-w-6xl space-y-10 px-4 py-12 sm:px-6 sm:py-16 lg:px-8">
      <div className="max-w-2xl space-y-2.5">
        <p className="font-mono text-xs font-medium tracking-wider text-[var(--accent-primary)] uppercase">
          Case Studies
        </p>
        <h1 className="text-3xl font-bold tracking-tight text-[var(--text-primary)] sm:text-4xl">
          Engineering Projects
        </h1>
        <p className="text-base text-[var(--text-secondary)]">
          Selected systems, full-stack applications, and architectural case studies.
        </p>
      </div>

      <ProjectsBrowser projects={projectsPage.content} />
    </div>
  );
}

export default function ProjectsPage() {
  return (
    <Suspense
      fallback={
        <div className="mx-auto max-w-6xl space-y-6 px-4 py-16 sm:px-6 lg:px-8">
          <Skeleton className="h-16 w-1/3" />
          <div className="grid gap-6 md:grid-cols-3">
            <Skeleton className="h-72" />
            <Skeleton className="h-72" />
            <Skeleton className="h-72" />
          </div>
        </div>
      }
    >
      <ProjectsListContent />
    </Suspense>
  );
}
