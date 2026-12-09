package com.portfolio.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.portfolio.blog.api.AdminBlogPostResponse;
import com.portfolio.blog.api.UpsertBlogPostRequest;
import com.portfolio.blog.domain.BlogPostRepository;
import com.portfolio.blog.service.BlogPostService;
import com.portfolio.media.api.AdminMediaResponse;
import com.portfolio.media.api.UpdateMediaMetadataRequest;
import com.portfolio.media.domain.MediaAsset;
import com.portfolio.media.domain.MediaAssetRepository;
import com.portfolio.media.domain.MediaPurpose;
import com.portfolio.media.domain.MediaUploadStatus;
import com.portfolio.media.domain.MediaVisibility;
import com.portfolio.media.service.MediaService;
import com.portfolio.media.storage.ObjectStorageService;
import com.portfolio.media.storage.StorageException;
import com.portfolio.projects.api.AdminProjectResponse;
import com.portfolio.projects.api.ProjectMediaItemRequest;
import com.portfolio.projects.api.UpsertProjectRequest;
import com.portfolio.projects.domain.ProjectRepository;
import com.portfolio.projects.service.ProjectService;
import com.portfolio.shared.exception.BadRequestException;
import com.portfolio.shared.exception.ConflictException;
import com.portfolio.shared.exception.ResourceNotFoundException;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
class MediaServiceIntegrationTest {

	@Autowired
	private MediaService mediaService;

	@Autowired
	private MediaAssetRepository mediaAssetRepository;

	@Autowired
	private ProjectService projectService;

	@Autowired
	private ProjectRepository projectRepository;

	@Autowired
	private BlogPostService blogPostService;

	@Autowired
	private BlogPostRepository blogPostRepository;

	@Autowired
	private PlatformTransactionManager transactionManager;

	@MockitoBean
	private ObjectStorageService objectStorageService;

	@BeforeEach
	@AfterEach
	void cleanAll() {
		blogPostRepository.deleteAll();
		projectRepository.deleteAll();
		mediaAssetRepository.deleteAll();
		doNothing().when(objectStorageService).putObject(anyString(), any(), anyString());
		doNothing().when(objectStorageService).deleteObject(anyString());
		when(objectStorageService.buildPublicUrl(anyString())).thenReturn(null);
	}

	@Test
	void uploadsPrivateByDefaultAndGeneratesOpaqueStorageKey() throws Exception {
		byte[] png = createPngBytes(20, 10);
		MockMultipartFile file = new MockMultipartFile("file", "my-avatar.png", "image/png", png);

		AdminMediaResponse uploaded = mediaService.uploadMedia(
				file, MediaPurpose.IMAGE, null, "Avatar", "Owner avatar", null);

		assertThat(uploaded.id()).isNotNull();
		assertThat(uploaded.visibility()).isEqualTo(MediaVisibility.PRIVATE);
		assertThat(uploaded.uploadStatus()).isEqualTo(MediaUploadStatus.READY);
		assertThat(uploaded.width()).isEqualTo(20);
		assertThat(uploaded.height()).isEqualTo(10);
		assertThat(uploaded.publicUrl()).isNull();

		MediaAsset persisted = mediaAssetRepository.findById(uploaded.id()).orElseThrow();
		assertThat(persisted.getStorageKey()).doesNotContain("my-avatar");
		assertThat(persisted.getStorageKey()).endsWith(".png");
	}

	@Test
	void marksAssetFailedWhenStorageUploadFails() throws Exception {
		doThrow(new StorageException("MinIO unreachable"))
				.when(objectStorageService)
				.putObject(anyString(), any(), anyString());

		byte[] png = createPngBytes(8, 8);
		MockMultipartFile file = new MockMultipartFile("file", "fail.png", "image/png", png);

		assertThatThrownBy(() -> mediaService.uploadMedia(
						file, MediaPurpose.IMAGE, MediaVisibility.PUBLIC, null, null, null))
				.isInstanceOf(StorageException.class);

		List<MediaAsset> assets = mediaAssetRepository.findAll();
		assertThat(assets).hasSize(1);
		assertThat(assets.getFirst().getUploadStatus()).isEqualTo(MediaUploadStatus.FAILED);
		assertThatThrownBy(() -> mediaService.getPublicMediaContent(assets.getFirst().getId()))
				.isInstanceOf(ResourceNotFoundException.class);
	}

