import { ArrowRight, Download, Mail, MapPin } from "lucide-react";
import type { Metadata } from "next";
import Link from "next/link";
import { Suspense } from "react";
import { JsonLd } from "@/components/JsonLd";
import { BlogCard } from "@/components/public/BlogCard";
import { ExperienceTimeline } from "@/components/public/ExperienceTimeline";
import { ProfilePortrait } from "@/components/public/ProfilePortrait";
import { ProjectCard } from "@/components/public/ProjectCard";
import { SkillBadgeGrid } from "@/components/public/SkillBadgeGrid";
import { SocialIcon } from "@/components/public/SocialIcon";
import { EmptyState, Skeleton } from "@/components/ui/Feedback";
import { FadeIn, HeroReveal } from "@/components/ui/Motion";
import {
  buildPublicResumeUrl,
  getPublicBlogPosts,
  getPublicBranding,
  getPublicExperience,
  getPublicProfile,
  getPublicProjects,
  getPublicSkills,
  getPublicSocialLinks,
} from "@/lib/api/public-client";
import { publicEnv } from "@/lib/env";
import { formatAvailabilityLabel } from "@/lib/format";
import { buildFaviconMetadata, buildPageMetadata } from "@/lib/seo/metadata";
import { buildPersonJsonLd, buildWebSiteJsonLd } from "@/lib/seo/structured-data";

export async function generateMetadata(): Promise<Metadata> {
  const [profile, branding] = await Promise.all([
    getPublicProfile(),
    getPublicBranding(),
  ]);
  const title = profile?.fullName
    ? `${profile.fullName} — ${profile.headline}`
    : publicEnv.appName;
  const description =
    profile?.shortBio ??
    "Software engineering portfolio showcasing projects, technical articles, and experience.";

  return buildPageMetadata({
    siteUrl: publicEnv.siteUrl,
    siteName: profile?.fullName ?? publicEnv.appName,
    path: "/",
    title,
    description,
    icons: buildFaviconMetadata(branding, publicEnv.apiBaseUrl),
  });
}

