import { Cpu, Database, Globe, Layers, Server, Wrench } from "lucide-react";
import { Badge } from "@/components/ui/Badge";
import type { PublicSkill } from "@/types";

function getCategoryIcon(category: string) {
  const key = category.toLowerCase();
  if (key.includes("front") || key.includes("ui") || key.includes("web"))
    return <Globe className="h-4 w-4 text-[#635BFF]" aria-hidden="true" />;
  if (key.includes("back") || key.includes("api") || key.includes("server"))
    return <Server className="h-4 w-4 text-[#22C7D6]" aria-hidden="true" />;
  if (key.includes("data") || key.includes("db") || key.includes("sql"))
    return <Database className="h-4 w-4 text-emerald-500" aria-hidden="true" />;
  if (key.includes("cloud") || key.includes("devops") || key.includes("infra"))
    return <Cpu className="h-4 w-4 text-amber-500" aria-hidden="true" />;
  if (key.includes("tool") || key.includes("test"))
    return <Wrench className="h-4 w-4 text-rose-500" aria-hidden="true" />;
  return <Layers className="h-4 w-4 text-[#635BFF]" aria-hidden="true" />;
}

export function SkillBadgeGrid({ skills }: { skills: PublicSkill[] }) {
  const grouped = new Map<string, PublicSkill[]>();
  const sorted = [...skills].sort((a, b) => a.displayOrder - b.displayOrder);

  for (const skill of sorted) {
    const cat = skill.category || "General";
    const list = grouped.get(cat) ?? [];
    list.push(skill);
    grouped.set(cat, list);
  }

  return (
    <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
      {Array.from(grouped.entries()).map(([category, items]) => (
        <div
          key={category}
          className="rounded-2xl border border-[var(--border-color)] bg-[var(--bg-card)] p-5 shadow-xs transition-colors hover:border-[#635BFF]/30"
        >
          <div className="mb-4 flex items-center gap-2.5">
            <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-[var(--bg-muted)]">
              {getCategoryIcon(category)}
            </span>
            <h3 className="text-sm font-bold tracking-tight text-[var(--text-primary)]">
              {category}
            </h3>
          </div>
          <div className="flex flex-wrap gap-2">
            {items.map((skill) => (
              <Badge
                key={`${category}-${skill.name}`}
                variant="default"
                className="px-3 py-1 text-xs"
              >
                <span className="font-medium text-[var(--text-primary)]">{skill.name}</span>
                {skill.proficiencyLabel ? (
                  <span className="ml-1 text-[10px] text-[var(--text-secondary)]">
                    · {skill.proficiencyLabel}
                  </span>
                ) : null}
              </Badge>
            ))}
          </div>
        </div>
      ))}
    </div>
  );
}
