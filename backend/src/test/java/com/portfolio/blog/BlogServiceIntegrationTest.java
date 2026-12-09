package com.portfolio.blog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.portfolio.blog.api.AdminBlogCategoryResponse;
import com.portfolio.blog.api.AdminBlogPostResponse;
import com.portfolio.blog.api.AdminBlogTagResponse;
import com.portfolio.blog.api.PublicBlogCategoryResponse;
import com.portfolio.blog.api.PublicBlogPostDetailResponse;
import com.portfolio.blog.api.PublicBlogPostSummaryResponse;
import com.portfolio.blog.api.PublicBlogTagResponse;
import com.portfolio.blog.api.UpsertBlogCategoryRequest;
import com.portfolio.blog.api.UpsertBlogPostRequest;
import com.portfolio.blog.api.UpsertBlogTagRequest;
import com.portfolio.blog.domain.BlogCategoryRepository;
import com.portfolio.blog.domain.BlogPostRepository;
import com.portfolio.blog.domain.BlogStatus;
import com.portfolio.blog.domain.BlogTagRepository;
import com.portfolio.blog.service.BlogCategoryService;
import com.portfolio.blog.service.BlogPostService;
import com.portfolio.blog.service.BlogTagService;
import com.portfolio.shared.api.PageResponse;
import com.portfolio.shared.exception.BadRequestException;
import com.portfolio.shared.exception.ConflictException;
import com.portfolio.shared.exception.ResourceNotFoundException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class BlogServiceIntegrationTest {

	@Autowired
	private BlogPostService postService;

	@Autowired
	private BlogCategoryService categoryService;

	@Autowired
	private BlogTagService tagService;

	@Autowired
	private BlogPostRepository postRepository;

	@Autowired
	private BlogCategoryRepository categoryRepository;

	@Autowired
	private BlogTagRepository tagRepository;

	@BeforeEach
	@AfterEach
	void cleanBlogTables() {
		postRepository.deleteAll();
		categoryRepository.deleteAll();
		tagRepository.deleteAll();
	}

	@Test
	void managesCategoriesTagsAndPostLifecycle() {
		AdminBlogCategoryResponse backendCat = categoryService.createCategory(
				new UpsertBlogCategoryRequest("Backend Engineering", null, "Java and APIs"));
		AdminBlogCategoryResponse unusedCat = categoryService.createCategory(
				new UpsertBlogCategoryRequest("Unused Category", null, null));

		AdminBlogTagResponse javaTag = tagService.createTag(new UpsertBlogTagRequest("Java 23", null));
		AdminBlogTagResponse unusedTag = tagService.createTag(new UpsertBlogTagRequest("Unused Tag", null));

		AdminBlogPostResponse created = postService.createPost(new UpsertBlogPostRequest(
				"Modular Monoliths in Spring Boot",
				null,
				"Why modular monoliths scale well.",
				"# Modular Monoliths\n\nClean boundaries in **Spring Boot**.",
				null,
				"Modular Monoliths SEO",
				"Architecture guide.",
				"https://portfolio.example.com/blog/modular-monoliths-in-spring-boot",
				List.of(backendCat.id(), backendCat.id()),
				List.of(javaTag.id(), javaTag.id())));

		assertThat(created.status()).isEqualTo(BlogStatus.DRAFT);
		assertThat(created.slug()).isEqualTo("modular-monoliths-in-spring-boot");
		assertThat(created.publishedAt()).isNull();
		assertThat(created.readingTimeMinutes()).isEqualTo(1);
		assertThat(created.categories()).hasSize(1);
		assertThat(created.tags()).hasSize(1);

		// Drafts and unused categories/tags are hidden publicly
		assertThat(categoryService.getPublicCategories()).isEmpty();
		assertThat(tagService.getPublicTags()).isEmpty();
		assertThatThrownBy(() -> postService.getPublicPostBySlug(created.slug()))
				.isInstanceOf(ResourceNotFoundException.class);

		// Publish sets publishedAt and exposes public categories/tags
		AdminBlogPostResponse published = postService.publishPost(created.id());
		assertThat(published.status()).isEqualTo(BlogStatus.PUBLISHED);
		Instant firstPublishedAt = published.publishedAt();
		assertThat(firstPublishedAt).isNotNull();

		// Repeated publish preserves original publishedAt
		AdminBlogPostResponse republished = postService.publishPost(created.id());
		assertThat(republished.publishedAt()).isEqualTo(firstPublishedAt);

		// Editing published post preserves slug (when omitted) and PUBLISHED status
		AdminBlogPostResponse updated = postService.updatePost(created.id(), new UpsertBlogPostRequest(
				"Modular Monoliths Updated",
				null,
				"Updated excerpt.",
				"# Updated\n\n" + "word ".repeat(250),
				null,
				null,
				null,
				null,
				List.of(backendCat.id()),
				List.of(javaTag.id())));
		assertThat(updated.slug()).isEqualTo("modular-monoliths-in-spring-boot");
		assertThat(updated.status()).isEqualTo(BlogStatus.PUBLISHED);
		assertThat(updated.readingTimeMinutes()).isEqualTo(2);

		// Public endpoints return published post and used categories/tags only
		PublicBlogPostDetailResponse detail = postService.getPublicPostBySlug(updated.slug());
		assertThat(detail.renderedHtml()).contains("<h1>Updated</h1>");
		assertThat(categoryService.getPublicCategories())
				.extracting(PublicBlogCategoryResponse::slug)
				.containsExactly(backendCat.slug())
				.doesNotContain(unusedCat.slug());
		assertThat(tagService.getPublicTags())
				.extracting(PublicBlogTagResponse::slug)
				.containsExactly(javaTag.slug())
				.doesNotContain(unusedTag.slug());

		// Deleting category cleans join table without deleting post
		categoryService.deleteCategory(backendCat.id());
		assertThat(postService.getAdminPost(created.id()).categories()).isEmpty();
		assertThat(postRepository.existsById(created.id())).isTrue();

		// Deleting tag cleans join table without deleting post
		tagService.deleteTag(javaTag.id());
		assertThat(postService.getAdminPost(created.id()).tags()).isEmpty();
		assertThat(postRepository.existsById(created.id())).isTrue();

		// Archive removes post from public discovery
		postService.archivePost(created.id());
		assertThatThrownBy(() -> postService.getPublicPostBySlug(updated.slug()))
				.isInstanceOf(ResourceNotFoundException.class);
	}

	@Test
	void enforcesDuplicateSlugsAndSafeCanonicalUrls() {
		categoryService.createCategory(new UpsertBlogCategoryRequest("Java", "java", null));
		assertThatThrownBy(() -> categoryService.createCategory(
						new UpsertBlogCategoryRequest("Java 2", "JAVA", null)))
				.isInstanceOf(ConflictException.class);

		tagService.createTag(new UpsertBlogTagRequest("Spring", "spring"));
		assertThatThrownBy(() -> tagService.createTag(
						new UpsertBlogTagRequest("Spring 2", "SPRING")))
				.isInstanceOf(ConflictException.class);

		postService.createPost(new UpsertBlogPostRequest(
				"First Post", "shared-slug", "Excerpt", "Body",
				null, null, null, null, List.of(), List.of()));
		assertThatThrownBy(() -> postService.createPost(new UpsertBlogPostRequest(
						"Second Post", "SHARED-SLUG", "Excerpt", "Body",
						null, null, null, null, List.of(), List.of())))
				.isInstanceOf(ConflictException.class);

		assertThatThrownBy(() -> postService.createPost(new UpsertBlogPostRequest(
						"Unsafe Canonical", "unsafe-canonical", "Excerpt", "Body",
						null, null, null, "javascript:alert(1)", List.of(), List.of())))
				.isInstanceOf(BadRequestException.class);

		assertThatThrownBy(() -> postService.createPost(new UpsertBlogPostRequest(
						"Missing Category", "missing-cat", "Excerpt", "Body",
						null, null, null, null, List.of(UUID.randomUUID()), List.of())))
				.isInstanceOf(BadRequestException.class);
	}

	@Test
	void filtersPublicPostsByCategoryAndTagWithPagination() {
		AdminBlogCategoryResponse catA = categoryService.createCategory(
				new UpsertBlogCategoryRequest("Architecture", "architecture", null));
		AdminBlogTagResponse tagA = tagService.createTag(
				new UpsertBlogTagRequest("PostgreSQL", "postgresql"));

		AdminBlogPostResponse post1 = postService.createPost(new UpsertBlogPostRequest(
				"Post One", "post-one", "Excerpt 1", "Body 1",
				null, null, null, null, List.of(catA.id()), List.of(tagA.id())));
		postService.publishPost(post1.id());

		AdminBlogPostResponse post2 = postService.createPost(new UpsertBlogPostRequest(
				"Post Two", "post-two", "Excerpt 2", "Body 2",
				null, null, null, null, List.of(), List.of()));
		postService.publishPost(post2.id());

		PageResponse<PublicBlogPostSummaryResponse> byCategory = postService.getPublicPosts(
				0, 10, "architecture", null);
		assertThat(byCategory.totalElements()).isEqualTo(1);
		assertThat(byCategory.content().getFirst().slug()).isEqualTo("post-one");

		PageResponse<PublicBlogPostSummaryResponse> byTag = postService.getPublicPosts(
				0, 10, null, "postgresql");
		assertThat(byTag.totalElements()).isEqualTo(1);
		assertThat(byTag.content().getFirst().slug()).isEqualTo("post-one");
	}
}
