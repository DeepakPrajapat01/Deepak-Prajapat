import { Mail, MapPin, MessageSquare } from "lucide-react";
import type { Metadata } from "next";
import { Suspense } from "react";
import { ContactForm } from "@/components/public/ContactForm";
import { SocialIcon } from "@/components/public/SocialIcon";
import { Skeleton } from "@/components/ui/Feedback";
import { getPublicBranding, getPublicProfile, getPublicSocialLinks } from "@/lib/api/public-client";
import { publicEnv } from "@/lib/env";
import { formatAvailabilityLabel } from "@/lib/format";
import { buildFaviconMetadata, buildPageMetadata } from "@/lib/seo/metadata";

export async function generateMetadata(): Promise<Metadata> {
  const [profile, branding] = await Promise.all([
    getPublicProfile(),
    getPublicBranding(),
  ]);
  return buildPageMetadata({
    siteUrl: publicEnv.siteUrl,
    siteName: profile?.fullName ?? publicEnv.appName,
    path: "/contact",
    title: "Contact",
    description:
      "Send a project inquiry, collaboration proposal, or engineering opportunity.",
    icons: buildFaviconMetadata(branding, publicEnv.apiBaseUrl),
  });
}

async function ContactContent() {
  const [profile, socialLinks] = await Promise.all([
    getPublicProfile(),
    getPublicSocialLinks(),
  ]);

  return (
    <div className="mx-auto max-w-6xl px-4 py-12 sm:px-6 sm:py-16 lg:px-8">
      <div className="max-w-2xl space-y-2.5">
        <p className="font-mono text-xs font-medium tracking-wider text-[var(--accent-primary)] uppercase">
          Contact
        </p>
        <h1 className="text-3xl font-bold tracking-tight text-[var(--text-primary)] sm:text-4xl">
          Start a Conversation
        </h1>
        <p className="text-base text-[var(--text-secondary)]">
          Whether you&apos;re hiring for a senior engineering role, looking for technical
          consulting, or exploring a collaboration, send a message below.
        </p>
      </div>

      <div className="mt-10 grid gap-8 lg:grid-cols-12">
        <aside className="space-y-6 lg:col-span-5">
          <div className="rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)] p-6">
            <h2 className="font-mono text-xs font-medium tracking-wider text-[var(--text-secondary)] uppercase">
              Direct Channels
            </h2>

            <div className="mt-5 space-y-4">
              {profile?.availabilityStatus ? (
                <div className="flex items-start gap-3">
                  <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg border border-[var(--border-color)] bg-[var(--bg-muted)] text-emerald-600 dark:text-emerald-400">
                    <MessageSquare className="h-4 w-4" aria-hidden="true" />
                  </span>
                  <div>
                    <p className="font-mono text-[11px] tracking-wide text-[var(--text-secondary)] uppercase">
                      Availability
                    </p>
                    <p className="text-sm font-medium text-[var(--text-primary)]">
                      {formatAvailabilityLabel(profile.availabilityStatus)}
                    </p>
                    {profile.availabilityMessage ? (
                      <p className="text-xs text-[var(--text-secondary)]">
                        {profile.availabilityMessage}
                      </p>
                    ) : null}
                  </div>
                </div>
              ) : null}

              {profile?.publicEmail ? (
                <div className="flex items-start gap-3">
                  <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg border border-[var(--border-color)] bg-[var(--bg-muted)] text-[var(--accent-primary)]">
                    <Mail className="h-4 w-4" aria-hidden="true" />
                  </span>
                  <div>
                    <p className="font-mono text-[11px] tracking-wide text-[var(--text-secondary)] uppercase">
                      Email
                    </p>
                    <a
                      href={`mailto:${profile.publicEmail}`}
                      className="font-mono text-sm font-medium break-all text-[var(--accent-primary)] hover:underline"
                    >
                      {profile.publicEmail}
                    </a>
                  </div>
                </div>
              ) : null}

              {profile?.locationDisplay ? (
                <div className="flex items-start gap-3">
                  <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg border border-[var(--border-color)] bg-[var(--bg-muted)] text-[var(--text-secondary)]">
                    <MapPin className="h-4 w-4" aria-hidden="true" />
                  </span>
                  <div>
                    <p className="font-mono text-[11px] tracking-wide text-[var(--text-secondary)] uppercase">
                      Location
                    </p>
                    <p className="text-sm font-medium text-[var(--text-primary)]">
                      {profile.locationDisplay}
                    </p>
                  </div>
                </div>
              ) : null}
            </div>

            {socialLinks.length > 0 ? (
              <div className="mt-6 border-t border-[var(--border-color)] pt-5">
                <p className="mb-3 font-mono text-[11px] tracking-wide text-[var(--text-secondary)] uppercase">
                  Social Profiles
                </p>
                <div className="flex flex-wrap gap-2">
                  {socialLinks.map((link) => (
                    <a
                      key={`${link.platform}-${link.url}`}
                      href={link.url}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex min-h-11 items-center gap-2 rounded-lg border border-[var(--border-color)] bg-[var(--bg-primary)] px-3 py-1.5 text-xs font-medium text-[var(--text-secondary)] transition-colors hover:border-[var(--accent-primary)]/40 hover:text-[var(--text-primary)] sm:min-h-0"
                    >
                      <SocialIcon platform={link.platform} className="h-3.5 w-3.5" />
                      {link.label || link.platform}
                    </a>
                  ))}
                </div>
              </div>
            ) : null}
          </div>
        </aside>

        <div className="rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)] p-6 sm:p-8 lg:col-span-7">
          <ContactForm />
        </div>
      </div>
    </div>
  );
}

export default function ContactPage() {
  return (
    <Suspense
      fallback={
        <div className="mx-auto max-w-6xl space-y-6 px-4 py-16 sm:px-6 lg:px-8">
          <Skeleton className="h-24 w-1/2" />
          <Skeleton className="h-96 w-full" />
        </div>
      }
    >
      <ContactContent />
    </Suspense>
  );
}
