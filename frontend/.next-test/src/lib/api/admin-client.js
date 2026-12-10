"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.fetchCsrf = fetchCsrf;
exports.loginAdmin = loginAdmin;
exports.getAuthMe = getAuthMe;
exports.logoutAdmin = logoutAdmin;
exports.getAdminProfile = getAdminProfile;
exports.updateAdminProfile = updateAdminProfile;
exports.listAdminSkills = listAdminSkills;
exports.createAdminSkill = createAdminSkill;
exports.updateAdminSkill = updateAdminSkill;
exports.deleteAdminSkill = deleteAdminSkill;
exports.listAdminExperience = listAdminExperience;
exports.createAdminExperience = createAdminExperience;
exports.updateAdminExperience = updateAdminExperience;
exports.deleteAdminExperience = deleteAdminExperience;
exports.listAdminEducation = listAdminEducation;
exports.createAdminEducation = createAdminEducation;
exports.updateAdminEducation = updateAdminEducation;
exports.deleteAdminEducation = deleteAdminEducation;
exports.listAdminSocialLinks = listAdminSocialLinks;
exports.createAdminSocialLink = createAdminSocialLink;
exports.updateAdminSocialLink = updateAdminSocialLink;
exports.deleteAdminSocialLink = deleteAdminSocialLink;
exports.listAdminProjects = listAdminProjects;
exports.createAdminProject = createAdminProject;
exports.updateAdminProject = updateAdminProject;
exports.publishAdminProject = publishAdminProject;
exports.unpublishAdminProject = unpublishAdminProject;
exports.archiveAdminProject = archiveAdminProject;
exports.deleteAdminProject = deleteAdminProject;
exports.listAdminBlogPosts = listAdminBlogPosts;
exports.createAdminBlogPost = createAdminBlogPost;
exports.updateAdminBlogPost = updateAdminBlogPost;
exports.publishAdminBlogPost = publishAdminBlogPost;
exports.unpublishAdminBlogPost = unpublishAdminBlogPost;
exports.archiveAdminBlogPost = archiveAdminBlogPost;
exports.deleteAdminBlogPost = deleteAdminBlogPost;
exports.listAdminBlogCategories = listAdminBlogCategories;
exports.createAdminBlogCategory = createAdminBlogCategory;
exports.deleteAdminBlogCategory = deleteAdminBlogCategory;
exports.listAdminBlogTags = listAdminBlogTags;
exports.createAdminBlogTag = createAdminBlogTag;
exports.deleteAdminBlogTag = deleteAdminBlogTag;
exports.buildAdminMediaContentUrl = buildAdminMediaContentUrl;
exports.listAdminMedia = listAdminMedia;
exports.uploadAdminMedia = uploadAdminMedia;
exports.updateAdminMediaMetadata = updateAdminMediaMetadata;
exports.deleteAdminMedia = deleteAdminMedia;
exports.listAdminInquiries = listAdminInquiries;
exports.getAdminInquiryDetail = getAdminInquiryDetail;
exports.updateAdminInquiry = updateAdminInquiry;
exports.addAdminInquiryNote = addAdminInquiryNote;
exports.listAdminResumes = listAdminResumes;
exports.uploadAdminResume = uploadAdminResume;
exports.selectAdminResume = selectAdminResume;
const env_1 = require("../env");
const http_client_1 = require("./http-client");
/* ===========================
   Auth
   =========================== */
async function fetchCsrf() {
    await (0, http_client_1.ensureCsrfToken)();
}
async function loginAdmin(payload) {
    await (0, http_client_1.ensureCsrfToken)();
    return (0, http_client_1.apiRequest)("/auth/login", {
        method: "POST",
        body: payload,
    });
}
async function getAuthMe() {
    return (0, http_client_1.apiRequest)("/auth/me", { method: "GET" });
}
async function logoutAdmin() {
    try {
        await (0, http_client_1.apiRequest)("/auth/logout", { method: "POST" });
    }
    finally {
        (0, http_client_1.clearCookieValue)("XSRF-TOKEN");
    }
}
/* ===========================
   Profile
   =========================== */
async function getAdminProfile() {
    return (0, http_client_1.apiRequest)("/admin/profile");
}
async function updateAdminProfile(payload) {
    return (0, http_client_1.apiRequest)("/admin/profile", {
        method: "PUT",
        body: payload,
    });
}
/* ===========================
   Skills
   =========================== */
async function listAdminSkills() {
    return (0, http_client_1.apiRequest)("/admin/skills");
}
async function createAdminSkill(payload) {
    return (0, http_client_1.apiRequest)("/admin/skills", {
        method: "POST",
        body: payload,
    });
}
async function updateAdminSkill(id, payload) {
    return (0, http_client_1.apiRequest)(`/admin/skills/${encodeURIComponent(id)}`, {
        method: "PUT",
        body: payload,
    });
}
async function deleteAdminSkill(id) {
    return (0, http_client_1.apiRequest)(`/admin/skills/${encodeURIComponent(id)}`, {
        method: "DELETE",
    });
}
/* ===========================
   Experience
   =========================== */
