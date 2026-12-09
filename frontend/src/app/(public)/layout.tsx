import { Suspense } from "react";
import { Footer } from "@/components/public/Footer";
import { Navbar } from "@/components/public/Navbar";
import { getPublicProfile, getPublicSocialLinks } from "@/lib/api/public-client";
import { publicEnv } from "@/lib/env";

async function PublicNavbar() {
  const profile = await getPublicProfile();
  return <Navbar brandName={profile?.fullName || publicEnv.appName} />;
}

async function PublicFooter() {
  const [profile, socialLinks] = await Promise.all([
    getPublicProfile(),
    getPublicSocialLinks(),
  ]);
  return (
    <Footer
      brandName={profile?.fullName || publicEnv.appName}
      tagline={profile?.shortBio}
      socialLinks={socialLinks}
    />
  );
}

export default function PublicLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <>
      <Suspense
        fallback={
          <header className="h-16 border-b border-[var(--border-color)] bg-[var(--bg-primary)]/85" />
        }
      >
        <PublicNavbar />
      </Suspense>
      <main className="flex-1">{children}</main>
      <Suspense
        fallback={
          <footer className="h-32 border-t border-[var(--border-color)] bg-[var(--bg-card)]/80" />
        }
      >
        <PublicFooter />
      </Suspense>
    </>
  );
}
