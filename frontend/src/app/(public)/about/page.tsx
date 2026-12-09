import { Calendar, Download, GraduationCap, Mail, MapPin } from "lucide-react";
import type { Metadata } from "next";
import Link from "next/link";
import { Suspense } from "react";
import { JsonLd } from "@/components/JsonLd";
import { ExperienceTimeline } from "@/components/public/ExperienceTimeline";
import { SkillBadgeGrid } from "@/components/public/SkillBadgeGrid";
import { SocialIcon } from "@/components/public/SocialIcon";
import { Badge } from "@/components/ui/Badge";
import { EmptyState, Skeleton } from "@/components/ui/Feedback";
import {
  buildPublicResumeUrl,
  getPublicBlogPosts,
  getPublicEducation,
  getPublicExperience,
  getPublicProfile,
  getPublicProjects,
  getPublicSkills,
  getPublicSocialLinks,
} from "@/lib/api/public-client";
import { publicEnv } from "@/lib/env";
import { formatAvailabilityLabel, formatMonthYear } from "@/lib/format";
import { buildPageMetadata } from "@/lib/seo/metadata";
import { buildPersonJsonLd } from "@/lib/seo/structured-data";

export async function generateMetadata(): Promise<Metadata> {
  const profile = await getPublicProfile();
  return buildPageMetadata({
    siteUrl: publicEnv.siteUrl,
    siteName: profile?.fullName ?? publicEnv.appName,
    path: "/about",
    title: profile ? `About ${profile.fullName}` : "About",
    description:
      profile?.shortBio ??
      "Engineering background, technical skills, professional experience, and education.",
  });
}