	@Test
	void preventsDeletingReferencedMediaAndPreservesContent() throws Exception {
		byte[] png = createPngBytes(12, 12);
		AdminMediaResponse asset = mediaService.uploadMedia(
				new MockMultipartFile("file", "cover.png", "image/png", png),
				MediaPurpose.IMAGE,
				MediaVisibility.PUBLIC,
				"Cover",
				"Alt",
				null);

		AdminProjectResponse project = projectService.createProject(new UpsertProjectRequest(
				"Media Project",
				"media-project",
				"Summary",
				null,
				null,
				"Content",
				asset.id(),
				null,
				null,
				false,
				0,
				null,
				null,
				List.of("Java"),
				List.of(new ProjectMediaItemRequest(asset.id(), 0, "Gallery view"))));

		AdminBlogPostResponse post = blogPostService.createPost(new UpsertBlogPostRequest(
				"Media Post",
				"media-post",
				"Excerpt",
				"Body content",
				asset.id(),
				null,
				null,
				null,
				List.of(),
				List.of()));

		AdminMediaResponse fetched = mediaService.getAdminMedia(asset.id());
		assertThat(fetched.usage().inUse()).isTrue();
		assertThat(fetched.usage().references()).hasSize(3);

		assertThatThrownBy(() -> mediaService.deleteMedia(asset.id()))
				.isInstanceOf(ConflictException.class);
		verify(objectStorageService, never()).deleteObject(anyString());
		assertThat(projectRepository.existsById(project.id())).isTrue();
		assertThat(blogPostRepository.existsById(post.id())).isTrue();

		// Direct repository delete is also blocked by PostgreSQL FK constraint
		MediaAsset referenced = mediaAssetRepository.findById(asset.id()).orElseThrow();
		assertThatThrownBy(() -> {
			mediaAssetRepository.delete(referenced);
			mediaAssetRepository.flush();
		}).isInstanceOf(DataIntegrityViolationException.class);

		// Detach references, then deletion succeeds and removes object from storage
		projectService.deleteProject(project.id());
		blogPostService.deletePost(post.id());

		mediaService.deleteMedia(asset.id());
		verify(objectStorageService).deleteObject(anyString());
		assertThat(mediaAssetRepository.existsById(asset.id())).isFalse();
	}

	@Test
	void keepsMetadataWhenStorageDeletionFails() throws Exception {
		byte[] png = createPngBytes(8, 8);
		AdminMediaResponse asset = mediaService.uploadMedia(
				new MockMultipartFile("file", "keep.png", "image/png", png),
				MediaPurpose.IMAGE,
				MediaVisibility.PRIVATE,
				null,
				null,
				null);

		doThrow(new StorageException("Delete failed"))
				.when(objectStorageService)
				.deleteObject(anyString());

		assertThatThrownBy(() -> mediaService.deleteMedia(asset.id()))
				.isInstanceOf(StorageException.class);
		assertThat(mediaAssetRepository.existsById(asset.id())).isTrue();
	}

	@Test
	void keepsDocumentsPrivateEvenOnMetadataUpdate() {
		byte[] pdf = "%PDF-1.7\n1 0 obj\n<<>>\nendobj\n".getBytes(StandardCharsets.US_ASCII);
		AdminMediaResponse doc = mediaService.uploadMedia(
				new MockMultipartFile("file", "resume.pdf", "application/pdf", pdf),
				MediaPurpose.DOCUMENT,
				MediaVisibility.PRIVATE,
				"Resume",
				null,
				null);

		assertThatThrownBy(() -> mediaService.updateMetadata(
						doc.id(), new UpdateMediaMetadataRequest("Resume", null, null, MediaVisibility.PUBLIC)))
				.isInstanceOf(BadRequestException.class);
	}

