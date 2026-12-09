package com.portfolio.resume;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import com.portfolio.media.domain.MediaAsset;
import com.portfolio.media.domain.MediaAssetRepository;
import com.portfolio.media.domain.MediaUploadStatus;
import com.portfolio.media.domain.MediaVisibility;
import com.portfolio.media.service.MediaService;
import com.portfolio.media.storage.ObjectStorageService;
import com.portfolio.media.storage.StorageException;
import com.portfolio.resume.api.AdminResumeResponse;
import com.portfolio.resume.domain.ResumeAsset;
import com.portfolio.resume.domain.ResumeAssetRepository;
import com.portfolio.resume.service.ResumeService;
import com.portfolio.shared.exception.BadRequestException;
import com.portfolio.shared.exception.ConflictException;
import com.portfolio.shared.exception.ResourceNotFoundException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
class ResumeServiceIntegrationTest {

	private static final byte[] VALID_PDF_V1 = "%PDF-1.7\n%v1\n".getBytes(StandardCharsets.US_ASCII);
	private static final byte[] VALID_PDF_V2 = "%PDF-1.7\n%v2\n".getBytes(StandardCharsets.US_ASCII);

	@Autowired
	private ResumeService resumeService;

	@Autowired
	private ResumeAssetRepository resumeAssetRepository;

	@Autowired
	private MediaAssetRepository mediaAssetRepository;

	@Autowired
	private MediaService mediaService;

	@MockitoBean
	private ObjectStorageService objectStorageService;

	@BeforeEach
	@AfterEach
	void cleanAll() {
		resumeAssetRepository.deleteAll();
		mediaAssetRepository.deleteAll();
		doNothing().when(objectStorageService).putObject(anyString(), any(), anyString());
		doNothing().when(objectStorageService).deleteObject(anyString());
		when(objectStorageService.buildPublicUrl(anyString())).thenReturn(null);
	}

	@Test
	void uploadsPrivateVersionsSelectsCurrentPublicAndProtectsMediaReference() {
		// No current public resume initially
		assertThatThrownBy(() -> resumeService.getPublicResumeContent())
				.isInstanceOf(ResourceNotFoundException.class);

		AdminResumeResponse v1 = resumeService.uploadResumeVersion(
				new MockMultipartFile("file", "resume-v1.pdf", "application/pdf", VALID_PDF_V1),
				"2026 Q1");
		assertThat(v1.isCurrentPublic()).isFalse();
		assertThat(v1.uploadStatus()).isEqualTo(MediaUploadStatus.READY);

		// Uploaded version remains private until explicitly selected
		assertThatThrownBy(() -> resumeService.getPublicResumeContent())
				.isInstanceOf(ResourceNotFoundException.class);

		AdminResumeResponse v2 = resumeService.uploadResumeVersion(
				new MockMultipartFile("file", "resume-v2.pdf", "application/pdf", VALID_PDF_V2),
				"2026 Q2");
		assertThat(v2.isCurrentPublic()).isFalse();

		// Select v1 as current public
		AdminResumeResponse selectedV1 = resumeService.selectCurrentPublicResume(v1.id());
		assertThat(selectedV1.isCurrentPublic()).isTrue();

		// Repeated selection is idempotent
		AdminResumeResponse reselectedV1 = resumeService.selectCurrentPublicResume(v1.id());
		assertThat(reselectedV1.isCurrentPublic()).isTrue();

		// Select v2: v1 becomes private, v2 becomes current public
		AdminResumeResponse selectedV2 = resumeService.selectCurrentPublicResume(v2.id());
		assertThat(selectedV2.isCurrentPublic()).isTrue();

		List<AdminResumeResponse> versions = resumeService.listResumeVersions();
		assertThat(versions).hasSize(2);
		assertThat(versions.stream().filter(AdminResumeResponse::isCurrentPublic).count()).isEqualTo(1);
		assertThat(resumeService.getResumeVersion(v1.id()).isCurrentPublic()).isFalse();

		// Public resume serves v2 bytes
		when(objectStorageService.getObject(anyString())).thenReturn(VALID_PDF_V2);
		ResumeService.ResumeContent publicContent = resumeService.getPublicResumeContent();
		assertThat(publicContent.mimeType()).isEqualTo("application/pdf");
		assertThat(publicContent.bytes()).isEqualTo(VALID_PDF_V2);

		// Media asset referenced by resume cannot be deleted
		assertThat(mediaService.getAdminMedia(v1.mediaAssetId()).usage().inUse()).isTrue();
		assertThatThrownBy(() -> mediaService.deleteMedia(v1.mediaAssetId()))
				.isInstanceOf(ConflictException.class);
	}

