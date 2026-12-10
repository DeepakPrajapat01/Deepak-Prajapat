import Image from "next/image";
import { OptimizedImage } from "@/components/OptimizedImage";
import { buildPublicMediaUrl } from "@/lib/api/media-urls";
import { getInitials } from "@/lib/format";
import type { PortraitMode } from "@/types";

export const TEMPORARY_STOCK_PORTRAIT_PATH = "/images/temporary-portrait.jpg";

export function ProfilePortrait({
  fullName,
  headline,
  portraitMediaId,
  portraitMode = "STOCK",
  priority = true,
}: {
  fullName: string;
  headline: string;
  portraitMediaId?: string | null;
  portraitMode?: PortraitMode;
  priority?: boolean;
}) {
  const uploadedUrl =
    portraitMode === "UPLOADED" && portraitMediaId
      ? buildPublicMediaUrl(portraitMediaId)
      : null;

  if (uploadedUrl) {
    return (
      <div className="overflow-hidden rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)] p-1.5">
        <OptimizedImage
          src={uploadedUrl}
          alt={`${fullName} — ${headline}`}
          width={900}
          height={1125}
          sizes="(max-width: 768px) 280px, (max-width: 1024px) 340px, 400px"
          priority={priority}
          aspectClassName="aspect-[4/5]"
          className="rounded-lg object-cover object-top"
        />
      </div>
    );
  }

  if (portraitMode === "STOCK") {
    return (
      <div className="overflow-hidden rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)] p-1.5">
        <div className="relative aspect-[4/5] w-full overflow-hidden rounded-lg bg-[var(--bg-muted)]">
          <Image
            src={TEMPORARY_STOCK_PORTRAIT_PATH}
            alt="Temporary developer stock portrait"
            width={900}
            height={1125}
            sizes="(max-width: 768px) 280px, (max-width: 1024px) 340px, 400px"
            priority={priority}
            loading={priority ? "eager" : "lazy"}
            className="h-full w-full object-cover object-top"
          />
        </div>
      </div>
    );
  }

  return (
    <div className="overflow-hidden rounded-xl border border-[var(--border-color)] bg-[var(--bg-card)] p-1.5">
      <div
        role="img"
        aria-label={`${fullName} initials placeholder`}
        className="flex aspect-[4/5] w-full flex-col items-center justify-center rounded-lg border border-dashed border-[var(--border-color)] bg-[var(--bg-muted)]/60"
      >
        <span className="font-mono text-4xl font-semibold tracking-tight text-[var(--text-primary)] sm:text-5xl">
          {getInitials(fullName)}
        </span>
        <span className="mt-2 font-mono text-xs text-[var(--text-secondary)]">
          {fullName}
        </span>
      </div>
    </div>
  );
}
