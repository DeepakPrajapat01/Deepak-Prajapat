import { publicEnv } from "../env";
import type {
  AdminBlogCategoryResponse,
  AdminBlogPostResponse,
  AdminBlogTagResponse,
  AdminBrandingResponse,
  AdminEducationResponse,
  AdminExperienceResponse,
  AdminInquiryDetailResponse,
  AdminInquirySummaryResponse,
  AdminMediaResponse,
  AdminProfileResponse,
  AdminProjectResponse,
  AdminResumeResponse,
  AdminSkillResponse,
  AdminSocialLinkResponse,
  AuthUserResponse,
  BlogStatus,
  InquiryNoteResponse,
  InquiryPriority,
  InquiryStatus,
  InquiryType,
  LoginRequest,
  MediaPurpose,
  MediaUploadStatus,
  MediaVisibility,
  PageResponse,
  ProjectStatus,
  UpdateInquiryRequest,
  UpdateMediaMetadataRequest,
  UpsertBlogCategoryRequest,
  UpsertBlogPostRequest,
  UpsertBlogTagRequest,
  UpsertEducationRequest,
  UpsertExperienceRequest,
  UpsertProfileRequest,
  UpsertProjectRequest,
  UpsertSkillRequest,
  UpsertSocialLinkRequest,
} from "../../types";
import { apiRequest, clearCookieValue, ensureCsrfToken } from "./http-client";

async function revalidatePublicTags(tags: string[]): Promise<void> {
  if (typeof window === "undefined" || tags.length === 0) {
    return;
  }
  try {
    await fetch("/api/revalidate", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ tags }),
      cache: "no-store",
    });
  } catch {
    // Best-effort cache invalidation; never fail the admin mutation itself.
  }
}

/* ===========================
   Auth
   =========================== */

export async function fetchCsrf(): Promise<void> {
  await ensureCsrfToken();
}

export async function loginAdmin(payload: LoginRequest): Promise<AuthUserResponse> {
  await ensureCsrfToken();
  return apiRequest<AuthUserResponse>("/auth/login", {
    method: "POST",
    body: payload,
  });
}

export async function getAuthMe(): Promise<AuthUserResponse> {
  return apiRequest<AuthUserResponse>("/auth/me", { method: "GET" });
}

export async function logoutAdmin(): Promise<void> {
  try {
    await apiRequest<void>("/auth/logout", { method: "POST" });
  } finally {
    clearCookieValue("XSRF-TOKEN");
  }
}

/* ===========================
   Profile
   =========================== */

export async function getAdminProfile(): Promise<AdminProfileResponse> {
  return apiRequest<AdminProfileResponse>("/admin/profile");
}

export async function updateAdminProfile(
  payload: UpsertProfileRequest,
): Promise<AdminProfileResponse> {
  const result = await apiRequest<AdminProfileResponse>("/admin/profile", {
    method: "PUT",
    body: payload,
  });
  await revalidatePublicTags(["public-profile"]);
  return result;
}

/* ===========================
   Branding & Favicon
   =========================== */

export async function getAdminBranding(): Promise<AdminBrandingResponse> {
  return apiRequest<AdminBrandingResponse>("/admin/branding");
}

export async function uploadAdminFavicon(file: File): Promise<AdminMediaResponse> {
  const formData = new FormData();
  formData.append("file", file);
  return apiRequest<AdminMediaResponse>("/admin/branding/favicon/upload", {
    method: "POST",
    formData,
  });
}

export async function updateAdminBranding(
  faviconMediaId: string | null,
): Promise<AdminBrandingResponse> {
  const result = await apiRequest<AdminBrandingResponse>("/admin/branding", {
    method: "PUT",
    body: { faviconMediaId },
  });
  await revalidatePublicTags(["public-branding"]);
  return result;
}

export async function removeAdminFavicon(): Promise<AdminBrandingResponse> {
  const result = await apiRequest<AdminBrandingResponse>("/admin/branding/favicon", {
    method: "DELETE",
  });
  await revalidatePublicTags(["public-branding"]);
  return result;
}

/* ===========================
   Skills
   =========================== */

export async function listAdminSkills(): Promise<AdminSkillResponse[]> {
  return apiRequest<AdminSkillResponse[]>("/admin/skills");
}