	@Test
	void attemptsStorageCleanupWhenDatabaseFinalizationFailsAndCleanupFailureDoesNotMarkReady()
			throws Exception {
		byte[] png = createPngBytes(8, 8);
		MockMultipartFile file = new MockMultipartFile("file", "final-fail.png", "image/png", png);

		// Simulate PENDING row disappearing before finalization, and S3 cleanup also failing.
		doAnswer(invocation -> {
			mediaAssetRepository.deleteAll();
			return null;
		}).when(objectStorageService).putObject(anyString(), any(), anyString());

		doThrow(new StorageException("Cleanup failed"))
				.when(objectStorageService)
				.deleteObject(anyString());

		assertThatThrownBy(() -> mediaService.uploadMedia(
						file, MediaPurpose.IMAGE, MediaVisibility.PUBLIC, null, null, null))
				.isInstanceOf(ResourceNotFoundException.class);

		verify(objectStorageService).deleteObject(anyString());
		assertThat(mediaAssetRepository.findAll())
				.noneMatch(a -> a.getUploadStatus() == MediaUploadStatus.READY);
	}

	@Test
	void concurrentAssignmentAndDeletionSerializeWithoutOrphanedReferences() throws Exception {
		byte[] png = createPngBytes(10, 10);
		AdminMediaResponse asset = mediaService.uploadMedia(
				new MockMultipartFile("file", "race.png", "image/png", png),
				MediaPurpose.IMAGE,
				MediaVisibility.PUBLIC,
				"Race Asset",
				null,
				null);

		CountDownLatch ready = new CountDownLatch(2);
		CountDownLatch start = new CountDownLatch(1);

		try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
			Future<Throwable> assignFuture = executor.submit(() -> {
				ready.countDown();
				start.await(5, TimeUnit.SECONDS);
				try {
					projectService.createProject(new UpsertProjectRequest(
							"Concurrent Project",
							"concurrent-project",
							"Summary",
							null,
							null,
							"Content",
							asset.id(),
							null,
							null,
							false,
							0,
							null,
							null,
							List.of("Java")));
					return null;
				} catch (Throwable t) {
					return t;
				}
			});

			Future<Throwable> deleteFuture = executor.submit(() -> {
				ready.countDown();
				start.await(5, TimeUnit.SECONDS);
				try {
					mediaService.deleteMedia(asset.id());
					return null;
				} catch (Throwable t) {
					return t;
				}
			});

			assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
			start.countDown();

			Throwable assignResult = assignFuture.get(10, TimeUnit.SECONDS);
			Throwable deleteResult = deleteFuture.get(10, TimeUnit.SECONDS);

			if (assignResult == null) {
				// Assignment won: deletion must be rejected and S3 object must remain intact.
				assertThat(deleteResult).isInstanceOf(ConflictException.class);
				assertThat(projectRepository.count()).isEqualTo(1L);
				assertThat(mediaAssetRepository.existsById(asset.id())).isTrue();
				verify(objectStorageService, never()).deleteObject(anyString());
			} else {
				// Deletion won: assignment must be rejected and no project may reference missing media.
				assertThat(deleteResult).isNull();
				assertThat(assignResult).isInstanceOf(BadRequestException.class);
				assertThat(projectRepository.count()).isZero();
				assertThat(mediaAssetRepository.existsById(asset.id())).isFalse();
				verify(objectStorageService).deleteObject(anyString());
			}
		}
	}

	@Test
	void uploadSuccessInsideOuterTransactionRemainsReadyAfterOuterRollbackAndPutObjectRunsWithoutActiveTx()
			throws Exception {
		byte[] png = createPngBytes(14, 14);
		MockMultipartFile file = new MockMultipartFile("file", "outer-ok.png", "image/png", png);

		AtomicBoolean txActiveDuringPutObject = new AtomicBoolean(true);
		doAnswer(invocation -> {
			txActiveDuringPutObject.set(TransactionSynchronizationManager.isActualTransactionActive());
			return null;
		}).when(objectStorageService).putObject(anyString(), any(), anyString());

		TransactionTemplate outerTx = new TransactionTemplate(transactionManager);
		AtomicReference<UUID> uploadedId = new AtomicReference<>();

		outerTx.executeWithoutResult(status -> {
			AdminMediaResponse res = mediaService.uploadMedia(
					file, MediaPurpose.IMAGE, MediaVisibility.PUBLIC, "Outer", null, null);
			uploadedId.set(res.id());
			status.setRollbackOnly();
		});

		assertThat(txActiveDuringPutObject.get()).isFalse();
		MediaAsset persisted = mediaAssetRepository.findById(uploadedId.get()).orElseThrow();
		assertThat(persisted.getUploadStatus()).isEqualTo(MediaUploadStatus.READY);
		assertThat(persisted.isPubliclyDeliverable()).isTrue();
	}

	@Test
	void uploadFailureInsideOuterTransactionPersistsFailedAfterOuterRollback() throws Exception {
		byte[] png = createPngBytes(10, 10);
		MockMultipartFile file = new MockMultipartFile("file", "outer-fail.png", "image/png", png);

		doThrow(new StorageException("S3 outage"))
				.when(objectStorageService)
				.putObject(anyString(), any(), anyString());

		TransactionTemplate outerTx = new TransactionTemplate(transactionManager);
		assertThatThrownBy(() -> outerTx.executeWithoutResult(status ->
				mediaService.uploadMedia(file, MediaPurpose.IMAGE, MediaVisibility.PRIVATE, null, null, null)))
				.isInstanceOf(StorageException.class);

		List<MediaAsset> assets = mediaAssetRepository.findAll();
		assertThat(assets).hasSize(1);
		assertThat(assets.getFirst().getUploadStatus()).isEqualTo(MediaUploadStatus.FAILED);
	}

	@Test
	void postS3DeleteDatabaseCommitFailureMarksAssetFailedInsteadOfReady() throws Exception {
		byte[] png = createPngBytes(12, 12);
		AdminMediaResponse asset = mediaService.uploadMedia(
				new MockMultipartFile("file", "commit-fail.png", "image/png", png),
				MediaPurpose.IMAGE,
				MediaVisibility.PUBLIC,
				"Commit Fail",
				null,
				null);

		// Simulate DB commit failure after S3 deleteObject has already succeeded.
		doAnswer(invocation -> {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void beforeCommit(boolean readOnly) {
					throw new RuntimeException("Simulated DB commit failure");
				}
			});
			return null;
		}).when(objectStorageService).deleteObject(anyString());

		assertThatThrownBy(() -> mediaService.deleteMedia(asset.id()))
				.isInstanceOf(RuntimeException.class);

		MediaAsset afterFailure = mediaAssetRepository.findById(asset.id()).orElseThrow();
		assertThat(afterFailure.getUploadStatus()).isEqualTo(MediaUploadStatus.FAILED);
		assertThat(afterFailure.isPubliclyDeliverable()).isFalse();

		// Admin retry deletes the FAILED metadata row without calling S3 delete again.
		doNothing().when(objectStorageService).deleteObject(anyString());
		mediaService.deleteMedia(asset.id());
		assertThat(mediaAssetRepository.existsById(asset.id())).isFalse();
	}

	private byte[] createPngBytes(int width, int height) throws IOException {
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageIO.write(image, "png", out);
		return out.toByteArray();
	}
}
