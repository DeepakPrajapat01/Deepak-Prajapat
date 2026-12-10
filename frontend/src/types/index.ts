export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface PublicBranding {
  faviconMediaId: string | null;
  faviconUrl: string | null;
  faviconMimeType: string | null;
  faviconVersion: number;
}

export interface AdminBrandingResponse {
  id: string | null;
  faviconMediaId: string | null;
  faviconUrl: string | null;
  faviconMimeType: string | null;
  faviconVersion: number;
  createdAt: string | null;
  updatedAt: string | null;
}

export type PortraitMode = "STOCK" | "UPLOADED" | "NONE";

export interface PublicProfile {
  fullName: string;
  headline: string;
  shortBio: string;
  longBio: string;
  locationDisplay: string | null;
  availabilityStatus: string;
  availabilityMessage: string | null;
  publicEmail: string | null;
  portraitMediaId?: string | null;
  portraitMode?: PortraitMode;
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

/* ===========================
   Public Inquiry Types
   =========================== */

export type InquiryType =
  | "FULL_TIME"
  | "INTERNSHIP"
  | "FREELANCE"
  | "COLLABORATION"
  | "GENERAL";

export interface CreateInquiryRequest {
  name: string;
  email: string;
  company?: string | null;
  inquiryType: InquiryType;
  subject: string;
  message: string;
}

export interface PublicInquiryResponse {
  message: string;
  submittedAt: string;
}

/* ===========================
   Auth & Admin Types
   =========================== */

export interface AuthUserResponse {
  id: string;
  email: string;
  displayName: string;
  role: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface AdminProfileResponse {
  id: string;
  fullName: string;
  headline: string;
  shortBio: string;
  longBio: string;
  locationDisplay: string | null;
  availabilityStatus: string;
  availabilityMessage: string | null;
  publicEmail: string | null;
  portraitMediaId?: string | null;
  portraitMode?: PortraitMode;
  createdAt: string;
  updatedAt: string;
}

export interface UpsertProfileRequest {
  fullName: string;
  headline: string;
  shortBio: string;
  longBio: string;
  locationDisplay: string | null;
  availabilityStatus: string;
  availabilityMessage: string | null;
  publicEmail: string | null;
  portraitMediaId?: string | null;
  portraitMode?: PortraitMode;
}

export interface AdminSkillResponse {
  id: string;
  name: string;
  category: string;
  proficiencyLabel: string | null;
  displayOrder: number;
  visible: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface UpsertSkillRequest {
  name: string;
  category: string;
  proficiencyLabel: string | null;
  displayOrder: number;
  visible: boolean;
}

export interface AdminEducationResponse {
  id: string;
  institution: string;
  qualification: string;
  fieldOfStudy: string;
  startDate: string;
  endDate: string | null;
  description: string | null;
  displayOrder: number;
  visible: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface UpsertEducationRequest {
  institution: string;
  qualification: string;
  fieldOfStudy: string;
  startDate: string;
  endDate: string | null;
  description: string | null;
  displayOrder: number;
  visible: boolean;
}

export interface AdminExperienceResponse {
  id: string;
  organization: string;
  role: string;
  location: string | null;
  startDate: string;
  endDate: string | null;
  description: string;
  displayOrder: number;
  visible: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface UpsertExperienceRequest {
  organization: string;
  role: string;
  location: string | null;
  startDate: string;
  endDate: string | null;
  description: string;
  displayOrder: number;
  visible: boolean;
}

export interface AdminSocialLinkResponse {
  id: string;
  platform: string;
  label: string;
  url: string;
  displayOrder: number;
  visible: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface UpsertSocialLinkRequest {
  platform: string;
  label: string;
  url: string;
  displayOrder: number;
  visible: boolean;
}

export type ProjectStatus = "DRAFT" | "PUBLISHED" | "ARCHIVED";

export interface AdminProjectMediaResponse {
  mediaAssetId: string;
  displayOrder: number;
  caption: string | null;
}

export interface AdminProjectResponse {
  id: string;
  title: string;
  slug: string;
  summary: string;
  problemStatement: string | null;
  solution: string | null;
  content: string;
  thumbnailMediaId: string | null;
  repositoryUrl: string | null;
  liveUrl: string | null;
  status: ProjectStatus;
  featured: boolean;
  displayOrder: number;
  publishedAt: string | null;
  seoTitle: string | null;
  seoDescription: string | null;
  technologies: string[];
  media: AdminProjectMediaResponse[];
  createdAt: string;
  updatedAt: string;
}

export interface ProjectMediaItemRequest {
  mediaAssetId: string;
  displayOrder: number;
  caption: string | null;
}

export interface UpsertProjectRequest {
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
  seoTitle: string | null;
  seoDescription: string | null;
  technologies: string[];
  media: ProjectMediaItemRequest[];
}

export type BlogStatus = "DRAFT" | "PUBLISHED" | "ARCHIVED";

export interface AdminBlogCategoryResponse {
  id: string;
  name: string;
  slug: string;
  description: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface UpsertBlogCategoryRequest {
  name: string;
  slug: string | null;
  description: string | null;
}

export interface AdminBlogTagResponse {
  id: string;
  name: string;
  slug: string;
  createdAt: string;
  updatedAt: string;
}

export interface UpsertBlogTagRequest {
  name: string;
  slug: string | null;
}

export interface AdminBlogPostResponse {
  id: string;
  title: string;
  slug: string;
  excerpt: string;
  body: string;
  coverMediaId: string | null;
  status: BlogStatus;
  publishedAt: string | null;
  readingTimeMinutes: number;
  seoTitle: string | null;
  seoDescription: string | null;
  canonicalUrl: string | null;
  categories: AdminBlogCategoryResponse[];
  tags: AdminBlogTagResponse[];
  createdAt: string;
  updatedAt: string;
}

export interface UpsertBlogPostRequest {
  title: string;
  slug: string | null;
  excerpt: string;
  body: string;
  coverMediaId: string | null;
  seoTitle: string | null;
  seoDescription: string | null;
  canonicalUrl: string | null;
  categoryIds: string[];
  tagIds: string[];
}

export type MediaPurpose = "IMAGE" | "DOCUMENT";
export type MediaVisibility = "PUBLIC" | "PRIVATE";
export type MediaUploadStatus = "PENDING" | "READY" | "FAILED";

export interface MediaUsageReference {
  entityType: string;
  entityId: string;
  label: string;
}

export interface MediaUsageResponse {
  inUse: boolean;
  references: MediaUsageReference[];
}

export interface AdminMediaResponse {
  id: string;
  originalFilename: string;
  mimeType: string;
  fileSizeBytes: number;
  width: number | null;
  height: number | null;
  altText: string | null;
  title: string | null;
  caption: string | null;
  visibility: MediaVisibility;
  uploadStatus: MediaUploadStatus;
  publicUrl: string | null;
  usage: MediaUsageResponse;
  createdAt: string;
  updatedAt: string;
}

export interface UpdateMediaMetadataRequest {
  title: string | null;
  altText: string | null;
  caption: string | null;
  visibility: MediaVisibility;
}

export type InquiryStatus =
  | "NEW"
  | "CONTACTED"
  | "IN_DISCUSSION"
  | "CONVERTED"
  | "REJECTED"
  | "ARCHIVED";

export type InquiryPriority = "LOW" | "NORMAL" | "HIGH";

export interface InquiryNoteResponse {
  id: string;
  inquiryId: string;
  adminUserId: string;
  note: string;
  createdAt: string;
}

export interface AdminInquirySummaryResponse {
  id: string;
  name: string;
  email: string;
  company: string | null;
  inquiryType: InquiryType;
  subject: string;
  status: InquiryStatus;
  priority: InquiryPriority;
  submittedAt: string;
  updatedAt: string;
}

export interface AdminInquiryDetailResponse {
  id: string;
  name: string;
  email: string;
  company: string | null;
  inquiryType: InquiryType;
  subject: string;
  message: string;
  status: InquiryStatus;
  priority: InquiryPriority;
  notes: InquiryNoteResponse[];
  submittedAt: string;
  updatedAt: string;
}

export interface UpdateInquiryRequest {
  status?: InquiryStatus;
  priority?: InquiryPriority;
}

export interface AdminResumeResponse {
  id: string;
  mediaAssetId: string;
  versionLabel: string | null;
  originalFilename: string;
  fileSizeBytes: number;
  uploadStatus: MediaUploadStatus;
  isCurrentPublic: boolean;
  createdAt: string;
}