export async function createAdminSkill(
  payload: UpsertSkillRequest,
): Promise<AdminSkillResponse> {
  const result = await apiRequest<AdminSkillResponse>("/admin/skills", {
    method: "POST",
    body: payload,
  });
  await revalidatePublicTags(["public-skills"]);
  return result;
}

export async function updateAdminSkill(
  id: string,
  payload: UpsertSkillRequest,
): Promise<AdminSkillResponse> {
  const result = await apiRequest<AdminSkillResponse>(`/admin/skills/${encodeURIComponent(id)}`, {
    method: "PUT",
    body: payload,
  });
  await revalidatePublicTags(["public-skills"]);
  return result;
}

export async function deleteAdminSkill(id: string): Promise<void> {
  await apiRequest<void>(`/admin/skills/${encodeURIComponent(id)}`, {
    method: "DELETE",
  });
  await revalidatePublicTags(["public-skills"]);
}

/* ===========================
   Experience
   =========================== */

export async function listAdminExperience(): Promise<AdminExperienceResponse[]> {
  return apiRequest<AdminExperienceResponse[]>("/admin/experience");
}

export async function createAdminExperience(
  payload: UpsertExperienceRequest,
): Promise<AdminExperienceResponse> {
  const result = await apiRequest<AdminExperienceResponse>("/admin/experience", {
    method: "POST",
    body: payload,
  });
  await revalidatePublicTags(["public-experience"]);
  return result;
}

export async function updateAdminExperience(
  id: string,
  payload: UpsertExperienceRequest,
): Promise<AdminExperienceResponse> {
  const result = await apiRequest<AdminExperienceResponse>(
    `/admin/experience/${encodeURIComponent(id)}`,
    {
      method: "PUT",
      body: payload,
    },
  );
  await revalidatePublicTags(["public-experience"]);
  return result;
}

export async function deleteAdminExperience(id: string): Promise<void> {
  await apiRequest<void>(`/admin/experience/${encodeURIComponent(id)}`, {
    method: "DELETE",
  });
  await revalidatePublicTags(["public-experience"]);
}

/* ===========================
   Education
   =========================== */

export async function listAdminEducation(): Promise<AdminEducationResponse[]> {
  return apiRequest<AdminEducationResponse[]>("/admin/education");
}

export async function createAdminEducation(
  payload: UpsertEducationRequest,
): Promise<AdminEducationResponse> {
  const result = await apiRequest<AdminEducationResponse>("/admin/education", {
    method: "POST",
    body: payload,
  });
  await revalidatePublicTags(["public-education"]);
  return result;
}

export async function updateAdminEducation(
  id: string,
  payload: UpsertEducationRequest,
): Promise<AdminEducationResponse> {
  const result = await apiRequest<AdminEducationResponse>(
    `/admin/education/${encodeURIComponent(id)}`,
    {
      method: "PUT",
      body: payload,
    },
  );
  await revalidatePublicTags(["public-education"]);
  return result;
}

export async function deleteAdminEducation(id: string): Promise<void> {
  await apiRequest<void>(`/admin/education/${encodeURIComponent(id)}`, {
    method: "DELETE",
  });
  await revalidatePublicTags(["public-education"]);
}

/* ===========================
   Social Links
   =========================== */

export async function listAdminSocialLinks(): Promise<AdminSocialLinkResponse[]> {
  return apiRequest<AdminSocialLinkResponse[]>("/admin/social-links");
}

export async function createAdminSocialLink(
  payload: UpsertSocialLinkRequest,
): Promise<AdminSocialLinkResponse> {
  const result = await apiRequest<AdminSocialLinkResponse>("/admin/social-links", {
    method: "POST",
    body: payload,
  });
  await revalidatePublicTags(["public-social-links"]);
  return result;
}

export async function updateAdminSocialLink(
  id: string,
  payload: UpsertSocialLinkRequest,
): Promise<AdminSocialLinkResponse> {
  const result = await apiRequest<AdminSocialLinkResponse>(
    `/admin/social-links/${encodeURIComponent(id)}`,
    {
      method: "PUT",
      body: payload,
    },
  );
  await revalidatePublicTags(["public-social-links"]);
  return result;
}

export async function deleteAdminSocialLink(id: string): Promise<void> {
  await apiRequest<void>(`/admin/social-links/${encodeURIComponent(id)}`, {
    method: "DELETE",
  });
  await revalidatePublicTags(["public-social-links"]);
}

/* ===========================
   Projects
   =========================== */

