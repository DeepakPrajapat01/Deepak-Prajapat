import { Download, GraduationCap, Mail, MapPin } from "lucide-react";
import type { Metadata } from "next";
import Link from "next/link";
import { Suspense } from "react";
import { JsonLd } from "@/components/JsonLd";
import { ExperienceTimeline } from "@/components/public/ExperienceTimeline";
import { ProfilePortrait } from "@/components/public/ProfilePortrait";
import { SkillBadgeGrid } from "@/components/public/SkillBadgeGrid";
import { SocialIcon } from "@/components/public/SocialIcon";
import { EmptyState, Skeleton } from "@/components/ui/Feedback";
import {
  buildPublicResumeUrl,
  getPublicBranding,
  getPublicEducation,
  getPublicExperience,
  getPublicProfile,
  getPublicSkills,
  getPublicSocialLinks,
} from "@/lib/api/public-client";
import { publicEnv } from "@/lib/env";
import { formatAvailabilityLabel, formatMonthYear } from "@/lib/format";
import { buildFaviconMetadata, buildPageMetadata } from "@/lib/seo/metadata";
import { buildPersonJsonLd } from "@/lib/seo/structured-data";

export async function generateMetadata(): Promise<Metadata> {
  const [profile, branding] = await Promise.all([
    getPublicProfile(),
    getPublicBranding(),
  ]);
  return buildPageMetadata({
    siteUrl: publicEnv.siteUrl,
    siteName: profile?.fullName ?? publicEnv.appName,
    path: "/about",
    title: profile ? `About ${profile.fullName}` : "About",
    description:
      profile?.shortBio ??
      "Engineering background, technical skills, professional experience, and education.",
    icons: buildFaviconMetadata(branding, publicEnv.apiBaseUrl),
  });
}