async function AboutContent() {
  const [profile, skills, experience, education, socialLinks, projectsPage, postsPage] =
    await Promise.all([
      getPublicProfile(),
      getPublicSkills(),
      getPublicExperience(),
      getPublicEducation(),
      getPublicSocialLinks(),
      getPublicProjects(0, 1),
      getPublicBlogPosts(0, 1),
    ]);

  const personJsonLd = profile
    ? buildPersonJsonLd(profile, socialLinks, publicEnv.siteUrl)
    : null;

  return (
    <>
      {personJsonLd ? <JsonLd data={personJsonLd} /> : null}
      <div className="mx-auto max-w-6xl space-y-16 px-4 py-12 sm:px-6 sm:py-16 lg:px-8">
        {/* Header / Bio */}
        <section className="grid gap-10 lg:grid-cols-12 lg:items-start">
          <div className="space-y-5 lg:col-span-8">
            <div className="flex flex-wrap items-center gap-3">
              <Badge variant="accent">About</Badge>
              {profile?.availabilityStatus ? (
                <Badge variant="cyan">
                  {formatAvailabilityLabel(profile.availabilityStatus)}
                </Badge>
              ) : null}
              {profile?.locationDisplay ? (
                <span className="inline-flex items-center gap-1.5 text-xs text-[var(--text-secondary)]">
                  <MapPin className="h-3.5 w-3.5" aria-hidden="true" />
                  {profile.locationDisplay}
                </span>
              ) : null}
            </div>

            <h1 className="text-4xl font-extrabold tracking-tight text-[var(--text-primary)] sm:text-5xl">
              {profile?.fullName ?? "Developer Profile"}
            </h1>
            {profile?.headline ? (
              <p className="text-xl font-semibold text-[#635BFF] dark:text-[#9D97FF]">
                {profile.headline}
              </p>
            ) : null}

            <div className="space-y-4 text-base leading-relaxed text-[var(--text-secondary)]">
              {profile?.longBio ? (
                <p className="whitespace-pre-line">{profile.longBio}</p>
              ) : (
                <p>Profile biography will appear here once configured in the admin panel.</p>
              )}
            </div>

            <div className="flex flex-wrap items-center gap-3 pt-2">
              <a
                href={buildPublicResumeUrl()}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex h-10 items-center gap-2 rounded-xl bg-[#635BFF] px-5 text-sm font-semibold text-white shadow-sm hover:bg-[#5249F5]"
              >
                <Download className="h-4 w-4" aria-hidden="true" />
                Download Resume
              </a>
              <Link
                href="/contact"
                className="inline-flex h-10 items-center gap-2 rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)] px-5 text-sm font-semibold text-[var(--text-primary)] hover:border-[#635BFF]/40"
              >
                <Mail className="h-4 w-4 text-[#22C7D6]" aria-hidden="true" />
                Get in Touch
              </Link>
            </div>
          </div>

          <aside className="space-y-4 rounded-2xl border border-[var(--border-color)] bg-[var(--bg-card)] p-6 lg:col-span-4">
            <h2 className="text-sm font-bold tracking-wide text-[var(--text-primary)] uppercase">
              Portfolio Snapshot
            </h2>
            <dl className="grid grid-cols-2 gap-4">
              <div className="rounded-xl bg-[var(--bg-primary)] p-3.5">
                <dt className="text-xs text-[var(--text-secondary)]">Projects</dt>
                <dd className="mt-1 text-2xl font-bold text-[var(--text-primary)]">
                  {projectsPage.totalElements}
                </dd>
              </div>
              <div className="rounded-xl bg-[var(--bg-primary)] p-3.5">
                <dt className="text-xs text-[var(--text-secondary)]">Articles</dt>
                <dd className="mt-1 text-2xl font-bold text-[var(--text-primary)]">
                  {postsPage.totalElements}
                </dd>
              </div>
              <div className="rounded-xl bg-[var(--bg-primary)] p-3.5">
                <dt className="text-xs text-[var(--text-secondary)]">Skills</dt>
                <dd className="mt-1 text-2xl font-bold text-[var(--text-primary)]">
                  {skills.length}
                </dd>
              </div>
              <div className="rounded-xl bg-[var(--bg-primary)] p-3.5">
                <dt className="text-xs text-[var(--text-secondary)]">Roles</dt>
                <dd className="mt-1 text-2xl font-bold text-[var(--text-primary)]">
                  {experience.length}
                </dd>
              </div>
            </dl>

            {socialLinks.length > 0 ? (
              <div className="border-t border-[var(--border-color)] pt-4">
                <p className="mb-3 text-xs font-semibold tracking-wide text-[var(--text-secondary)] uppercase">
                  Connect
                </p>
                <div className="flex flex-wrap gap-2">
                  {socialLinks.map((link) => (
                    <a
                      key={`${link.platform}-${link.url}`}
                      href={link.url}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex items-center gap-1.5 rounded-lg border border-[var(--border-color)] bg-[var(--bg-primary)] px-3 py-1.5 text-xs font-medium text-[var(--text-secondary)] hover:border-[#635BFF]/40 hover:text-[var(--text-primary)]"
                    >
                      <SocialIcon platform={link.platform} className="h-3.5 w-3.5" />
                      {link.label || link.platform}
                    </a>
                  ))}
                </div>
              </div>
            ) : null}
          </aside>
        </section>

        {/* Skills */}
        <section className="space-y-6">
          <div>
            <Badge variant="cyan">Technical Toolkit</Badge>
            <h2 className="mt-2 text-2xl font-bold tracking-tight text-[var(--text-primary)]">
              Skills & Technologies
            </h2>
          </div>
          {skills.length > 0 ? (
            <SkillBadgeGrid skills={skills} />
          ) : (
            <EmptyState
              title="No skills listed yet"
              description="Skills added in the admin panel will be grouped here by category."
            />
          )}
        </section>

        {/* Experience */}
        <section className="space-y-6">
          <div>
            <Badge variant="accent">Career</Badge>
            <h2 className="mt-2 text-2xl font-bold tracking-tight text-[var(--text-primary)]">
              Experience
            </h2>
          </div>
          {experience.length > 0 ? (
            <ExperienceTimeline items={experience} />
          ) : (
            <EmptyState
              title="No experience records yet"
              description="Work history entries will appear here once added in the admin panel."
            />
          )}
        </section>

        {/* Education */}
        <section id="education" className="space-y-6">
          <div>
            <Badge variant="cyan">Academic</Badge>
            <h2 className="mt-2 text-2xl font-bold tracking-tight text-[var(--text-primary)]">
              Education
            </h2>
          </div>
          {education.length > 0 ? (
            <div className="grid gap-5 md:grid-cols-2">
              {education.map((edu, idx) => (
                <article
                  key={`${edu.institution}-${edu.qualification}-${idx}`}
                  className="rounded-2xl border border-[var(--border-color)] bg-[var(--bg-card)] p-6 shadow-xs"
                >
                  <div className="flex items-start justify-between gap-3">
                    <div className="flex items-start gap-3">
                      <span className="mt-0.5 flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-[#635BFF]/10 text-[#635BFF]">
                        <GraduationCap className="h-5 w-5" aria-hidden="true" />
                      </span>
                      <div>
                        <h3 className="text-base font-bold text-[var(--text-primary)]">
                          {edu.qualification}
                        </h3>
                        <p className="text-sm font-medium text-[#635BFF] dark:text-[#9D97FF]">
                          {edu.institution}
                        </p>
                        <p className="text-xs text-[var(--text-secondary)]">
                          {edu.fieldOfStudy}
                        </p>
                      </div>
                    </div>
                    <Badge variant="default" className="shrink-0">
                      <Calendar className="h-3 w-3" aria-hidden="true" />
                      {formatMonthYear(edu.startDate)} – {formatMonthYear(edu.endDate)}
                    </Badge>
                  </div>
                  {edu.description ? (
                    <p className="mt-4 text-sm leading-relaxed text-[var(--text-secondary)]">
                      {edu.description}
                    </p>
                  ) : null}
                </article>
              ))}
            </div>
          ) : (
            <EmptyState
              title="No education records yet"
              description="Academic qualifications will appear here once added in the admin panel."
            />
          )}
        </section>
      </div>
    </>
  );
}

export default function AboutPage() {
  return (
    <Suspense
      fallback={
        <div className="mx-auto max-w-6xl space-y-8 px-4 py-16 sm:px-6 lg:px-8">
          <Skeleton className="h-48 w-full" />
          <Skeleton className="h-64 w-full" />
        </div>
      }
    >
      <AboutContent />
    </Suspense>
  );
}
