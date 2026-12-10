import type { HTMLAttributes } from "react";

type BadgeVariant = "default" | "accent" | "cyan" | "success" | "warning" | "danger" | "neutral";

const BADGE_CLASSES: Record<BadgeVariant, string> = {
  default:
    "border border-[var(--border-color)] bg-[var(--bg-muted)] text-[var(--text-secondary)]",
  accent:
    "border border-[var(--accent-primary)]/20 bg-[var(--accent-primary)]/8 text-[var(--accent-primary)]",
  cyan:
    "border border-[var(--accent-secondary)]/25 bg-[var(--accent-secondary)]/10 text-[var(--accent-secondary)]",
  success:
    "border border-emerald-500/25 bg-emerald-500/10 text-emerald-700 dark:text-emerald-400",
  warning:
    "border border-amber-500/25 bg-amber-500/10 text-amber-700 dark:text-amber-400",
  danger:
    "border border-rose-500/25 bg-rose-500/10 text-rose-700 dark:text-rose-400",
  neutral:
    "border border-[var(--border-color)] bg-transparent text-[var(--text-secondary)]",
};

export function Badge({
  variant = "default",
  className = "",
  children,
  ...props
}: HTMLAttributes<HTMLSpanElement> & { variant?: BadgeVariant }) {
  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-md px-2 py-0.5 text-xs font-medium tracking-tight ${BADGE_CLASSES[variant]} ${className}`}
      {...props}
    >
      {children}
    </span>
  );
}