async function AboutContent() {
  const [profile, skills, experience, education, socialLinks] =
    await Promise.all([
      getPublicProfile(),
      getPublicSkills(),
      getPublicExperience(),
      getPublicEducation(),
      getPublicSocialLinks(),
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
            <div className="flex flex-wrap items-center gap-3 font-mono text-xs text-[var(--text-secondary)]">
              <span className="font-medium tracking-wider text-[var(--accent-primary)] uppercase">
                About
              </span>
              {profile?.availabilityStatus ? (
                <span className="rounded-md border border-[var(--border-color)] bg-[var(--bg-card)] px-2 py-0.5 text-[var(--text-primary)]">
                  {formatAvailabilityLabel(profile.availabilityStatus)}
                </span>
              ) : null}
              {profile?.locationDisplay ? (
                <span className="inline-flex items-center gap-1.5">
                  <MapPin className="h-3.5 w-3.5" aria-hidden="true" />
                  {profile.locationDisplay}
                </span>
              ) : null}
            </div>

            <h1 className="text-3xl font-bold tracking-tight text-[var(--text-primary)] sm:text-4xl lg:text-5xl">
              {profile?.fullName ?? "Developer Profile"}
            </h1>
            {profile?.headline ? (
              <p className="text-lg font-medium text-[var(--accent-primary)] sm:text-xl">
                {profile.headline}
              </p>
            ) : null}

            <div className="max-w-[65ch] space-y-4 text-base leading-relaxed text-[var(--text-secondary)]">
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
                className="inline-flex h-10 items-center gap-2 rounded-lg bg-[var(--accent-primary)] px-5 text-sm font-medium text-white transition-colors hover:bg-[var(--accent-primary-hover)]"
              >
                <Download className="h-4 w-4" aria-hidden="true" />
                Download Resume
              </a>
              <Link
                href="/contact"
                className="inline-flex h-10 items-center gap-2 rounded-lg border border-[var(--border-color)] bg-[var(--bg-card)] px-5 text-sm font-medium text-[var(--text-primary)] transition-colors hover:border-[var(--text-secondary)]/40"
              >
                <Mail className="h-4 w-4 text-[var(--text-secondary)]" aria-hidden="true" />
                Get in Touch
              </Link>
            </div>
          </div>

          <aside className="space-y-4 lg:col-span-4">
            <div className="mx-auto max-w-[260px] lg:max-w-none">
              <ProfilePortrait
                fullName={profile?.fullName ?? publicEnv.appName}
                headline={profile?.headline ?? "Software Developer"}
                portraitMediaId={profile?.portraitMediaId}
                portraitMode={profile?.portraitMode ?? "STOCK"}
                priority={false}
              />
            </div>

            <div className="overflow-hidden rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)]">
              <div className="border-b border-[var(--border-color)] bg-[var(--bg-muted)]/60 px-5 py-3">
                <h2 className="font-mono text-xs font-medium tracking-wider text-[var(--text-secondary)] uppercase">
                  Details
                </h2>
              </div>
            <dl className="divide-y divide-[var(--border-color)] text-sm">
              {profile?.availabilityStatus ? (
                <div className="px-5 py-3.5">
                  <dt className="font-mono text-[11px] text-[var(--text-secondary)] uppercase">
                    Status
                  </dt>
                  <dd className="mt-1 font-medium text-[var(--text-primary)]">
                    {formatAvailabilityLabel(profile.availabilityStatus)}
                  </dd>
                  {profile.availabilityMessage ? (
                    <dd className="mt-0.5 text-xs text-[var(--text-secondary)]">
                      {profile.availabilityMessage}
                    </dd>
                  ) : null}
                </div>
              ) : null}

              {profile?.locationDisplay ? (
                <div className="px-5 py-3.5">
                  <dt className="font-mono text-[11px] text-[var(--text-secondary)] uppercase">
                    Location
                  </dt>
                  <dd className="mt-1 text-[var(--text-primary)]">{profile.locationDisplay}</dd>
                </div>
              ) : null}

              {profile?.publicEmail ? (
                <div className="px-5 py-3.5">
                  <dt className="font-mono text-[11px] text-[var(--text-secondary)] uppercase">
                    Email
                  </dt>
                  <dd className="mt-1">
                    <a
                      href={`mailto:${profile.publicEmail}`}
                      className="font-mono text-xs break-all text-[var(--accent-primary)] hover:underline"
                    >
                      {profile.publicEmail}
                    </a>
                  </dd>
                </div>
              ) : null}

              {socialLinks.length > 0 ? (
                <div className="px-5 py-4">
                  <dt className="mb-2.5 font-mono text-[11px] text-[var(--text-secondary)] uppercase">
                    Links
                  </dt>
                  <dd className="flex flex-wrap gap-2">
                    {socialLinks.map((link) => (
                      <a
                        key={`${link.platform}-${link.url}`}
                        href={link.url}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="inline-flex min-h-11 items-center gap-1.5 rounded-md border border-[var(--border-color)] bg-[var(--bg-primary)] px-3 py-1.5 text-xs font-medium text-[var(--text-secondary)] transition-colors hover:border-[var(--accent-primary)]/40 hover:text-[var(--text-primary)] sm:min-h-0 sm:px-2.5"
                      >
                        <SocialIcon platform={link.platform} className="h-3.5 w-3.5" />
                        {link.label || link.platform}
                      </a>
                    ))}
                  </dd>
                </div>
              ) : null}
            </dl>
            </div>
          </aside>
        </section>

        {/* Skills */}
        <section className="space-y-6">
          <div>
            <p className="font-mono text-xs font-medium tracking-wider text-[var(--accent-primary)] uppercase">
              Technical Toolkit
            </p>
            <h2 className="mt-1.5 text-2xl font-bold tracking-tight text-[var(--text-primary)]">
              Skills &amp; Technologies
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
            <p className="font-mono text-xs font-medium tracking-wider text-[var(--accent-primary)] uppercase">
              Career
            </p>
            <h2 className="mt-1.5 text-2xl font-bold tracking-tight text-[var(--text-primary)]">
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
            <p className="font-mono text-xs font-medium tracking-wider text-[var(--accent-primary)] uppercase">
              Academic
            </p>
            <h2 className="mt-1.5 text-2xl font-bold tracking-tight text-[var(--text-primary)]">
              Education
            </h2>
          </div>
          {education.length > 0 ? (
            <div className="grid gap-5 md:grid-cols-2">
              {education.map((edu, idx) => (
                <article
                  key={`${edu.institution}-${edu.qualification}-${idx}`}
                  className="rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)] p-6"
                >
                  <div className="flex flex-wrap items-start justify-between gap-3">
                    <div className="flex items-start gap-3">
                      <span className="mt-0.5 flex h-9 w-9 shrink-0 items-center justify-center rounded-lg border border-[var(--border-color)] bg-[var(--bg-muted)] text-[var(--accent-primary)]">
                        <GraduationCap className="h-4 w-4" aria-hidden="true" />
                      </span>
                      <div>
                        <h3 className="text-base font-semibold text-[var(--text-primary)]">
                          {edu.qualification}
                        </h3>
                        <p className="text-sm font-medium text-[var(--accent-primary)]">
                          {edu.institution}
                        </p>
                        <p className="text-xs text-[var(--text-secondary)]">
                          {edu.fieldOfStudy}
                        </p>
                      </div>
                    </div>
                    <span className="font-mono text-xs text-[var(--text-secondary)] tabular-nums">
                      {formatMonthYear(edu.startDate)} — {formatMonthYear(edu.endDate)}
                    </span>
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
              title="No education entries yet"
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
        <div className="mx-auto max-w-6xl space-y-6 px-4 py-16 sm:px-6 lg:px-8">
          <Skeleton className="h-40 w-full" />
          <Skeleton className="h-64 w-full" />
        </div>
      }
    >
      <AboutContent />
    </Suspense>
  );
}