async function listAdminExperience() {
    return (0, http_client_1.apiRequest)("/admin/experience");
}
async function createAdminExperience(payload) {
    return (0, http_client_1.apiRequest)("/admin/experience", {
        method: "POST",
        body: payload,
    });
}
async function updateAdminExperience(id, payload) {
    return (0, http_client_1.apiRequest)(`/admin/experience/${encodeURIComponent(id)}`, {
        method: "PUT",
        body: payload,
    });
}
async function deleteAdminExperience(id) {
    return (0, http_client_1.apiRequest)(`/admin/experience/${encodeURIComponent(id)}`, {
        method: "DELETE",
    });
}
/* ===========================
   Education
   =========================== */
async function listAdminEducation() {
    return (0, http_client_1.apiRequest)("/admin/education");
}
async function createAdminEducation(payload) {
    return (0, http_client_1.apiRequest)("/admin/education", {
        method: "POST",
        body: payload,
    });
}
async function updateAdminEducation(id, payload) {
    return (0, http_client_1.apiRequest)(`/admin/education/${encodeURIComponent(id)}`, {
        method: "PUT",
        body: payload,
    });
}
async function deleteAdminEducation(id) {
    return (0, http_client_1.apiRequest)(`/admin/education/${encodeURIComponent(id)}`, {
        method: "DELETE",
    });
}
/* ===========================
   Social Links
   =========================== */
async function listAdminSocialLinks() {
    return (0, http_client_1.apiRequest)("/admin/social-links");
}
async function createAdminSocialLink(payload) {
    return (0, http_client_1.apiRequest)("/admin/social-links", {
        method: "POST",
        body: payload,
    });
}
async function updateAdminSocialLink(id, payload) {
    return (0, http_client_1.apiRequest)(`/admin/social-links/${encodeURIComponent(id)}`, {
        method: "PUT",
        body: payload,
    });
}
async function deleteAdminSocialLink(id) {
    return (0, http_client_1.apiRequest)(`/admin/social-links/${encodeURIComponent(id)}`, {
        method: "DELETE",
    });
}
/* ===========================
   Projects
   =========================== */
async function listAdminProjects(params) {
    const qs = new URLSearchParams({
        page: String(params?.page ?? 0),
        size: String(params?.size ?? 20),
    });
    if (params?.status)
        qs.set("status", params.status);
    if (typeof params?.featured === "boolean")
        qs.set("featured", String(params.featured));
    return (0, http_client_1.apiRequest)(`/admin/projects?${qs.toString()}`);
}
async function createAdminProject(payload) {
    return (0, http_client_1.apiRequest)("/admin/projects", {
        method: "POST",
        body: payload,
    });
}
async function updateAdminProject(id, payload) {
    return (0, http_client_1.apiRequest)(`/admin/projects/${encodeURIComponent(id)}`, {
        method: "PUT",
        body: payload,
    });
}
async function publishAdminProject(id) {
    return (0, http_client_1.apiRequest)(`/admin/projects/${encodeURIComponent(id)}/publish`, { method: "POST" });
}
async function unpublishAdminProject(id) {
    return (0, http_client_1.apiRequest)(`/admin/projects/${encodeURIComponent(id)}/unpublish`, { method: "POST" });
}
async function archiveAdminProject(id) {
    return (0, http_client_1.apiRequest)(`/admin/projects/${encodeURIComponent(id)}/archive`, { method: "POST" });
}
async function deleteAdminProject(id) {
    return (0, http_client_1.apiRequest)(`/admin/projects/${encodeURIComponent(id)}`, {
        method: "DELETE",
    });
}
/* ===========================
   Blog Posts, Categories, Tags
   =========================== */