export async function listAdminProjects(params?: {
  page?: number;
  size?: number;
  status?: ProjectStatus;
  featured?: boolean;
}): Promise<PageResponse<AdminProjectResponse>> {
  const qs = new URLSearchParams({
    page: String(params?.page ?? 0),
    size: String(params?.size ?? 20),
  });
  if (params?.status) qs.set("status", params.status);
  if (typeof params?.featured === "boolean") qs.set("featured", String(params.featured));
  return apiRequest<PageResponse<AdminProjectResponse>>(`/admin/projects?${qs.toString()}`);
}

export async function createAdminProject(
  payload: UpsertProjectRequest,
): Promise<AdminProjectResponse> {
  const result = await apiRequest<AdminProjectResponse>("/admin/projects", {
    method: "POST",
    body: payload,
  });
  await revalidatePublicTags(["public-projects", `public-project:${result.slug}`]);
  return result;
}

export async function updateAdminProject(
  id: string,
  payload: UpsertProjectRequest,
): Promise<AdminProjectResponse> {
  const result = await apiRequest<AdminProjectResponse>(
    `/admin/projects/${encodeURIComponent(id)}`,
    {
      method: "PUT",
      body: payload,
    },
  );
  await revalidatePublicTags(["public-projects", `public-project:${result.slug}`]);
  return result;
}

export async function publishAdminProject(id: string): Promise<AdminProjectResponse> {
  const result = await apiRequest<AdminProjectResponse>(
    `/admin/projects/${encodeURIComponent(id)}/publish`,
    { method: "POST" },
  );
  await revalidatePublicTags(["public-projects", `public-project:${result.slug}`]);
  return result;
}

export async function unpublishAdminProject(id: string): Promise<AdminProjectResponse> {
  const result = await apiRequest<AdminProjectResponse>(
    `/admin/projects/${encodeURIComponent(id)}/unpublish`,
    { method: "POST" },
  );
  await revalidatePublicTags(["public-projects", `public-project:${result.slug}`]);
  return result;
}

export async function archiveAdminProject(id: string): Promise<AdminProjectResponse> {
  const result = await apiRequest<AdminProjectResponse>(
    `/admin/projects/${encodeURIComponent(id)}/archive`,
    { method: "POST" },
  );
  await revalidatePublicTags(["public-projects", `public-project:${result.slug}`]);
  return result;
}

export async function deleteAdminProject(id: string): Promise<void> {
  await apiRequest<void>(`/admin/projects/${encodeURIComponent(id)}`, {
    method: "DELETE",
  });
  await revalidatePublicTags(["public-projects"]);
}

/* ===========================
   Blog Posts, Categories, Tags
   =========================== */

export async function listAdminBlogPosts(params?: {
  page?: number;
  size?: number;
  status?: BlogStatus;
  search?: string;
}): Promise<PageResponse<AdminBlogPostResponse>> {
  const qs = new URLSearchParams({
    page: String(params?.page ?? 0),
    size: String(params?.size ?? 20),
  });
  if (params?.status) qs.set("status", params.status);
  if (params?.search) qs.set("search", params.search);
  return apiRequest<PageResponse<AdminBlogPostResponse>>(
    `/admin/blog-posts?${qs.toString()}`,
  );
}

export async function createAdminBlogPost(
  payload: UpsertBlogPostRequest,
): Promise<AdminBlogPostResponse> {
  const result = await apiRequest<AdminBlogPostResponse>("/admin/blog-posts", {
    method: "POST",
    body: payload,
  });
  await revalidatePublicTags([
    "public-blog-posts",
    "public-blog-categories",
    "public-blog-tags",
    `public-blog-post:${result.slug}`,
  ]);
  return result;
}

export async function updateAdminBlogPost(
  id: string,
  payload: UpsertBlogPostRequest,
): Promise<AdminBlogPostResponse> {
  const result = await apiRequest<AdminBlogPostResponse>(
    `/admin/blog-posts/${encodeURIComponent(id)}`,
    {
      method: "PUT",
      body: payload,
    },
  );
  await revalidatePublicTags([
    "public-blog-posts",
    "public-blog-categories",
    "public-blog-tags",
    `public-blog-post:${result.slug}`,
  ]);
  return result;
}

