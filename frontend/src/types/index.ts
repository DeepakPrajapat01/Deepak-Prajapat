export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface PublicProfile {
  fullName: string;
  headline: string;
  shortBio: string;
  longBio: string;
  locationDisplay: string | null;
  availabilityStatus: string;
  availabilityMessage: string | null;
  publicEmail: string | null;
}

export interface PublicSkill {
  name: string;
  category: string;
  proficiencyLabel: string | null;
  displayOrder: number;
}

export interface PublicEducation {
  institution: string;
  qualification: string;
  fieldOfStudy: string;
  startDate: string;
  endDate: string | null;
  description: string | null;
  displayOrder: number;
}

export interface PublicExperience {
  organization: string;
  role: string;
  location: string | null;
  startDate: string;
  endDate: string | null;
  description: string;
  displayOrder: number;
}

export interface PublicSocialLink {
  platform: string;
  label: string;
  url: string;
  displayOrder: number;
}

export interface PublicProjectMedia {
  deliveryUrl: string;
  mimeType: string;
  width: number | null;
  height: number | null;
  altText: string | null;
  title: string | null;
  caption: string | null;
  displayOrder: number;
}

export interface PublicProject {
  title: string;
  slug: string;
  summary: string;
  problemStatement: string | null;
  solution: string | null;
  content: string;
  thumbnailMediaId: string | null;
  repositoryUrl: string | null;
  liveUrl: string | null;
  featured: boolean;
  displayOrder: number;
  publishedAt: string | null;
  seoTitle: string | null;
  seoDescription: string | null;
  technologies: string[];
  media: PublicProjectMedia[];
}

export interface PublicBlogCategory {
  name: string;
  slug: string;
  description: string | null;
}

export interface PublicBlogTag {
  name: string;
  slug: string;
}

export interface PublicBlogPostSummary {
  title: string;
  slug: string;
  excerpt: string;
  coverMediaId: string | null;
  publishedAt: string | null;
  readingTimeMinutes: number;
  categories: PublicBlogCategory[];
  tags: PublicBlogTag[];
}

export interface PublicBlogPostDetail {
  title: string;
  slug: string;
  excerpt: string;
  body: string;
  renderedHtml: string;
  coverMediaId: string | null;
  publishedAt: string | null;
  readingTimeMinutes: number;
  seoTitle: string | null;
  seoDescription: string | null;
  canonicalUrl: string | null;
  categories: PublicBlogCategory[];
  tags: PublicBlogTag[];
}
