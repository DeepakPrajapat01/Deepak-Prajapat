import type { PublicSkill } from "@/types";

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
    <div className="divide-y divide-[var(--border-color)] rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)]">
      {Array.from(grouped.entries()).map(([category, items]) => (
        <div
          key={category}
          className="flex flex-col gap-3 px-5 py-4 sm:flex-row sm:items-baseline sm:gap-8 sm:px-6 sm:py-5"
        >
          <h3 className="shrink-0 font-mono text-xs font-medium tracking-wider text-[var(--text-secondary)] uppercase sm:w-44">
            {category}
          </h3>
          <ul className="flex flex-wrap gap-x-2 gap-y-2">
            {items.map((skill) => (
              <li
                key={`${category}-${skill.name}`}
                className="inline-flex items-baseline gap-1.5 rounded-md border border-[var(--border-color)] bg-[var(--bg-primary)] px-2.5 py-1 text-xs transition-colors hover:border-[var(--accent-primary)]/35"
              >
                <span className="font-medium text-[var(--text-primary)]">{skill.name}</span>
                {skill.proficiencyLabel ? (
                  <span className="font-mono text-[10px] text-[var(--text-secondary)]">
                    / {skill.proficiencyLabel}
                  </span>
                ) : null}
              </li>
            ))}
          </ul>
        </div>
      ))}
    </div>
  );
}