export async function publishAdminBlogPost(id: string): Promise<AdminBlogPostResponse> {
  const result = await apiRequest<AdminBlogPostResponse>(
    `/admin/blog-posts/${encodeURIComponent(id)}/publish`,
    { method: "POST" },
  );
  await revalidatePublicTags([
    "public-blog-posts",
    "public-blog-categories",
    "public-blog-tags",
    `public-blog-post:${result.slug}`,
  ]);
  return result;
}

export async function unpublishAdminBlogPost(id: string): Promise<AdminBlogPostResponse> {
  const result = await apiRequest<AdminBlogPostResponse>(
    `/admin/blog-posts/${encodeURIComponent(id)}/unpublish`,
    { method: "POST" },
  );
  await revalidatePublicTags([
    "public-blog-posts",
    "public-blog-categories",
    "public-blog-tags",
    `public-blog-post:${result.slug}`,
  ]);
  return result;
}

export async function archiveAdminBlogPost(id: string): Promise<AdminBlogPostResponse> {
  const result = await apiRequest<AdminBlogPostResponse>(
    `/admin/blog-posts/${encodeURIComponent(id)}/archive`,
    { method: "POST" },
  );
  await revalidatePublicTags([
    "public-blog-posts",
    "public-blog-categories",
    "public-blog-tags",
    `public-blog-post:${result.slug}`,
  ]);
  return result;
}

export async function deleteAdminBlogPost(id: string): Promise<void> {
  await apiRequest<void>(`/admin/blog-posts/${encodeURIComponent(id)}`, {
    method: "DELETE",
  });
  await revalidatePublicTags([
    "public-blog-posts",
    "public-blog-categories",
    "public-blog-tags",
  ]);
}

export async function listAdminBlogCategories(
  page = 0,
  size = 50,
): Promise<PageResponse<AdminBlogCategoryResponse>> {
  return apiRequest<PageResponse<AdminBlogCategoryResponse>>(
    `/admin/blog-categories?page=${page}&size=${size}`,
  );
}

export async function createAdminBlogCategory(
  payload: UpsertBlogCategoryRequest,
): Promise<AdminBlogCategoryResponse> {
  const result = await apiRequest<AdminBlogCategoryResponse>("/admin/blog-categories", {
    method: "POST",
    body: payload,
  });
  await revalidatePublicTags(["public-blog-categories", "public-blog-posts"]);
  return result;
}

export async function deleteAdminBlogCategory(id: string): Promise<void> {
  await apiRequest<void>(`/admin/blog-categories/${encodeURIComponent(id)}`, {
    method: "DELETE",
  });
  await revalidatePublicTags(["public-blog-categories", "public-blog-posts"]);
}

export async function listAdminBlogTags(
  page = 0,
  size = 50,
): Promise<PageResponse<AdminBlogTagResponse>> {
  return apiRequest<PageResponse<AdminBlogTagResponse>>(
    `/admin/blog-tags?page=${page}&size=${size}`,
  );
}

export async function createAdminBlogTag(
  payload: UpsertBlogTagRequest,
): Promise<AdminBlogTagResponse> {
  const result = await apiRequest<AdminBlogTagResponse>("/admin/blog-tags", {
    method: "POST",
    body: payload,
  });
  await revalidatePublicTags(["public-blog-tags", "public-blog-posts"]);
  return result;
}

export async function deleteAdminBlogTag(id: string): Promise<void> {
  await apiRequest<void>(`/admin/blog-tags/${encodeURIComponent(id)}`, {
    method: "DELETE",
  });
  await revalidatePublicTags(["public-blog-tags", "public-blog-posts"]);
}

/* ===========================
   Media Library
   =========================== */

export function buildAdminMediaContentUrl(id: string): string {
  return `${publicEnv.apiBaseUrl}/admin/media/${encodeURIComponent(id)}/content`;
}

export async function listAdminMedia(params?: {
  page?: number;
  size?: number;
  visibility?: MediaVisibility;
  uploadStatus?: MediaUploadStatus;
  mimeType?: string;
  search?: string;
}): Promise<PageResponse<AdminMediaResponse>> {
  const qs = new URLSearchParams({
    page: String(params?.page ?? 0),
    size: String(params?.size ?? 24),
  });
  if (params?.visibility) qs.set("visibility", params.visibility);
  if (params?.uploadStatus) qs.set("uploadStatus", params.uploadStatus);
  if (params?.mimeType) qs.set("mimeType", params.mimeType);
  if (params?.search) qs.set("search", params.search);
  return apiRequest<PageResponse<AdminMediaResponse>>(`/admin/media?${qs.toString()}`);
}

