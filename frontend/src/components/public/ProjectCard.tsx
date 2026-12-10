import { ArrowUpRight, FolderGit2, Layers } from "lucide-react";
import Link from "next/link";
import { OptimizedImage } from "@/components/OptimizedImage";
import { HoverCard } from "@/components/ui/Motion";
import { buildPublicMediaUrl } from "@/lib/api/media-urls";
import type { PublicProject } from "@/types";

export function ProjectCard({
  project,
  variant = "default",
}: {
  project: PublicProject;
  variant?: "default" | "featured";
}) {
  const thumbnailUrl = buildPublicMediaUrl(project.thumbnailMediaId);

  if (variant === "featured") {
    return (
      <article className="group grid overflow-hidden rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)] transition-colors hover:border-[var(--accent-primary)]/40 lg:grid-cols-12">
        <Link
          href={`/projects/${project.slug}`}
          className="relative block aspect-[16/10] overflow-hidden border-b border-[var(--border-color)] bg-[var(--bg-muted)] lg:col-span-6 lg:aspect-auto lg:min-h-[300px] lg:border-r lg:border-b-0"
        >
          {thumbnailUrl ? (
            <OptimizedImage
              src={thumbnailUrl}
              alt={project.title}
              className="h-full w-full object-cover transition-transform duration-500 ease-out group-hover:scale-[1.03]"
            />
          ) : (
            <div className="flex h-full w-full flex-col items-center justify-center bg-[var(--bg-muted)] p-8">
              <div className="flex h-12 w-12 items-center justify-center rounded-lg border border-[var(--border-color)] bg-[var(--bg-card)] text-[var(--text-secondary)]">
                <Layers className="h-5 w-5" aria-hidden="true" />
              </div>
              <span className="mt-3 font-mono text-xs text-[var(--text-secondary)]">
                {project.technologies.slice(0, 3).join(" · ") || "Architecture Case Study"}
              </span>
            </div>
          )}
        </Link>

        <div className="flex flex-col justify-between p-6 sm:p-8 lg:col-span-6">
          <div>
            <div className="flex items-center justify-between gap-2">
              <span className="font-mono text-[11px] font-medium tracking-wider text-[var(--accent-primary)] uppercase">
                Featured Case Study
              </span>
            </div>

            <Link href={`/projects/${project.slug}`} className="group/title mt-2 block">
              <h3 className="text-xl font-semibold tracking-tight text-[var(--text-primary)] transition-colors group-hover/title:text-[var(--accent-primary)] sm:text-2xl">
                {project.title}
              </h3>
            </Link>

            <p className="mt-3 text-sm leading-relaxed text-[var(--text-secondary)]">
              {project.summary}
            </p>

            {project.problemStatement ? (
              <div className="mt-4 rounded-lg border border-[var(--border-color)] bg-[var(--bg-primary)] p-3.5">
                <p className="font-mono text-[10px] font-medium tracking-wider text-[var(--text-secondary)] uppercase">
                  Problem & Context
                </p>
                <p className="mt-1 line-clamp-2 text-xs leading-relaxed text-[var(--text-secondary)]">
                  {project.problemStatement}
                </p>
              </div>
            ) : null}
          </div>

          <div className="mt-6 space-y-4">
            {project.technologies.length > 0 ? (
              <ul className="flex flex-wrap gap-1.5">
                {project.technologies.slice(0, 6).map((tech) => (
                  <li
                    key={tech}
                    className="rounded-md border border-[var(--border-color)] bg-[var(--bg-primary)] px-2 py-0.5 font-mono text-[11px] text-[var(--text-secondary)]"
                  >
                    {tech}
                  </li>
                ))}
                {project.technologies.length > 6 ? (
                  <li className="px-1.5 py-0.5 font-mono text-[11px] text-[var(--text-secondary)]">
                    +{project.technologies.length - 6}
                  </li>
                ) : null}
              </ul>
            ) : null}

            <div className="flex flex-wrap items-center justify-between gap-3 border-t border-[var(--border-color)] pt-4">
              <Link
                href={`/projects/${project.slug}`}
                className="group/link inline-flex items-center gap-1.5 text-xs font-semibold text-[var(--text-primary)] transition-colors hover:text-[var(--accent-primary)]"
              >
                Read case study
                <ArrowUpRight
                  className="h-3.5 w-3.5 transition-transform duration-150 group-hover/link:translate-x-0.5 group-hover/link:-translate-y-0.5"
                  aria-hidden="true"
                />
              </Link>

              <div className="flex items-center gap-2">
                {project.repositoryUrl ? (
                  <a
                    href={project.repositoryUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    aria-label={`${project.title} GitHub repository`}
                    className="inline-flex items-center gap-1.5 rounded-md border border-[var(--border-color)] px-2.5 py-1 text-xs font-medium text-[var(--text-secondary)] transition-colors hover:border-[var(--text-secondary)]/40 hover:text-[var(--text-primary)]"
                  >
                    <FolderGit2 className="h-3.5 w-3.5" aria-hidden="true" />
                    Source
                  </a>
                ) : null}
                {project.liveUrl ? (
                  <a
                    href={project.liveUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    aria-label={`${project.title} live demo`}
                    className="inline-flex items-center gap-1 rounded-md border border-[var(--accent-primary)]/30 bg-[var(--accent-primary)]/8 px-2.5 py-1 text-xs font-medium text-[var(--accent-primary)] transition-colors hover:bg-[var(--accent-primary)]/15"
                  >
                    Live
                    <ArrowUpRight className="h-3.5 w-3.5" aria-hidden="true" />
                  </a>
                ) : null}
              </div>
            </div>
          </div>
        </div>
      </article>
    );
  }

  return (
    <HoverCard className="h-full">
      <article className="group flex h-full flex-col overflow-hidden rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)] transition-colors duration-200 hover:border-[var(--accent-primary)]/40">
        <Link
          href={`/projects/${project.slug}`}
          className="relative block aspect-[16/10] overflow-hidden border-b border-[var(--border-color)] bg-[var(--bg-muted)]"
        >
          {thumbnailUrl ? (
            <OptimizedImage
              src={thumbnailUrl}
              alt={project.title}
              className="h-full w-full object-cover transition-transform duration-500 ease-out group-hover:scale-[1.03]"
            />
          ) : (
            <div className="flex h-full w-full flex-col items-center justify-center bg-[var(--bg-muted)] p-6">
              <div className="flex h-10 w-10 items-center justify-center rounded-lg border border-[var(--border-color)] bg-[var(--bg-card)] text-[var(--text-secondary)]">
                <Layers className="h-4 w-4" aria-hidden="true" />
              </div>
              <span className="mt-2.5 font-mono text-[11px] text-[var(--text-secondary)]">
                {project.technologies.slice(0, 3).join(" · ") || "Case Study"}
              </span>
            </div>
          )}

          {project.featured ? (
            <span className="absolute top-3 left-3 rounded-md border border-[var(--border-color)] bg-[var(--bg-card)]/90 px-2 py-0.5 font-mono text-[10px] font-medium tracking-wider text-[var(--accent-primary)] uppercase backdrop-blur-xs">
              Featured
            </span>
          ) : null}
        </Link>

        <div className="flex flex-1 flex-col p-5 sm:p-6">
          <div className="flex-1">
            <Link href={`/projects/${project.slug}`} className="group/title block">
              <h3 className="text-base font-semibold tracking-tight text-[var(--text-primary)] transition-colors group-hover/title:text-[var(--accent-primary)] sm:text-lg">
                {project.title}
              </h3>
            </Link>
            <p className="mt-2 line-clamp-3 text-sm leading-relaxed text-[var(--text-secondary)]">
              {project.summary}
            </p>
          </div>

          {project.technologies.length > 0 ? (
            <ul className="mt-4 flex flex-wrap gap-1.5">
              {project.technologies.slice(0, 5).map((tech) => (
                <li
                  key={tech}
                  className="rounded-md border border-[var(--border-color)] bg-[var(--bg-primary)] px-2 py-0.5 font-mono text-[11px] text-[var(--text-secondary)]"
                >
                  {tech}
                </li>
              ))}
              {project.technologies.length > 5 ? (
                <li className="px-1 py-0.5 font-mono text-[11px] text-[var(--text-secondary)]">
                  +{project.technologies.length - 5}
                </li>
              ) : null}
            </ul>
          ) : null}

          <div className="mt-5 flex items-center justify-between gap-3 border-t border-[var(--border-color)] pt-4">
            <Link
              href={`/projects/${project.slug}`}
              className="group/link inline-flex items-center gap-1 text-xs font-semibold text-[var(--text-primary)] transition-colors hover:text-[var(--accent-primary)]"
            >
              Case study
              <ArrowUpRight
                className="h-3.5 w-3.5 transition-transform duration-150 group-hover/link:translate-x-0.5 group-hover/link:-translate-y-0.5"
                aria-hidden="true"
              />
            </Link>

            <div className="flex items-center gap-2">
              {project.repositoryUrl ? (
                <a
                  href={project.repositoryUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  aria-label={`${project.title} GitHub repository`}
                  className="inline-flex items-center gap-1 rounded-md border border-[var(--border-color)] px-2 py-1 text-xs font-medium text-[var(--text-secondary)] transition-colors hover:border-[var(--text-secondary)]/40 hover:text-[var(--text-primary)]"
                >
                  <FolderGit2 className="h-3.5 w-3.5" aria-hidden="true" />
                  Code
                </a>
              ) : null}
              {project.liveUrl ? (
                <a
                  href={project.liveUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  aria-label={`${project.title} live demo`}
                  className="inline-flex items-center gap-1 rounded-md border border-[var(--accent-primary)]/30 bg-[var(--accent-primary)]/8 px-2 py-1 text-xs font-medium text-[var(--accent-primary)] transition-colors hover:bg-[var(--accent-primary)]/15"
                >
                  Live
                  <ArrowUpRight className="h-3.5 w-3.5" aria-hidden="true" />
                </a>
              ) : null}
            </div>
          </div>
        </div>
      </article>
    </HoverCard>
  );
}
