import type { Metadata } from "next";
import { Suspense } from "react";
import { JsonLd } from "@/components/JsonLd";
import {
  getPublicEducation,
  getPublicExperience,
  getPublicProfile,
  getPublicSkills,
  getPublicSocialLinks,
} from "@/lib/api/public-client";
import { publicEnv } from "@/lib/env";
import { buildPageMetadata } from "@/lib/seo/metadata";
import { buildPersonJsonLd } from "@/lib/seo/structured-data";

export async function generateMetadata(): Promise<Metadata> {
  const profile = await getPublicProfile();
  const title = profile ? `About ${profile.fullName}` : "About";
  const description =
    profile?.shortBio ??
    "Professional background, technical skills, work experience, and education.";

  return buildPageMetadata({
    siteUrl: publicEnv.siteUrl,
    siteName: publicEnv.appName,
    path: "/about",
    title,
    description,
    type: "website",
  });
}

async function AboutContent() {
  const [profile, skills, experience, education, socialLinks] = await Promise.all([
    getPublicProfile(),
    getPublicSkills(),
    getPublicExperience(),
    getPublicEducation(),
    getPublicSocialLinks(),
  ]);

  return (
    <>
      {profile ? (
        <JsonLd data={buildPersonJsonLd(profile, socialLinks, publicEnv.siteUrl)} />
      ) : null}

      <section className="space-y-4">
        <h1 className="text-3xl font-semibold tracking-tight text-neutral-900 dark:text-neutral-50">
          {profile ? `About ${profile.fullName}` : "About"}
        </h1>
        {profile?.headline ? (
          <p className="text-lg font-medium text-neutral-700 dark:text-neutral-300">
            {profile.headline}
          </p>
        ) : null}
        <p className="max-w-3xl whitespace-pre-line text-base leading-relaxed text-neutral-600 dark:text-neutral-400">
          {profile?.longBio ?? "Profile details will appear here once configured."}
        </p>
      </section>

      {skills.length > 0 ? (
        <section aria-labelledby="skills-heading" className="space-y-4">
          <h2 id="skills-heading" className="text-xl font-semibold text-neutral-900 dark:text-neutral-50">
            Skills
          </h2>
          <ul className="flex flex-wrap gap-2">
            {skills.map((skill) => (
              <li
                key={`${skill.category}-${skill.name}`}
                className="rounded-md border border-neutral-200 px-3 py-1 text-sm text-neutral-700 dark:border-neutral-800 dark:text-neutral-300"
              >
                {skill.name}
              </li>
            ))}
          </ul>
        </section>
      ) : null}

      {experience.length > 0 ? (
        <section aria-labelledby="experience-heading" className="space-y-4">
          <h2 id="experience-heading" className="text-xl font-semibold text-neutral-900 dark:text-neutral-50">
            Experience
          </h2>
          <ul className="space-y-4">
            {experience.map((item) => (
              <li
                key={`${item.organization}-${item.role}-${item.startDate}`}
                className="rounded-lg border border-neutral-200 p-4 dark:border-neutral-800"
              >
                <h3 className="text-base font-semibold text-neutral-900 dark:text-neutral-50">
                  {item.role} — {item.organization}
                </h3>
                <p className="mt-1 text-xs text-neutral-500">
                  {item.startDate} – {item.endDate ?? "Present"}
                  {item.location ? ` · ${item.location}` : ""}
                </p>
                <p className="mt-2 text-sm text-neutral-600 dark:text-neutral-400">
                  {item.description}
                </p>
              </li>
            ))}
          </ul>
        </section>
      ) : null}

      {education.length > 0 ? (
        <section aria-labelledby="education-heading" className="space-y-4">
          <h2 id="education-heading" className="text-xl font-semibold text-neutral-900 dark:text-neutral-50">
            Education
          </h2>
          <ul className="space-y-4">
            {education.map((edu) => (
              <li
                key={`${edu.institution}-${edu.qualification}-${edu.startDate}`}
                className="rounded-lg border border-neutral-200 p-4 dark:border-neutral-800"
              >
                <h3 className="text-base font-semibold text-neutral-900 dark:text-neutral-50">
                  {edu.qualification} in {edu.fieldOfStudy}
                </h3>
                <p className="mt-1 text-xs text-neutral-500">
                  {edu.institution} · {edu.startDate} – {edu.endDate ?? "Present"}
                </p>
                {edu.description ? (
                  <p className="mt-2 text-sm text-neutral-600 dark:text-neutral-400">
                    {edu.description}
                  </p>
                ) : null}
              </li>
            ))}
          </ul>
        </section>
      ) : null}
    </>
  );
}

export default function AboutPage() {
  return (
    <main className="mx-auto flex w-full max-w-5xl flex-1 flex-col gap-12 px-6 py-16">
      <Suspense fallback={<p className="text-sm text-neutral-500">Loading profile…</p>}>
        <AboutContent />
      </Suspense>
    </main>
  );
}
