import {
  ArrowRight,
  BookOpen,
  Briefcase,
  Code2,
  Download,
  FolderKanban,
  Mail,
  MapPin,
  Sparkles,
} from "lucide-react";
import type { Metadata } from "next";
import Link from "next/link";
import { Suspense } from "react";
import { JsonLd } from "@/components/JsonLd";
import { BlogCard } from "@/components/public/BlogCard";
import { ExperienceTimeline } from "@/components/public/ExperienceTimeline";
import { ProjectCard } from "@/components/public/ProjectCard";
import { SkillBadgeGrid } from "@/components/public/SkillBadgeGrid";
import { SocialIcon } from "@/components/public/SocialIcon";
import { Badge } from "@/components/ui/Badge";
import { EmptyState, Skeleton } from "@/components/ui/Feedback";
import { FadeIn, HeroReveal } from "@/components/ui/Motion";
import {
  buildPublicResumeUrl,
  getPublicBlogPosts,
  getPublicExperience,
  getPublicProfile,
  getPublicProjects,
  getPublicSkills,
  getPublicSocialLinks,
} from "@/lib/api/public-client";
import { publicEnv } from "@/lib/env";
import { formatAvailabilityLabel, getInitials } from "@/lib/format";
import { buildPageMetadata } from "@/lib/seo/metadata";
import { buildPersonJsonLd, buildWebSiteJsonLd } from "@/lib/seo/structured-data";

export async function generateMetadata(): Promise<Metadata> {
  const profile = await getPublicProfile();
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
  });
}