export async function uploadAdminMedia(params: {
  file: File;
  purpose?: MediaPurpose;
  visibility?: MediaVisibility;
  title?: string;
  altText?: string;
  caption?: string;
}): Promise<AdminMediaResponse> {
  const formData = new FormData();
  formData.append("file", params.file);
  if (params.purpose) formData.append("purpose", params.purpose);
  if (params.visibility) formData.append("visibility", params.visibility);
  if (params.title) formData.append("title", params.title);
  if (params.altText) formData.append("altText", params.altText);
  if (params.caption) formData.append("caption", params.caption);

  return apiRequest<AdminMediaResponse>("/admin/media/upload", {
    method: "POST",
    formData,
  });
}

export async function updateAdminMediaMetadata(
  id: string,
  payload: UpdateMediaMetadataRequest,
): Promise<AdminMediaResponse> {
  const result = await apiRequest<AdminMediaResponse>(`/admin/media/${encodeURIComponent(id)}`, {
    method: "PATCH",
    body: payload,
  });
  await revalidatePublicTags([
    "public-profile",
    "public-projects",
    "public-blog-posts",
    "public-branding",
  ]);
  return result;
}

export async function deleteAdminMedia(id: string): Promise<void> {
  await apiRequest<void>(`/admin/media/${encodeURIComponent(id)}`, {
    method: "DELETE",
  });
  await revalidatePublicTags([
    "public-profile",
    "public-projects",
    "public-blog-posts",
    "public-branding",
  ]);
}

/* ===========================
   Inquiries
   =========================== */

export async function listAdminInquiries(params?: {
  page?: number;
  size?: number;
  status?: InquiryStatus;
  inquiryType?: InquiryType;
  priority?: InquiryPriority;
  search?: string;
}): Promise<PageResponse<AdminInquirySummaryResponse>> {
  const qs = new URLSearchParams({
    page: String(params?.page ?? 0),
    size: String(params?.size ?? 20),
  });
  if (params?.status) qs.set("status", params.status);
  if (params?.inquiryType) qs.set("inquiryType", params.inquiryType);
  if (params?.priority) qs.set("priority", params.priority);
  if (params?.search) qs.set("search", params.search);
  return apiRequest<PageResponse<AdminInquirySummaryResponse>>(
    `/admin/inquiries?${qs.toString()}`,
  );
}

export async function getAdminInquiryDetail(
  id: string,
): Promise<AdminInquiryDetailResponse> {
  return apiRequest<AdminInquiryDetailResponse>(
    `/admin/inquiries/${encodeURIComponent(id)}`,
  );
}

export async function updateAdminInquiry(
  id: string,
  payload: UpdateInquiryRequest,
): Promise<AdminInquiryDetailResponse> {
  return apiRequest<AdminInquiryDetailResponse>(
    `/admin/inquiries/${encodeURIComponent(id)}`,
    {
      method: "PATCH",
      body: payload,
    },
  );
}

export async function addAdminInquiryNote(
  id: string,
  note: string,
): Promise<InquiryNoteResponse> {
  return apiRequest<InquiryNoteResponse>(
    `/admin/inquiries/${encodeURIComponent(id)}/notes`,
    {
      method: "POST",
      body: { note },
    },
  );
}

/* ===========================
   Resume
   =========================== */

export async function listAdminResumes(): Promise<AdminResumeResponse[]> {
  return apiRequest<AdminResumeResponse[]>("/admin/resume");
}

export async function uploadAdminResume(
  file: File,
  versionLabel?: string,
): Promise<AdminResumeResponse> {
  const formData = new FormData();
  formData.append("file", file);
  if (versionLabel?.trim()) {
    formData.append("versionLabel", versionLabel.trim());
  }
  const result = await apiRequest<AdminResumeResponse>("/admin/resume", {
    method: "POST",
    formData,
  });
  await revalidatePublicTags(["public-profile"]);
  return result;
}

export async function selectAdminResume(id: string): Promise<AdminResumeResponse> {
  const result = await apiRequest<AdminResumeResponse>(
    `/admin/resume/${encodeURIComponent(id)}/select`,
    { method: "POST" },
  );
  await revalidatePublicTags(["public-profile"]);
  return result;
}