async function listAdminBlogPosts(params) {
    const qs = new URLSearchParams({
        page: String(params?.page ?? 0),
        size: String(params?.size ?? 20),
    });
    if (params?.status)
        qs.set("status", params.status);
    if (params?.search)
        qs.set("search", params.search);
    return (0, http_client_1.apiRequest)(`/admin/blog-posts?${qs.toString()}`);
}
async function createAdminBlogPost(payload) {
    return (0, http_client_1.apiRequest)("/admin/blog-posts", {
        method: "POST",
        body: payload,
    });
}
async function updateAdminBlogPost(id, payload) {
    return (0, http_client_1.apiRequest)(`/admin/blog-posts/${encodeURIComponent(id)}`, {
        method: "PUT",
        body: payload,
    });
}
async function publishAdminBlogPost(id) {
    return (0, http_client_1.apiRequest)(`/admin/blog-posts/${encodeURIComponent(id)}/publish`, { method: "POST" });
}
async function unpublishAdminBlogPost(id) {
    return (0, http_client_1.apiRequest)(`/admin/blog-posts/${encodeURIComponent(id)}/unpublish`, { method: "POST" });
}
async function archiveAdminBlogPost(id) {
    return (0, http_client_1.apiRequest)(`/admin/blog-posts/${encodeURIComponent(id)}/archive`, { method: "POST" });
}
async function deleteAdminBlogPost(id) {
    return (0, http_client_1.apiRequest)(`/admin/blog-posts/${encodeURIComponent(id)}`, {
        method: "DELETE",
    });
}
async function listAdminBlogCategories(page = 0, size = 50) {
    return (0, http_client_1.apiRequest)(`/admin/blog-categories?page=${page}&size=${size}`);
}
async function createAdminBlogCategory(payload) {
    return (0, http_client_1.apiRequest)("/admin/blog-categories", {
        method: "POST",
        body: payload,
    });
}
async function deleteAdminBlogCategory(id) {
    return (0, http_client_1.apiRequest)(`/admin/blog-categories/${encodeURIComponent(id)}`, {
        method: "DELETE",
    });
}
async function listAdminBlogTags(page = 0, size = 50) {
    return (0, http_client_1.apiRequest)(`/admin/blog-tags?page=${page}&size=${size}`);
}
async function createAdminBlogTag(payload) {
    return (0, http_client_1.apiRequest)("/admin/blog-tags", {
        method: "POST",
        body: payload,
    });
}
async function deleteAdminBlogTag(id) {
    return (0, http_client_1.apiRequest)(`/admin/blog-tags/${encodeURIComponent(id)}`, {
        method: "DELETE",
    });
}
/* ===========================
   Media Library
   =========================== */
function buildAdminMediaContentUrl(id) {
    return `${env_1.publicEnv.apiBaseUrl}/admin/media/${encodeURIComponent(id)}/content`;
}
async function listAdminMedia(params) {
    const qs = new URLSearchParams({
        page: String(params?.page ?? 0),
        size: String(params?.size ?? 24),
    });
    if (params?.visibility)
        qs.set("visibility", params.visibility);
    if (params?.uploadStatus)
        qs.set("uploadStatus", params.uploadStatus);
    if (params?.mimeType)
        qs.set("mimeType", params.mimeType);
    if (params?.search)
        qs.set("search", params.search);
    return (0, http_client_1.apiRequest)(`/admin/media?${qs.toString()}`);
}
async function uploadAdminMedia(params) {
    const formData = new FormData();
    formData.append("file", params.file);
    if (params.purpose)
        formData.append("purpose", params.purpose);
    if (params.visibility)
        formData.append("visibility", params.visibility);
    if (params.title)
        formData.append("title", params.title);
    if (params.altText)
        formData.append("altText", params.altText);
    if (params.caption)
        formData.append("caption", params.caption);
    return (0, http_client_1.apiRequest)("/admin/media/upload", {
        method: "POST",
        formData,
    });
}
async function updateAdminMediaMetadata(id, payload) {
    return (0, http_client_1.apiRequest)(`/admin/media/${encodeURIComponent(id)}`, {
        method: "PATCH",
        body: payload,
    });
}
async function deleteAdminMedia(id) {
    return (0, http_client_1.apiRequest)(`/admin/media/${encodeURIComponent(id)}`, {
        method: "DELETE",
    });
}
/* ===========================
   Inquiries
   =========================== */
async function listAdminInquiries(params) {
    const qs = new URLSearchParams({
        page: String(params?.page ?? 0),
        size: String(params?.size ?? 20),
    });
    if (params?.status)
        qs.set("status", params.status);
    if (params?.inquiryType)
        qs.set("inquiryType", params.inquiryType);
    if (params?.priority)
        qs.set("priority", params.priority);
    if (params?.search)
        qs.set("search", params.search);
    return (0, http_client_1.apiRequest)(`/admin/inquiries?${qs.toString()}`);
}
async function getAdminInquiryDetail(id) {
    return (0, http_client_1.apiRequest)(`/admin/inquiries/${encodeURIComponent(id)}`);
}
async function updateAdminInquiry(id, payload) {
    return (0, http_client_1.apiRequest)(`/admin/inquiries/${encodeURIComponent(id)}`, {
        method: "PATCH",
        body: payload,
    });
}
async function addAdminInquiryNote(id, note) {
    return (0, http_client_1.apiRequest)(`/admin/inquiries/${encodeURIComponent(id)}/notes`, {
        method: "POST",
        body: { note },
    });
}
/* ===========================
   Resume
   =========================== */
async function listAdminResumes() {
    return (0, http_client_1.apiRequest)("/admin/resume");
}
async function uploadAdminResume(file, versionLabel) {
    const formData = new FormData();
    formData.append("file", file);
    if (versionLabel?.trim()) {
        formData.append("versionLabel", versionLabel.trim());
    }
    return (0, http_client_1.apiRequest)("/admin/resume", {
        method: "POST",
        formData,
    });
}
async function selectAdminResume(id) {
    return (0, http_client_1.apiRequest)(`/admin/resume/${encodeURIComponent(id)}/select`, { method: "POST" });
}
