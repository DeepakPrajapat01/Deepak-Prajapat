import Image from "next/image";

interface OptimizedImageProps {
  src: string | null | undefined;
  alt: string | null | undefined;
  width?: number | null;
  height?: number | null;
  sizes?: string;
  priority?: boolean;
  className?: string;
  aspectClassName?: string;
}

const DEFAULT_WIDTH = 1200;
const DEFAULT_HEIGHT = 675;

/**
 * Responsive image wrapper using Next.js Image with layout-shift reservation
 * and safe handling of missing URLs or alt text.
 */
export function OptimizedImage({
  src,
  alt,
  width,
  height,
  sizes = "(max-width: 768px) 100vw, (max-width: 1200px) 50vw, 800px",
  priority = false,
  className = "",
  aspectClassName = "aspect-video",
}: OptimizedImageProps) {
  if (!src) {
    return null;
  }

  const resolvedWidth = width && width > 0 ? width : DEFAULT_WIDTH;
  const resolvedHeight = height && height > 0 ? height : DEFAULT_HEIGHT;
  const safeAlt = alt?.trim() || "Portfolio media";

  return (
    <div
      className={`relative w-full overflow-hidden rounded-lg bg-neutral-100 dark:bg-neutral-900 ${aspectClassName}`}
    >
      <Image
        src={src}
        alt={safeAlt}
        width={resolvedWidth}
        height={resolvedHeight}
        sizes={sizes}
        priority={priority}
        loading={priority ? "eager" : "lazy"}
        className={`h-full w-full object-cover ${className}`}
      />
    </div>
  );
}
