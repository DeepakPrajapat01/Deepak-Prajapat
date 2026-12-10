"use client";

import { Search } from "lucide-react";
import { useMemo, useState } from "react";
import { EmptyState } from "@/components/ui/Feedback";
import type { PublicProject } from "@/types";
import { ProjectCard } from "./ProjectCard";

export function ProjectsBrowser({ projects }: { projects: PublicProject[] }) {
  const [query, setQuery] = useState("");
  const [selectedTech, setSelectedTech] = useState<string>("ALL");
  const [featuredOnly, setFeaturedOnly] = useState(false);

  const technologies = useMemo(() => {
    const set = new Set<string>();
    for (const p of projects) {
      for (const t of p.technologies) set.add(t);
    }
    return Array.from(set).sort((a, b) => a.localeCompare(b));
  }, [projects]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return projects.filter((project) => {
      if (featuredOnly && !project.featured) return false;
      if (selectedTech !== "ALL" && !project.technologies.includes(selectedTech)) {
        return false;
      }
      if (!q) return true;
      return (
        project.title.toLowerCase().includes(q) ||
        project.summary.toLowerCase().includes(q) ||
        project.technologies.some((t) => t.toLowerCase().includes(q))
      );
    });
  }, [projects, query, selectedTech, featuredOnly]);

  if (projects.length === 0) {
    return (
      <EmptyState
        title="No published projects yet"
        description="Published case studies and engineering projects will appear here once added in the admin dashboard."
      />
    );
  }

  return (
    <div className="space-y-8">
      <div className="flex flex-col gap-3 rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)] p-3.5 sm:flex-row sm:items-center sm:justify-between">
        <div className="relative flex-1">
          <Search
            className="pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 text-[var(--text-secondary)]"
            aria-hidden="true"
          />
          <input
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search projects by title, summary, or stack..."
            aria-label="Search projects"
            className="w-full rounded-lg border border-[var(--border-color)] bg-[var(--bg-primary)] py-2 pr-4 pl-10 text-sm text-[var(--text-primary)] placeholder:text-[var(--text-secondary)]/70 focus:border-[var(--accent-primary)] focus:outline-none"
          />
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          {technologies.length > 0 ? (
            <select
              aria-label="Filter by technology"
              value={selectedTech}
              onChange={(e) => setSelectedTech(e.target.value)}
              className="rounded-lg border border-[var(--border-color)] bg-[var(--bg-primary)] px-3 py-2 text-sm text-[var(--text-primary)] focus:border-[var(--accent-primary)] focus:outline-none"
            >
              <option value="ALL">All Technologies</option>
              {technologies.map((tech) => (
                <option key={tech} value={tech}>
                  {tech}
                </option>
              ))}
            </select>
          ) : null}

          <label className="inline-flex cursor-pointer items-center gap-2 rounded-lg border border-[var(--border-color)] bg-[var(--bg-primary)] px-3 py-2 text-sm text-[var(--text-primary)]">
            <input
              type="checkbox"
              checked={featuredOnly}
              onChange={(e) => setFeaturedOnly(e.target.checked)}
              className="h-4 w-4 accent-[var(--accent-primary)]"
            />
            Featured only
          </label>
        </div>
      </div>

      {filtered.length === 0 ? (
        <EmptyState
          title="No matching projects"
          description="Try clearing your search query or selecting a different technology filter."
        />
      ) : (
        <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-3">
          {filtered.map((project) => (
            <ProjectCard key={project.slug} project={project} />
          ))}
        </div>
      )}
    </div>
  );
}
