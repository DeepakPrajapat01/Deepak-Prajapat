import { MapPin } from "lucide-react";
import { FadeIn } from "@/components/ui/Motion";
import { formatMonthYear } from "@/lib/format";
import type { PublicExperience } from "@/types";

export function ExperienceTimeline({ items }: { items: PublicExperience[] }) {
  const sorted = [...items].sort((a, b) => a.displayOrder - b.displayOrder);

  return (
    <div className="relative space-y-2">
      {sorted.map((item, idx) => {
        const lines = item.description
          .split(/\r?\n/)
          .map((l) => l.trim())
          .filter(Boolean);
        const isCurrent = !item.endDate;

        return (
          <FadeIn key={`${item.organization}-${item.role}-${idx}`} delay={Math.min(idx * 0.05, 0.2)}>
            <article className="group relative grid gap-3 rounded-xl border border-transparent p-5 transition-colors hover:border-[var(--border-color)] hover:bg-[var(--bg-card)] md:grid-cols-12 md:gap-6 md:p-6">
              {/* Date & Location Column */}
              <div className="flex flex-wrap items-center gap-x-3 gap-y-1 md:col-span-4 md:flex-col md:items-start md:justify-start">
                <div className="flex items-center gap-2 font-mono text-xs tracking-wide text-[var(--text-secondary)] tabular-nums uppercase">
                  {isCurrent ? (
                    <span
                      className="h-1.5 w-1.5 rounded-full bg-emerald-500"
                      aria-hidden="true"
                    />
                  ) : null}
                  <span>
                    {formatMonthYear(item.startDate)} — {formatMonthYear(item.endDate)}
                  </span>
                </div>
                {item.location ? (
                  <span className="inline-flex items-center gap-1 text-xs text-[var(--text-secondary)]/80">
                    <MapPin className="h-3 w-3 shrink-0" aria-hidden="true" />
                    {item.location}
                  </span>
                ) : null}
              </div>

              {/* Role & Responsibilities Column */}
              <div className="md:col-span-8">
                <h3 className="text-base font-semibold tracking-tight text-[var(--text-primary)]">
                  {item.role}
                  <span className="font-normal text-[var(--text-secondary)]"> · </span>
                  <span className="font-medium text-[var(--accent-primary)]">
                    {item.organization}
                  </span>
                </h3>

                {lines.length > 1 ? (
                  <ul className="mt-3 space-y-2 text-sm leading-relaxed text-[var(--text-secondary)]">
                    {lines.map((line, i) => (
                      <li key={i} className="flex items-start gap-2.5">
                        <span
                          aria-hidden="true"
                          className="mt-2 h-1 w-1 shrink-0 rounded-full bg-[var(--text-secondary)]/60"
                        />
                        <span>{line.replace(/^[-•*]\s*/, "")}</span>
                      </li>
                    ))}
                  </ul>
                ) : (
                  <p className="mt-3 whitespace-pre-line text-sm leading-relaxed text-[var(--text-secondary)]">
                    {item.description}
                  </p>
                )}
              </div>
            </article>
          </FadeIn>
        );
      })}
    </div>
  );
}
