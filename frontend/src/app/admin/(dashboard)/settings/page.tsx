"use client";

import { AlertCircle, Globe, Palette, Server } from "lucide-react";
import Link from "next/link";
import { Badge } from "@/components/ui/Badge";
import { Card, CardContent, CardHeader } from "@/components/ui/Card";
import { ThemeToggle } from "@/components/ui/ThemeToggle";
import { publicEnv } from "@/lib/env";

export default function AdminSettingsPage() {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-[var(--text-primary)]">
          Site Settings
        </h1>
        <p className="mt-1 text-sm text-[var(--text-secondary)]">
          Runtime configuration, theme preferences, and backend capability status.
        </p>
      </div>

      <div
        role="note"
        className="flex items-start gap-3 rounded-2xl border border-amber-500/30 bg-amber-500/10 p-4 text-sm text-amber-800 dark:text-amber-200"
      >
        <AlertCircle className="mt-0.5 h-5 w-5 shrink-0" aria-hidden="true" />
        <div>
          <p className="font-semibold">Backend Settings API Not Yet Implemented</p>
          <p className="mt-1 text-xs opacity-90">
            The current Spring Boot backend does not expose a{" "}
            <code>/api/v1/admin/settings</code> endpoint for persisting site-wide title or
            global SEO defaults. Social links and developer metadata can be edited in{" "}
            <Link href="/admin/profile" className="font-semibold underline">
              Profile &amp; Social Links
            </Link>
            .
          </p>
        </div>
      </div>

      <div className="grid gap-6 md:grid-cols-2">
        <Card>
          <CardHeader className="flex items-center gap-2.5">
            <Globe className="h-4 w-4 text-[#635BFF]" aria-hidden="true" />
            <h2 className="text-base font-bold text-[var(--text-primary)]">
              Environment Configuration
            </h2>
          </CardHeader>
          <CardContent className="space-y-3 text-sm">
            <div className="flex items-center justify-between border-b border-[var(--border-color)] pb-2.5">
              <span className="text-[var(--text-secondary)]">Application Name</span>
              <span className="font-medium text-[var(--text-primary)]">
                {publicEnv.appName}
              </span>
            </div>
            <div className="flex items-center justify-between border-b border-[var(--border-color)] pb-2.5">
              <span className="text-[var(--text-secondary)]">Canonical Site URL</span>
              <span className="font-mono text-xs text-[var(--text-primary)]">
                {publicEnv.siteUrl}
              </span>
            </div>
            <div className="flex items-center justify-between">
              <span className="text-[var(--text-secondary)]">API Base URL</span>
              <span className="font-mono text-xs text-[var(--text-primary)]">
                {publicEnv.apiBaseUrl}
              </span>
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex items-center gap-2.5">
            <Palette className="h-4 w-4 text-[#22C7D6]" aria-hidden="true" />
            <h2 className="text-base font-bold text-[var(--text-primary)]">
              Appearance &amp; Session
            </h2>
          </CardHeader>
          <CardContent className="space-y-4 text-sm">
            <div className="flex items-center justify-between">
              <div>
                <p className="font-medium text-[var(--text-primary)]">Color Theme</p>
                <p className="text-xs text-[var(--text-secondary)]">
                  Toggle light or dark mode for this browser
                </p>
              </div>
              <ThemeToggle />
            </div>
            <div className="flex items-center justify-between border-t border-[var(--border-color)] pt-3">
              <div className="flex items-center gap-2">
                <Server className="h-4 w-4 text-emerald-500" aria-hidden="true" />
                <span className="text-[var(--text-secondary)]">Auth Mode</span>
              </div>
              <Badge variant="success">HTTP Session + CSRF</Badge>
            </div>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
