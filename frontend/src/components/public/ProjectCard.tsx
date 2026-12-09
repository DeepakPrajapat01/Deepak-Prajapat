import { ArrowUpRight, FolderGit2, Layers, Sparkles } from "lucide-react";
import Link from "next/link";
import { OptimizedImage } from "@/components/OptimizedImage";
import { Badge } from "@/components/ui/Badge";
import { HoverCard } from "@/components/ui/Motion";
import { buildPublicMediaUrl } from "@/lib/api/media-urls";
import type { PublicProject } from "@/types";

export function ProjectCard({ project }: { project: PublicProject }) {
  const thumbnailUrl = buildPublicMediaUrl(project.thumbnailMediaId);

  return (
    <HoverCard className="h-full">
      <article className="group flex h-full flex-col overflow-hidden rounded-2xl border border-[var(--border-color)] bg-[var(--bg-card)] shadow-xs transition-all duration-200 hover:border-[#635BFF]/40 hover:shadow-lg hover:shadow-[#635BFF]/5">
        <Link
          href={`/projects/${project.slug}`}
          className="relative block aspect-video overflow-hidden bg-[var(--bg-muted)]"
        >
          {thumbnailUrl ? (
            <OptimizedImage
              src={thumbnailUrl}
              alt={project.title}
              className="h-full w-full object-cover transition-transform duration-300 group-hover:scale-[1.03]"
            />
          ) : (
            <div className="flex h-full w-full flex-col items-center justify-center bg-gradient-to-br from-[#635BFF]/15 via-[#22C7D6]/10 to-transparent p-6">
              <Layers
                className="h-10 w-10 text-[#635BFF]/60 transition-transform duration-300 group-hover:scale-110"
                aria-hidden="true"
              />
              <span className="mt-2 font-mono text-xs text-[var(--text-secondary)]">
                {project.technologies.slice(0, 3).join(" · ") || "Case Study"}
              </span>
            </div>
          )}

          {project.featured ? (
            <div className="absolute top-3 left-3">
              <Badge variant="accent" className="backdrop-blur-md">
                <Sparkles className="h-3 w-3" aria-hidden="true" />
                Featured
              </Badge>
            </div>
          ) : null}
        </Link>

        <div className="flex flex-1 flex-col p-6">
          <div className="flex-1">
            <Link href={`/projects/${project.slug}`} className="group/title block">
              <h3 className="text-lg font-bold tracking-tight text-[var(--text-primary)] transition-colors group-hover/title:text-[#635BFF]">
                {project.title}
              </h3>
            </Link>
            <p className="mt-2 line-clamp-3 text-sm leading-relaxed text-[var(--text-secondary)]">
              {project.summary}
            </p>
          </div>

          {project.technologies.length > 0 ? (
            <div className="mt-4 flex flex-wrap gap-1.5">
              {project.technologies.slice(0, 5).map((tech) => (
                <Badge key={tech} variant="default" className="font-mono text-[11px]">
                  {tech}
                </Badge>
              ))}
              {project.technologies.length > 5 ? (
                <Badge variant="neutral" className="text-[11px]">
                  +{project.technologies.length - 5}
                </Badge>
              ) : null}
            </div>
          ) : null}

          <div className="mt-5 flex items-center justify-between gap-3 border-t border-[var(--border-color)] pt-4">
            <Link
              href={`/projects/${project.slug}`}
              className="inline-flex items-center gap-1 text-xs font-semibold text-[#635BFF] transition-colors hover:text-[#5249F5] dark:text-[#9D97FF]"
            >
              Read case study
              <ArrowUpRight className="h-3.5 w-3.5" aria-hidden="true" />
            </Link>

            <div className="flex items-center gap-2">
              {project.repositoryUrl ? (
                <a
                  href={project.repositoryUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  aria-label={`${project.title} GitHub repository`}
                  className="inline-flex items-center gap-1 rounded-lg border border-[var(--border-color)] px-2.5 py-1 text-xs font-medium text-[var(--text-secondary)] transition-colors hover:border-[#635BFF]/40 hover:text-[var(--text-primary)]"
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
                  className="inline-flex items-center gap-1 rounded-lg bg-[#635BFF]/10 px-2.5 py-1 text-xs font-medium text-[#635BFF] transition-colors hover:bg-[#635BFF]/20 dark:text-[#9D97FF]"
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