async function HomeContent() {
  const [profile, skills, experience, projectsPage, postsPage, socialLinks] =
    await Promise.all([
      getPublicProfile(),
      getPublicSkills(),
      getPublicExperience(),
      getPublicProjects(0, 6),
      getPublicBlogPosts(0, 4),
      getPublicSocialLinks(),
    ]);

  const ownerName = profile?.fullName || publicEnv.appName;
  const headline = profile?.headline || "Software Developer";
  const shortBio = profile?.shortBio || "";
  const availabilityLabel = profile?.availabilityStatus
    ? formatAvailabilityLabel(profile.availabilityStatus)
    : null;
  const isAvailable =
    (profile?.availabilityStatus ?? "").toUpperCase().includes("AVAILABLE") ||
    (profile?.availabilityStatus ?? "").toUpperCase().includes("OPEN");

  const featuredProjects = projectsPage.content.filter((p) => p.featured).slice(0, 3);
  const displayedProjects =
    featuredProjects.length > 0 ? featuredProjects : projectsPage.content.slice(0, 3);
  const leadProject = displayedProjects[0] ?? null;
  const secondaryProjects = displayedProjects.slice(1);

  const websiteJsonLd = buildWebSiteJsonLd(
    publicEnv.siteUrl,
    ownerName,
    shortBio || headline,
  );
  const personJsonLd = profile
    ? buildPersonJsonLd(profile, socialLinks, publicEnv.siteUrl)
    : null;

  return (
    <>
      <JsonLd data={websiteJsonLd} />
      {personJsonLd ? <JsonLd data={personJsonLd} /> : null}

      {/* Hero Section */}
      <section className="border-b border-[var(--border-color)]">
        <div className="mx-auto grid max-w-6xl gap-10 px-4 py-12 sm:px-6 sm:py-16 lg:grid-cols-12 lg:items-center lg:gap-12 lg:px-8 lg:py-20">
          <div className="space-y-6 lg:col-span-7">
            {availabilityLabel || profile?.locationDisplay ? (
              <HeroReveal>
                <div className="flex flex-wrap items-center gap-x-4 gap-y-2 font-mono text-xs text-[var(--text-secondary)]">
                  {availabilityLabel ? (
                    <span className="inline-flex items-center gap-2 rounded-md border border-[var(--border-color)] bg-[var(--bg-card)] px-2.5 py-1 text-[var(--text-primary)]">
                      <span
                        className={`h-2 w-2 rounded-full ${
                          isAvailable ? "bg-emerald-500" : "bg-slate-400"
                        }`}
                        aria-hidden="true"
                      />
                      {availabilityLabel}
                    </span>
                  ) : null}
                  {profile?.locationDisplay ? (
                    <span className="inline-flex items-center gap-1.5">
                      <MapPin className="h-3.5 w-3.5" aria-hidden="true" />
                      {profile.locationDisplay}
                    </span>
                  ) : null}
                </div>
              </HeroReveal>
            ) : null}

            <HeroReveal delay={0.05}>
              <h1 className="text-[clamp(2rem,5vw,3.35rem)] font-bold tracking-tight text-[var(--text-primary)] leading-[1.1]">
                {ownerName}
              </h1>
              <p className="mt-2.5 text-lg font-medium text-[var(--accent-primary)] sm:text-xl">
                {headline}
              </p>
            </HeroReveal>

            {shortBio || profile?.availabilityMessage ? (
              <HeroReveal delay={0.1}>
                {shortBio ? (
                  <p className="max-w-xl text-base leading-relaxed text-[var(--text-secondary)]">
                    {shortBio}
                  </p>
                ) : null}
                {profile?.availabilityMessage ? (
                  <p className="mt-2.5 text-sm text-[var(--text-primary)]">
                    {profile.availabilityMessage}
                  </p>
                ) : null}
              </HeroReveal>
            ) : null}

            <HeroReveal delay={0.15}>
              <div className="flex flex-wrap items-center gap-3 pt-1">
                <Link
                  href="/projects"
                  className="group inline-flex min-h-11 items-center gap-2 rounded-lg bg-[var(--accent-primary)] px-5 text-sm font-medium text-white transition-all hover:bg-[var(--accent-primary-hover)] active:scale-[0.98]"
                >
                  View Projects
                  <ArrowRight
                    className="h-4 w-4 transition-transform duration-150 group-hover:translate-x-0.5"
                    aria-hidden="true"
                  />
                </Link>
                <Link
                  href="/contact"
                  className="inline-flex min-h-11 items-center gap-2 rounded-lg border border-[var(--border-color)] bg-[var(--bg-card)] px-4 text-sm font-medium text-[var(--text-primary)] transition-colors hover:border-[var(--text-secondary)]/40 hover:bg-[var(--bg-muted)]"
                >
                  <Mail className="h-4 w-4 text-[var(--text-secondary)]" aria-hidden="true" />
                  Contact Me
                </Link>
                {profile ? (
                  <a
                    href={buildPublicResumeUrl()}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="inline-flex min-h-11 items-center gap-2 rounded-lg px-3.5 text-sm font-medium text-[var(--text-secondary)] transition-colors hover:bg-[var(--bg-muted)] hover:text-[var(--text-primary)]"
                  >
                    <Download className="h-4 w-4" aria-hidden="true" />
                    Resume
                  </a>
                ) : null}
              </div>
            </HeroReveal>

            {socialLinks.length > 0 ? (
              <HeroReveal delay={0.2}>
                <div className="flex flex-wrap items-center gap-x-4 gap-y-2 pt-1">
                  {socialLinks.map((link) => (
                    <a
                      key={`${link.platform}-${link.url}`}
                      href={link.url}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex min-h-11 items-center gap-1.5 py-1 text-xs font-medium text-[var(--text-secondary)] transition-colors hover:text-[var(--text-primary)] sm:min-h-0"
                    >
                      <SocialIcon platform={link.platform} className="h-3.5 w-3.5" />
                      <span>{link.label || link.platform}</span>
                    </a>
                  ))}
                </div>
              </HeroReveal>
            ) : null}
          </div>

          {/* Profile Portrait */}
          <HeroReveal delay={0.12} className="lg:col-span-5">
            <div className="mx-auto w-full max-w-[260px] space-y-2.5 sm:max-w-[300px] lg:mr-0 lg:ml-auto lg:max-w-[340px]">
              <ProfilePortrait
                fullName={ownerName}
                headline={headline}
                portraitMediaId={profile?.portraitMediaId}
                portraitMode={profile?.portraitMode ?? "STOCK"}
                priority
              />
              {profile?.publicEmail ? (
                <div className="flex items-center justify-between px-1 font-mono text-[11px] text-[var(--text-secondary)]">
                  <span>contact</span>
                  <a
                    href={`mailto:${profile.publicEmail}`}
                    className="truncate text-[var(--accent-primary)] hover:underline"
                  >
                    {profile.publicEmail}
                  </a>
                </div>
              ) : null}
            </div>
          </HeroReveal>
        </div>
      </section>

      {/* 01 / About & Stack */}
      <section id="about" className="mx-auto max-w-6xl px-4 py-16 sm:px-6 sm:py-20 lg:px-8">
        <FadeIn>
          <div className="grid gap-8 lg:grid-cols-12 lg:gap-12">
            <div className="lg:col-span-4">
              <p className="font-mono text-xs font-medium tracking-wider text-[var(--accent-primary)] uppercase">
                01 / About
              </p>
              <h2 className="mt-2 text-2xl font-bold tracking-tight text-[var(--text-primary)] sm:text-3xl">
                Background &amp; Technical Stack
              </h2>
              <Link
                href="/about"
                className="group mt-4 inline-flex items-center gap-1.5 text-sm font-medium text-[var(--accent-primary)] hover:underline"
              >
                Full biography &amp; education
                <ArrowRight
                  className="h-3.5 w-3.5 transition-transform duration-150 group-hover:translate-x-0.5"
                  aria-hidden="true"
                />
              </Link>
            </div>

            <div className="space-y-8 lg:col-span-8">
              {profile?.longBio ? (
                <p className="max-w-[65ch] text-base leading-relaxed text-[var(--text-secondary)]">
                  {profile.longBio.length > 420
                    ? `${profile.longBio.slice(0, 420).trim()}...`
                    : profile.longBio}
                </p>
              ) : null}

              {skills.length > 0 ? (
                <SkillBadgeGrid skills={skills} />
              ) : (
                <EmptyState
                  title="Skills not yet configured"
                  description="Technical skills grouped by category will appear here once added in the admin dashboard."
                />
              )}
            </div>
          </div>
        </FadeIn>
      </section>

      {/* 02 / Selected Work */}
      <section
        id="projects"
        className="border-y border-[var(--border-color)] bg-[var(--bg-card)]/40"
      >
        <div className="mx-auto max-w-6xl px-4 py-16 sm:px-6 sm:py-20 lg:px-8">
          <FadeIn>
            <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
              <div>
                <p className="font-mono text-xs font-medium tracking-wider text-[var(--accent-primary)] uppercase">
                  02 / Selected Work
                </p>
                <h2 className="mt-2 text-2xl font-bold tracking-tight text-[var(--text-primary)] sm:text-3xl">
                  Engineering Projects
                </h2>
              </div>
              <Link
                href="/projects"
                className="group inline-flex items-center gap-1.5 text-sm font-medium text-[var(--accent-primary)] hover:underline"
              >
                All projects ({projectsPage.totalElements})
                <ArrowRight
                  className="h-3.5 w-3.5 transition-transform duration-150 group-hover:translate-x-0.5"
                  aria-hidden="true"
                />
              </Link>
            </div>
          </FadeIn>

          <FadeIn delay={0.08} className="mt-10 space-y-6">
            {leadProject ? (
              <>
                <ProjectCard project={leadProject} variant="featured" />
                {secondaryProjects.length > 0 ? (
                  <div className="grid gap-6 md:grid-cols-2">
                    {secondaryProjects.map((project) => (
                      <ProjectCard key={project.slug} project={project} />
                    ))}
                  </div>
                ) : null}
              </>
            ) : (
              <EmptyState
                title="No published projects yet"
                description="Create and publish projects in the admin dashboard to showcase them here."
              />
            )}
          </FadeIn>
        </div>
      </section>

      {/* 03 / Experience */}
      <section id="experience" className="mx-auto max-w-6xl px-4 py-16 sm:px-6 sm:py-20 lg:px-8">
        <FadeIn>
          <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
            <div>
              <p className="font-mono text-xs font-medium tracking-wider text-[var(--accent-primary)] uppercase">
                03 / Experience
              </p>
              <h2 className="mt-2 text-2xl font-bold tracking-tight text-[var(--text-primary)] sm:text-3xl">
                Career History
              </h2>
            </div>
            <Link
              href="/about#education"
              className="group inline-flex items-center gap-1.5 text-sm font-medium text-[var(--accent-primary)] hover:underline"
            >
              Education &amp; credentials
              <ArrowRight
                className="h-3.5 w-3.5 transition-transform duration-150 group-hover:translate-x-0.5"
                aria-hidden="true"
              />
            </Link>
          </div>
        </FadeIn>

        <div className="mt-8">
          {experience.length > 0 ? (
            <ExperienceTimeline items={experience} />
          ) : (
            <EmptyState
              title="No experience entries yet"
              description="Professional roles and achievements will appear here once added in the admin dashboard."
            />
          )}
        </div>
      </section>

      {/* 04 / Writing */}
      <section
        id="blog"
        className="border-t border-[var(--border-color)] bg-[var(--bg-card)]/40"
      >
        <div className="mx-auto max-w-6xl px-4 py-16 sm:px-6 sm:py-20 lg:px-8">
          <FadeIn>
            <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
              <div>
                <p className="font-mono text-xs font-medium tracking-wider text-[var(--accent-primary)] uppercase">
                  04 / Writing
                </p>
                <h2 className="mt-2 text-2xl font-bold tracking-tight text-[var(--text-primary)] sm:text-3xl">
                  Technical Articles &amp; Notes
                </h2>
              </div>
              <Link
                href="/blog"
                className="group inline-flex items-center gap-1.5 text-sm font-medium text-[var(--accent-primary)] hover:underline"
              >
                All articles ({postsPage.totalElements})
                <ArrowRight
                  className="h-3.5 w-3.5 transition-transform duration-150 group-hover:translate-x-0.5"
                  aria-hidden="true"
                />
              </Link>
            </div>
          </FadeIn>

          <FadeIn delay={0.08} className="mt-8">
            {postsPage.content.length > 0 ? (
              <div className="rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)] px-5 py-2 sm:px-7">
                {postsPage.content.map((post) => (
                  <BlogCard key={post.slug} post={post} variant="row" />
                ))}
              </div>
            ) : (
              <EmptyState
                title="No published articles yet"
                description="Technical articles will appear here once published in the admin dashboard."
              />
            )}
          </FadeIn>
        </div>
      </section>

      {/* Contact CTA Section */}
      <section className="border-t border-[var(--border-color)]">
        <div className="mx-auto max-w-6xl px-4 py-16 sm:px-6 sm:py-20 lg:px-8">
          <FadeIn>
            <div className="flex flex-col justify-between gap-8 rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)] p-7 sm:p-10 lg:flex-row lg:items-center">
              <div className="max-w-xl space-y-2.5">
                <p className="font-mono text-xs font-medium tracking-wider text-[var(--accent-primary)] uppercase">
                  05 / Contact
                </p>
                <h2 className="text-2xl font-bold tracking-tight text-[var(--text-primary)] sm:text-3xl">
                  Let&apos;s build something reliable.
                </h2>
                <p className="text-sm leading-relaxed text-[var(--text-secondary)] sm:text-base">
                  Open to engineering roles, architecture discussions, and technical collaborations.
                </p>
              </div>
              <div className="flex flex-wrap items-center gap-3">
                <Link
                  href="/contact"
                  className="inline-flex min-h-11 items-center gap-2 rounded-lg bg-[var(--accent-primary)] px-5 text-sm font-medium text-white transition-all hover:bg-[var(--accent-primary-hover)] active:scale-[0.98]"
                >
                  <Mail className="h-4 w-4" aria-hidden="true" />
                  Send an Inquiry
                </Link>
                {profile?.publicEmail ? (
                  <a
                    href={`mailto:${profile.publicEmail}`}
                    className="inline-flex min-h-11 max-w-full items-center gap-2 rounded-lg border border-[var(--border-color)] bg-[var(--bg-primary)] px-4 py-2 font-mono text-xs font-medium break-all text-[var(--text-primary)] transition-colors hover:border-[var(--text-secondary)]/40 sm:break-normal"
                  >
                    {profile.publicEmail}
                  </a>
                ) : null}
              </div>
            </div>
          </FadeIn>
        </div>
      </section>
    </>
  );
}

export default function HomePage() {
  return (
    <Suspense
      fallback={
        <div className="mx-auto max-w-6xl space-y-8 px-4 py-16 sm:px-6 lg:px-8">
          <Skeleton className="h-64 w-full" />
          <div className="grid gap-6 md:grid-cols-2">
            <Skeleton className="h-64" />
            <Skeleton className="h-64" />
          </div>
        </div>
      }
    >
      <HomeContent />
    </Suspense>
  );
}
