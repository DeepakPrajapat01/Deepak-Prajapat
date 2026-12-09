import type { Metadata } from "next";
import Link from "next/link";
import { Suspense } from "react";
import { JsonLd } from "@/components/JsonLd";
import { OptimizedImage } from "@/components/OptimizedImage";
import {
  buildPublicMediaUrl,
  getPublicBlogPosts,
  getPublicProfile,
  getPublicProjects,
  getPublicSocialLinks,
} from "@/lib/api/public-client";
import { publicEnv } from "@/lib/env";
import { buildPageMetadata } from "@/lib/seo/metadata";
import {
  buildPersonJsonLd,
  buildWebSiteJsonLd,
} from "@/lib/seo/structured-data";

export async function generateMetadata(): Promise<Metadata> {
  const profile = await getPublicProfile();
  const title = profile
    ? `${profile.fullName} — ${profile.headline}`
    : publicEnv.appName;
  const description =
    profile?.shortBio ??
    "Software engineering portfolio showcasing projects, technical articles, and experience.";

  return buildPageMetadata({
    siteUrl: publicEnv.siteUrl,
    siteName: publicEnv.appName,
    path: "/",
    title,
    description,
    type: "website",
  });
}

async function HomeContent() {
  const [profile, projectsPage, postsPage, socialLinks] = await Promise.all([
    getPublicProfile(),
    getPublicProjects(0, 3),
    getPublicBlogPosts(0, 3),
    getPublicSocialLinks(),
  ]);

  const description =
    profile?.shortBio ??
    "Software engineering portfolio showcasing projects, technical articles, and experience.";

  return (
    <>
      <JsonLd
        data={buildWebSiteJsonLd(publicEnv.siteUrl, publicEnv.appName, description)}
      />
      {profile ? (
        <JsonLd data={buildPersonJsonLd(profile, socialLinks, publicEnv.siteUrl)} />
      ) : null}

      <section className="space-y-4">
        <p className="font-mono text-xs uppercase tracking-widest text-neutral-500">
          {profile?.availabilityStatus ?? "Portfolio"}
        </p>
        <h1 className="text-3xl font-semibold tracking-tight text-neutral-900 sm:text-4xl dark:text-neutral-50">
          {profile?.fullName ?? publicEnv.appName}
        </h1>
        {profile?.headline ? (
          <p className="text-lg font-medium text-neutral-700 dark:text-neutral-300">
            {profile.headline}
          </p>
        ) : null}
        <p className="max-w-2xl text-base leading-relaxed text-neutral-600 dark:text-neutral-400">
          {description}
        </p>
        <div className="flex flex-wrap gap-3 pt-2">
          <Link
            href="/projects"
            className="inline-flex items-center rounded-md bg-neutral-900 px-4 py-2 text-sm font-medium text-white hover:bg-neutral-700 dark:bg-neutral-100 dark:text-neutral-900 dark:hover:bg-neutral-300"
          >
            View projects
          </Link>
          <Link
            href="/contact"
            className="inline-flex items-center rounded-md border border-neutral-300 px-4 py-2 text-sm font-medium text-neutral-900 hover:bg-neutral-100 dark:border-neutral-700 dark:text-neutral-50 dark:hover:bg-neutral-800"
          >
            Get in touch
          </Link>
        </div>
      </section>

      {projectsPage.content.length > 0 ? (
        <section aria-labelledby="featured-projects-heading" className="space-y-6">
          <div className="flex items-baseline justify-between">
            <h2
              id="featured-projects-heading"
              className="text-xl font-semibold tracking-tight text-neutral-900 dark:text-neutral-50"
            >
              Featured Projects
            </h2>
            <Link
              href="/projects"
              className="text-sm font-medium text-neutral-600 hover:text-neutral-950 dark:text-neutral-400 dark:hover:text-white"
            >
              All projects
            </Link>
          </div>
          <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
            {projectsPage.content.map((project) => (
              <article
                key={project.slug}
                className="flex flex-col space-y-3 rounded-lg border border-neutral-200 p-4 dark:border-neutral-800"
              >
                <OptimizedImage
                  src={buildPublicMediaUrl(project.thumbnailMediaId)}
                  alt={`${project.title} preview`}
                  sizes="(max-width: 640px) 100vw, (max-width: 1024px) 50vw, 33vw"
                />
                <h3 className="text-base font-semibold text-neutral-900 dark:text-neutral-50">
                  <Link
                    href={`/projects/${encodeURIComponent(project.slug)}`}
                    className="hover:underline"
                  >
                    {project.title}
                  </Link>
                </h3>
                <p className="text-sm text-neutral-600 dark:text-neutral-400">
                  {project.summary}
                </p>
              </article>
            ))}
          </div>
        </section>
      ) : null}

      {postsPage.content.length > 0 ? (
        <section aria-labelledby="recent-articles-heading" className="space-y-6">
          <div className="flex items-baseline justify-between">
            <h2
              id="recent-articles-heading"
              className="text-xl font-semibold tracking-tight text-neutral-900 dark:text-neutral-50"
            >
              Recent Articles
            </h2>
            <Link
              href="/blog"
              className="text-sm font-medium text-neutral-600 hover:text-neutral-950 dark:text-neutral-400 dark:hover:text-white"
            >
              All articles
            </Link>
          </div>
          <ul className="space-y-4">
            {postsPage.content.map((post) => (
              <li
                key={post.slug}
                className="rounded-lg border border-neutral-200 p-4 dark:border-neutral-800"
              >
                <h3 className="text-base font-semibold text-neutral-900 dark:text-neutral-50">
                  <Link
                    href={`/blog/${encodeURIComponent(post.slug)}`}
                    className="hover:underline"
                  >
                    {post.title}
                  </Link>
                </h3>
                <p className="mt-1 text-sm text-neutral-600 dark:text-neutral-400">
                  {post.excerpt}
                </p>
              </li>
            ))}
          </ul>
        </section>
      ) : null}
    </>
  );
}

export default function HomePage() {
  return (
    <main className="mx-auto flex w-full max-w-5xl flex-1 flex-col gap-16 px-6 py-16">
      <Suspense fallback={<p className="text-sm text-neutral-500">Loading portfolio…</p>}>
        <HomeContent />
      </Suspense>
    </main>
  );
}
