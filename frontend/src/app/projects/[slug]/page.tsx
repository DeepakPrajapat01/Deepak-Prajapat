import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import { JsonLd } from "@/components/JsonLd";
import { OptimizedImage } from "@/components/OptimizedImage";
import {
  buildPublicMediaUrl,
  getPublicProfile,
  getPublicProjectBySlug,
} from "@/lib/api/public-client";
import { publicEnv } from "@/lib/env";
import { buildPageMetadata, buildProjectMetadata } from "@/lib/seo/metadata";
import { buildProjectJsonLd } from "@/lib/seo/structured-data";

interface ProjectDetailProps {
  params: Promise<{ slug: string }>;
}

export async function generateMetadata({
  params,
}: ProjectDetailProps): Promise<Metadata> {
  const { slug } = await params;
  const project = await getPublicProjectBySlug(slug);
  if (!project) {
    return buildPageMetadata({
      siteUrl: publicEnv.siteUrl,
      siteName: publicEnv.appName,
      path: `/projects/${encodeURIComponent(slug)}`,
      title: "Project Not Found",
      description: "The requested project is unavailable.",
    });
  }
  return buildProjectMetadata(
    project,
    publicEnv.siteUrl,
    publicEnv.appName,
    buildPublicMediaUrl(project.thumbnailMediaId),
  );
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

  return (
    <>
      <JsonLd data={buildProjectJsonLd(project, publicEnv.siteUrl, profile?.fullName)} />

      <article className="space-y-8">
        <header className="space-y-3">
          <h1 className="text-3xl font-semibold tracking-tight text-neutral-900 dark:text-neutral-50">
            {project.title}
          </h1>
          <p className="text-base leading-relaxed text-neutral-600 dark:text-neutral-400">
            {project.summary}
          </p>
        </header>

        <OptimizedImage
          src={buildPublicMediaUrl(project.thumbnailMediaId)}
          alt={`${project.title} cover`}
          priority
          sizes="(max-width: 768px) 100vw, 896px"
        />

        {project.problemStatement ? (
          <section className="space-y-2">
            <h2 className="text-xl font-semibold text-neutral-900 dark:text-neutral-50">
              Problem
            </h2>
            <p className="whitespace-pre-line text-base leading-relaxed text-neutral-600 dark:text-neutral-400">
              {project.problemStatement}
            </p>
          </section>
        ) : null}

        {project.solution ? (
          <section className="space-y-2">
            <h2 className="text-xl font-semibold text-neutral-900 dark:text-neutral-50">
              Solution
            </h2>
            <p className="whitespace-pre-line text-base leading-relaxed text-neutral-600 dark:text-neutral-400">
              {project.solution}
            </p>
          </section>
        ) : null}

        <section className="space-y-2">
          <h2 className="text-xl font-semibold text-neutral-900 dark:text-neutral-50">
            Case Study
          </h2>
          <p className="whitespace-pre-line text-base leading-relaxed text-neutral-700 dark:text-neutral-300">
            {project.content}
          </p>
        </section>

        {project.media.length > 0 ? (
          <section aria-label="Project gallery" className="grid gap-6 sm:grid-cols-2">
            {project.media.map((item) => (
              <figure key={item.deliveryUrl} className="space-y-2">
                <OptimizedImage
                  src={item.deliveryUrl}
                  alt={item.altText ?? item.title ?? project.title}
                  width={item.width}
                  height={item.height}
                  sizes="(max-width: 640px) 100vw, 440px"
                />
                {item.caption ? (
                  <figcaption className="text-xs text-neutral-500">
                    {item.caption}
                  </figcaption>
                ) : null}
              </figure>
            ))}
          </section>
        ) : null}
      </article>
    </>
  );
}

export default function ProjectDetailPage({ params }: ProjectDetailProps) {
  return (
    <main className="mx-auto flex w-full max-w-4xl flex-1 flex-col px-6 py-16">
      <Suspense fallback={<p className="text-sm text-neutral-500">Loading project…</p>}>
        <ProjectDetailContent params={params} />
      </Suspense>
    </main>
  );
}
