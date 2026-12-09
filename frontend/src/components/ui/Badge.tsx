import type { HTMLAttributes } from "react";

type BadgeVariant = "default" | "accent" | "cyan" | "success" | "warning" | "danger" | "neutral";

const BADGE_CLASSES: Record<BadgeVariant, string> = {
  default:
    "border border-[var(--border-color)] bg-[var(--bg-muted)] text-[var(--text-secondary)]",
  accent:
    "border border-[#635BFF]/25 bg-[#635BFF]/10 text-[#635BFF] dark:text-[#9D97FF]",
  cyan:
    "border border-[#22C7D6]/30 bg-[#22C7D6]/10 text-[#0E7C86] dark:text-[#22C7D6]",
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
      className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-xs font-medium ${BADGE_CLASSES[variant]} ${className}`}
      {...props}
    >
      {children}
    </span>
  );
}