async function HomeContent() {
  const [profile, skills, experience, projectsPage, postsPage, socialLinks] =
    await Promise.all([
      getPublicProfile(),
      getPublicSkills(),
      getPublicExperience(),
      getPublicProjects(0, 6),
      getPublicBlogPosts(0, 3),
      getPublicSocialLinks(),
    ]);

  const ownerName = profile?.fullName || publicEnv.appName;
  const headline = profile?.headline || "Full-Stack Software Engineer";
  const shortBio =
    profile?.shortBio ||
    "Designing resilient backend systems, clean APIs, and modern web applications.";
  const availabilityLabel = formatAvailabilityLabel(profile?.availabilityStatus);
  const isAvailable =
    (profile?.availabilityStatus ?? "AVAILABLE").toUpperCase().includes("AVAILABLE") ||
    (profile?.availabilityStatus ?? "").toUpperCase().includes("OPEN");

  const featuredProjects = projectsPage.content.filter((p) => p.featured).slice(0, 3);
  const displayedProjects =
    featuredProjects.length > 0 ? featuredProjects : projectsPage.content.slice(0, 3);

  const stats = [
    {
      label: "Published Projects",
      value: projectsPage.totalElements,
      icon: FolderKanban,
    },
    {
      label: "Technical Articles",
      value: postsPage.totalElements,
      icon: BookOpen,
    },
    {
      label: "Core Technologies",
      value: skills.length,
      icon: Code2,
    },
    {
      label: "Career Roles",
      value: experience.length,
      icon: Briefcase,
    },
  ];

  const websiteJsonLd = buildWebSiteJsonLd(publicEnv.siteUrl, ownerName, shortBio);
  const personJsonLd = profile
    ? buildPersonJsonLd(profile, socialLinks, publicEnv.siteUrl)
    : null;

  return (
    <>
      <JsonLd data={websiteJsonLd} />
      {personJsonLd ? <JsonLd data={personJsonLd} /> : null}

      {/* Hero Section */}
      <section className="relative overflow-hidden border-b border-[var(--border-color)]">
        <div
          aria-hidden="true"
          className="pointer-events-none absolute inset-0 -z-10 bg-[radial-gradient(ellipse_at_top_right,_rgba(99,91,255,0.14),_transparent_55%),radial-gradient(ellipse_at_bottom_left,_rgba(34,199,214,0.12),_transparent_50%)]"
        />

        <div className="mx-auto grid max-w-6xl gap-12 px-4 py-16 sm:px-6 sm:py-24 lg:grid-cols-12 lg:items-center lg:px-8">
          <div className="space-y-6 lg:col-span-7">
            <HeroReveal>
              <div className="flex flex-wrap items-center gap-3">
                <Badge variant={isAvailable ? "success" : "default"} className="px-3 py-1">
                  <span
                    className={`h-2 w-2 rounded-full ${
                      isAvailable ? "bg-emerald-500 animate-pulse" : "bg-slate-400"
                    }`}
                  />
                  {availabilityLabel}
                </Badge>
                {profile?.locationDisplay ? (
                  <span className="inline-flex items-center gap-1.5 text-xs font-medium text-[var(--text-secondary)]">
                    <MapPin className="h-3.5 w-3.5 text-[#22C7D6]" aria-hidden="true" />
                    {profile.locationDisplay}
                  </span>
                ) : null}
              </div>
            </HeroReveal>

            <HeroReveal delay={0.05}>
              <h1 className="text-4xl font-extrabold tracking-tight text-[var(--text-primary)] sm:text-5xl lg:text-6xl">
                {ownerName}
              </h1>
              <p className="mt-3 bg-gradient-to-r from-[#635BFF] to-[#22C7D6] bg-clip-text text-xl font-bold text-transparent sm:text-2xl">
                {headline}
              </p>
            </HeroReveal>

            <HeroReveal delay={0.1}>
              <p className="max-w-2xl text-base leading-relaxed text-[var(--text-secondary)] sm:text-lg">
                {shortBio}
              </p>
              {profile?.availabilityMessage ? (
                <p className="mt-2 text-sm font-medium text-[var(--text-primary)]">
                  {profile.availabilityMessage}
                </p>
              ) : null}
            </HeroReveal>

            <HeroReveal delay={0.15}>
              <div className="flex flex-wrap items-center gap-3 pt-2">
                <Link
                  href="/projects"
                  className="inline-flex h-11 items-center gap-2 rounded-xl bg-[#635BFF] px-6 text-sm font-semibold text-white shadow-md shadow-[#635BFF]/25 transition-all hover:bg-[#5249F5]"
                >
                  View Projects
                  <ArrowRight className="h-4 w-4" aria-hidden="true" />
                </Link>
                <a
                  href={buildPublicResumeUrl()}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex h-11 items-center gap-2 rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)] px-5 text-sm font-semibold text-[var(--text-primary)] transition-colors hover:border-[#635BFF]/40 hover:bg-[var(--bg-muted)]"
                >
                  <Download className="h-4 w-4 text-[#635BFF]" aria-hidden="true" />
                  Download Resume
                </a>
                <Link
                  href="/contact"
                  className="inline-flex h-11 items-center gap-2 rounded-xl border border-[var(--border-color)] bg-transparent px-5 text-sm font-semibold text-[var(--text-primary)] transition-colors hover:border-[#22C7D6]/50 hover:bg-[#22C7D6]/10"
                >
                  <Mail className="h-4 w-4 text-[#22C7D6]" aria-hidden="true" />
                  Contact
                </Link>
              </div>
            </HeroReveal>

            {socialLinks.length > 0 ? (
              <HeroReveal delay={0.2}>
                <div className="flex flex-wrap items-center gap-2.5 pt-2">
                  {socialLinks.map((link) => (
                    <a
                      key={`${link.platform}-${link.url}`}
                      href={link.url}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex items-center gap-2 rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)] px-3.5 py-2 text-xs font-medium text-[var(--text-secondary)] transition-colors hover:border-[#635BFF]/40 hover:text-[var(--text-primary)]"
                    >
                      <SocialIcon platform={link.platform} className="h-3.5 w-3.5" />
                      <span>{link.label || link.platform}</span>
                    </a>
                  ))}
                </div>
              </HeroReveal>
            ) : null}
          </div>

          <HeroReveal delay={0.12} className="lg:col-span-5">
            <div className="relative rounded-3xl border border-[var(--border-color)] bg-[var(--bg-card)] p-7 shadow-xl shadow-[#635BFF]/5">
              <div className="flex items-center gap-4">
                <div className="flex h-16 w-16 shrink-0 items-center justify-center rounded-2xl bg-gradient-to-br from-[#635BFF] to-[#22C7D6] text-xl font-bold text-white shadow-lg shadow-[#635BFF]/25">
                  {getInitials(ownerName)}
                </div>
                <div className="min-w-0">
                  <p className="truncate text-base font-bold text-[var(--text-primary)]">
                    {ownerName}
                  </p>
                  <p className="truncate text-sm text-[var(--text-secondary)]">{headline}</p>
                  {profile?.publicEmail ? (
                    <a
                      href={`mailto:${profile.publicEmail}`}
                      className="mt-1 inline-block truncate text-xs font-medium text-[#635BFF] hover:underline dark:text-[#9D97FF]"
                    >
                      {profile.publicEmail}
                    </a>
                  ) : null}
                </div>
              </div>

              <div className="mt-6 grid grid-cols-2 gap-3">
                {stats.map((stat) => {
                  const Icon = stat.icon;
                  return (
                    <div
                      key={stat.label}
                      className="rounded-2xl border border-[var(--border-color)] bg-[var(--bg-primary)] p-4"
                    >
                      <div className="flex items-center justify-between">
                        <Icon className="h-4 w-4 text-[#635BFF]" aria-hidden="true" />
                      </div>
                      <p className="mt-2 text-2xl font-extrabold tracking-tight text-[var(--text-primary)]">
                        {stat.value}
                      </p>
                      <p className="text-xs text-[var(--text-secondary)]">{stat.label}</p>
                    </div>
                  );
                })}
              </div>
            </div>
          </HeroReveal>
        </div>
      </section>

      {/* About & Skills Section */}
      <section id="about" className="mx-auto max-w-6xl px-4 py-16 sm:px-6 sm:py-20 lg:px-8">
        <FadeIn>
          <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
            <div>
              <Badge variant="accent">About & Capabilities</Badge>
              <h2 className="mt-3 text-3xl font-bold tracking-tight text-[var(--text-primary)]">
                Engineering Background & Stack
              </h2>
            </div>
            <Link
              href="/about"
              className="inline-flex items-center gap-1.5 text-sm font-semibold text-[#635BFF] hover:underline dark:text-[#9D97FF]"
            >
              Full biography & education
              <ArrowRight className="h-4 w-4" aria-hidden="true" />
            </Link>
          </div>

          {profile?.longBio ? (
            <p className="mt-4 max-w-3xl text-base leading-relaxed text-[var(--text-secondary)]">
              {profile.longBio.length > 360
                ? `${profile.longBio.slice(0, 360).trim()}...`
                : profile.longBio}
            </p>
          ) : null}
        </FadeIn>

        <FadeIn delay={0.08} className="mt-10">
          {skills.length > 0 ? (
            <SkillBadgeGrid skills={skills} />
          ) : (
            <EmptyState
              title="Skills not yet configured"
              description="Technical skills grouped by category will appear here once added in the admin dashboard."
            />
          )}
        </FadeIn>
      </section>

      {/* Featured Projects Section */}
      <section
        id="projects"
        className="border-y border-[var(--border-color)] bg-[var(--bg-card)]/40"
      >
        <div className="mx-auto max-w-6xl px-4 py-16 sm:px-6 sm:py-20 lg:px-8">
          <FadeIn>
            <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
              <div>
                <Badge variant="cyan">
                  <Sparkles className="h-3 w-3" aria-hidden="true" />
                  Selected Work
                </Badge>
                <h2 className="mt-3 text-3xl font-bold tracking-tight text-[var(--text-primary)]">
                  Featured Projects
                </h2>
              </div>
              <Link
                href="/projects"
                className="inline-flex items-center gap-1.5 text-sm font-semibold text-[#635BFF] hover:underline dark:text-[#9D97FF]"
              >
                Explore all projects ({projectsPage.totalElements})
                <ArrowRight className="h-4 w-4" aria-hidden="true" />
              </Link>
            </div>
          </FadeIn>

          <FadeIn delay={0.08} className="mt-10">
            {displayedProjects.length > 0 ? (
              <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-3">
                {displayedProjects.map((project) => (
                  <ProjectCard key={project.slug} project={project} />
                ))}
              </div>
            ) : (
              <EmptyState
                title="No published projects yet"
                description="Create and publish projects in the admin dashboard to showcase them here."
              />
            )}
          </FadeIn>
        </div>
      </section>

      {/* Experience Section */}
      <section id="experience" className="mx-auto max-w-6xl px-4 py-16 sm:px-6 sm:py-20 lg:px-8">
        <FadeIn>
          <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
            <div>
              <Badge variant="accent">Career Timeline</Badge>
              <h2 className="mt-3 text-3xl font-bold tracking-tight text-[var(--text-primary)]">
                Professional Experience
              </h2>
            </div>
            <Link
              href="/about#education"
              className="inline-flex items-center gap-1.5 text-sm font-semibold text-[#635BFF] hover:underline dark:text-[#9D97FF]"
            >
              View education
              <ArrowRight className="h-4 w-4" aria-hidden="true" />
            </Link>
          </div>
        </FadeIn>

        <FadeIn delay={0.08} className="mt-10">
          {experience.length > 0 ? (
            <ExperienceTimeline items={experience} />
          ) : (
            <EmptyState
              title="No experience entries yet"
              description="Professional roles and achievements will appear here once added in the admin dashboard."
            />
          )}
        </FadeIn>
      </section>

      {/* Blog Section */}
      <section
        id="blog"
        className="border-t border-[var(--border-color)] bg-[var(--bg-card)]/40"
      >
        <div className="mx-auto max-w-6xl px-4 py-16 sm:px-6 sm:py-20 lg:px-8">
          <FadeIn>
            <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
              <div>
                <Badge variant="cyan">Writing & Notes</Badge>
                <h2 className="mt-3 text-3xl font-bold tracking-tight text-[var(--text-primary)]">
                  Latest Articles
                </h2>
              </div>
              <Link
                href="/blog"
                className="inline-flex items-center gap-1.5 text-sm font-semibold text-[#635BFF] hover:underline dark:text-[#9D97FF]"
              >
                Read all articles ({postsPage.totalElements})
                <ArrowRight className="h-4 w-4" aria-hidden="true" />
              </Link>
            </div>
          </FadeIn>

          <FadeIn delay={0.08} className="mt-10">
            {postsPage.content.length > 0 ? (
              <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-3">
                {postsPage.content.map((post) => (
                  <BlogCard key={post.slug} post={post} />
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
      <section className="mx-auto max-w-6xl px-4 py-16 sm:px-6 sm:py-20 lg:px-8">
        <FadeIn>
          <div className="relative overflow-hidden rounded-3xl border border-[#635BFF]/25 bg-gradient-to-br from-[#635BFF]/10 via-[var(--bg-card)] to-[#22C7D6]/10 p-8 sm:p-12">
            <div className="flex flex-col justify-between gap-8 lg:flex-row lg:items-center">
              <div className="max-w-2xl space-y-3">
                <Badge variant="accent">Let&apos;s Work Together</Badge>
                <h2 className="text-3xl font-bold tracking-tight text-[var(--text-primary)]">
                  Have a role, architecture challenge, or product idea?
                </h2>
                <p className="text-base text-[var(--text-secondary)]">
                  Reach out directly through the inquiry form or connect via email and social channels.
                </p>
              </div>
              <div className="flex flex-wrap items-center gap-3">
                <Link
                  href="/contact"
                  className="inline-flex h-11 items-center gap-2 rounded-xl bg-[#635BFF] px-6 text-sm font-semibold text-white shadow-md shadow-[#635BFF]/25 transition-colors hover:bg-[#5249F5]"
                >
                  <Mail className="h-4 w-4" aria-hidden="true" />
                  Send an Inquiry
                </Link>
                {profile?.publicEmail ? (
                  <a
                    href={`mailto:${profile.publicEmail}`}
                    className="inline-flex h-11 items-center gap-2 rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)] px-5 text-sm font-semibold text-[var(--text-primary)] transition-colors hover:border-[#635BFF]/40"
                  >
                    {profile.publicEmail}
                  </a>
                ) : null}
              </div>
            </div>
          </div>
        </FadeIn>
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
          <div className="grid gap-6 md:grid-cols-3">
            <Skeleton className="h-64" />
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