	@Test
	void rejectsNonPdfInvalidPdfAndStorageFailures() {
		assertThatThrownBy(() -> resumeService.uploadResumeVersion(
						new MockMultipartFile("file", "photo.png", "image/png", new byte[] { 1, 2, 3 }),
						"Invalid"))
				.isInstanceOf(BadRequestException.class);

		assertThatThrownBy(() -> resumeService.uploadResumeVersion(
						new MockMultipartFile("file", "fake.pdf", "application/pdf", "not-a-pdf".getBytes()),
						"Fake"))
				.isInstanceOf(BadRequestException.class);

		doThrow(new StorageException("S3 down"))
				.when(objectStorageService)
				.putObject(anyString(), any(), anyString());

		assertThatThrownBy(() -> resumeService.uploadResumeVersion(
						new MockMultipartFile("file", "resume.pdf", "application/pdf", VALID_PDF_V1),
						"Failed"))
				.isInstanceOf(StorageException.class);

		assertThat(resumeAssetRepository.count()).isZero();
		assertThat(mediaAssetRepository.findAll())
				.hasSize(1)
				.allMatch(m -> m.getUploadStatus() == MediaUploadStatus.FAILED);
	}

	@Test
	void databasePartialUniqueIndexPreventsTwoCurrentPublicResumes() {
		MediaAsset m1 = mediaAssetRepository.saveAndFlush(new MediaAsset(
				UUID.randomUUID(), "media/r1.pdf", "r1.pdf", "application/pdf", 100,
				null, "R1", null, MediaVisibility.PRIVATE));
		MediaAsset m2 = mediaAssetRepository.saveAndFlush(new MediaAsset(
				UUID.randomUUID(), "media/r2.pdf", "r2.pdf", "application/pdf", 100,
				null, "R2", null, MediaVisibility.PRIVATE));

		resumeAssetRepository.saveAndFlush(new ResumeAsset(UUID.randomUUID(), m1.getId(), "v1", true));

		ResumeAsset conflicting = new ResumeAsset(UUID.randomUUID(), m2.getId(), "v2", true);
		assertThatThrownBy(() -> resumeAssetRepository.saveAndFlush(conflicting))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void concurrentCurrentPublicSelectionMaintainsSingleCurrentVersion() throws Exception {
		AdminResumeResponse v1 = resumeService.uploadResumeVersion(
				new MockMultipartFile("file", "r1.pdf", "application/pdf", VALID_PDF_V1), "v1");
		AdminResumeResponse v2 = resumeService.uploadResumeVersion(
				new MockMultipartFile("file", "r2.pdf", "application/pdf", VALID_PDF_V2), "v2");

		CountDownLatch ready = new CountDownLatch(2);
		CountDownLatch start = new CountDownLatch(1);

		try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
			Future<Throwable> f1 = executor.submit(() -> {
				ready.countDown();
				start.await(5, TimeUnit.SECONDS);
				try {
					resumeService.selectCurrentPublicResume(v1.id());
					return null;
				} catch (Throwable t) {
					return t;
				}
			});
			Future<Throwable> f2 = executor.submit(() -> {
				ready.countDown();
				start.await(5, TimeUnit.SECONDS);
				try {
					resumeService.selectCurrentPublicResume(v2.id());
					return null;
				} catch (Throwable t) {
					return t;
				}
			});

			assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
			start.countDown();

			assertThat(f1.get(10, TimeUnit.SECONDS)).isNull();
			assertThat(f2.get(10, TimeUnit.SECONDS)).isNull();
		}

		long currentCount = resumeAssetRepository.findAll().stream()
				.filter(ResumeAsset::isCurrentPublic)
				.count();
		assertThat(currentCount).isEqualTo(1L);
	}
}
