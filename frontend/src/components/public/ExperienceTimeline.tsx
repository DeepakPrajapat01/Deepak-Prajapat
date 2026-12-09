import { Briefcase, Calendar, MapPin } from "lucide-react";
import { Badge } from "@/components/ui/Badge";
import { formatMonthYear } from "@/lib/format";
import type { PublicExperience } from "@/types";

export function ExperienceTimeline({ items }: { items: PublicExperience[] }) {
  const sorted = [...items].sort((a, b) => a.displayOrder - b.displayOrder);

  return (
    <div className="relative space-y-6 before:absolute before:top-2 before:bottom-2 before:left-4 before:w-px before:bg-[var(--border-color)] sm:before:left-6">
      {sorted.map((item, idx) => {
        const lines = item.description
          .split(/\r?\n/)
          .map((l) => l.trim())
          .filter(Boolean);

        return (
          <article
            key={`${item.organization}-${item.role}-${idx}`}
            className="relative pl-12 sm:pl-16"
          >
            <span
              aria-hidden="true"
              className="absolute top-5 left-2 flex h-5 w-5 items-center justify-center rounded-full border-2 border-[#635BFF] bg-[var(--bg-primary)] sm:left-3.5"
            >
              <span className="h-2 w-2 rounded-full bg-[#635BFF]" />
            </span>

            <div className="rounded-2xl border border-[var(--border-color)] bg-[var(--bg-card)] p-6 shadow-xs transition-colors hover:border-[#635BFF]/30">
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <h3 className="text-lg font-bold text-[var(--text-primary)]">
                    {item.role}
                  </h3>
                  <div className="mt-1 flex flex-wrap items-center gap-x-3 gap-y-1 text-sm text-[var(--text-secondary)]">
                    <span className="inline-flex items-center gap-1.5 font-medium text-[#635BFF] dark:text-[#9D97FF]">
                      <Briefcase className="h-3.5 w-3.5" aria-hidden="true" />
                      {item.organization}
                    </span>
                    {item.location ? (
                      <span className="inline-flex items-center gap-1">
                        <MapPin className="h-3.5 w-3.5" aria-hidden="true" />
                        {item.location}
                      </span>
                    ) : null}
                  </div>
                </div>

                <Badge variant={!item.endDate ? "cyan" : "default"} className="shrink-0">
                  <Calendar className="h-3 w-3" aria-hidden="true" />
                  {formatMonthYear(item.startDate)} – {formatMonthYear(item.endDate)}
                </Badge>
              </div>

              {lines.length > 1 ? (
                <ul className="mt-4 space-y-1.5 text-sm leading-relaxed text-[var(--text-secondary)]">
                  {lines.map((line, i) => (
                    <li key={i} className="flex items-start gap-2">
                      <span className="mt-2 h-1.5 w-1.5 shrink-0 rounded-full bg-[#22C7D6]" />
                      <span>{line.replace(/^[-•*]\s*/, "")}</span>
                    </li>
                  ))}
                </ul>
              ) : (
                <p className="mt-4 whitespace-pre-line text-sm leading-relaxed text-[var(--text-secondary)]">
                  {item.description}
                </p>
              )}
            </div>
          </article>
        );
      })}
    </div>
  );
}
