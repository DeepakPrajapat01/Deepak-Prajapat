package com.portfolio.media.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.portfolio.media.domain.MediaPurpose;
import com.portfolio.media.storage.MediaProperties;
import com.portfolio.shared.exception.BadRequestException;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class MediaFileValidatorTest {

	private final MediaFileValidator validator =
			new MediaFileValidator(new MediaProperties(1024 * 1024, 2 * 1024 * 1024));

	@Test
	void validatesJpegPngWebpAndPdfFiles() throws Exception {
		byte[] jpeg = createImageBytes("jpg", 12, 8);
		MediaFileValidator.ValidatedMediaFile validJpeg = validator.validate(
				new MockMultipartFile("file", "photo.jpg", "image/jpeg", jpeg), MediaPurpose.IMAGE);
		assertThat(validJpeg.mimeType()).isEqualTo("image/jpeg");
		assertThat(validJpeg.width()).isEqualTo(12);
		assertThat(validJpeg.height()).isEqualTo(8);

		byte[] png = createImageBytes("png", 16, 10);
		MediaFileValidator.ValidatedMediaFile validPng = validator.validate(
				new MockMultipartFile("file", "diagram.png", "image/png", png), MediaPurpose.IMAGE);
		assertThat(validPng.mimeType()).isEqualTo("image/png");
		assertThat(validPng.width()).isEqualTo(16);
		assertThat(validPng.height()).isEqualTo(10);

		byte[] webp = createMinimalLosslessWebp();
		MediaFileValidator.ValidatedMediaFile validWebp = validator.validate(
				new MockMultipartFile("file", "banner.webp", "image/webp", webp), MediaPurpose.IMAGE);
		assertThat(validWebp.mimeType()).isEqualTo("image/webp");
		assertThat(validWebp.width()).isEqualTo(1);
		assertThat(validWebp.height()).isEqualTo(1);

		byte[] pdf = "%PDF-1.7\n1 0 obj\n<<>>\nendobj\n".getBytes(StandardCharsets.US_ASCII);
		MediaFileValidator.ValidatedMediaFile validPdf = validator.validate(
				new MockMultipartFile("file", "resume.pdf", "application/pdf", pdf), MediaPurpose.DOCUMENT);
		assertThat(validPdf.mimeType()).isEqualTo("application/pdf");
		assertThat(validPdf.width()).isNull();
		assertThat(validPdf.height()).isNull();
	}

	@Test
	void rejectsUnsupportedEmptyOversizedMaliciousAndMismatchedFiles() throws Exception {
		// Empty file
		assertThatThrownBy(() -> validator.validate(
						new MockMultipartFile("file", "empty.png", "image/png", new byte[0]),
						MediaPurpose.IMAGE))
				.isInstanceOf(BadRequestException.class);

		// Unsupported extension (SVG)
		assertThatThrownBy(() -> validator.validate(
						new MockMultipartFile("file", "xss.svg", "image/svg+xml", "<svg/>".getBytes()),
						MediaPurpose.IMAGE))
				.isInstanceOf(BadRequestException.class);

		// Malicious path traversal filename
		byte[] png = createImageBytes("png", 4, 4);
		assertThatThrownBy(() -> validator.validate(
						new MockMultipartFile("file", "../../evil.png", "image/png", png),
						MediaPurpose.IMAGE))
				.isInstanceOf(BadRequestException.class);

		// MIME mismatch
		assertThatThrownBy(() -> validator.validate(
						new MockMultipartFile("file", "photo.png", "text/html", png),
						MediaPurpose.IMAGE))
				.isInstanceOf(BadRequestException.class);

		// Magic bytes mismatch (EXE disguised as PNG)
		assertThatThrownBy(() -> validator.validate(
						new MockMultipartFile("file", "malware.png", "image/png", "MZ\u0090\u0000".getBytes()),
						MediaPurpose.IMAGE))
				.isInstanceOf(BadRequestException.class);

		// PDF uploaded with IMAGE purpose rejected
		byte[] pdf = "%PDF-1.7\n".getBytes(StandardCharsets.US_ASCII);
		assertThatThrownBy(() -> validator.validate(
						new MockMultipartFile("file", "doc.pdf", "application/pdf", pdf),
						MediaPurpose.IMAGE))
				.isInstanceOf(BadRequestException.class);

		// Oversized file rejected
		MediaFileValidator tinyValidator =
				new MediaFileValidator(new MediaProperties(10, 10));
		assertThatThrownBy(() -> tinyValidator.validate(
						new MockMultipartFile("file", "big.png", "image/png", png),
						MediaPurpose.IMAGE))
				.isInstanceOf(BadRequestException.class);
	}

	private byte[] createImageBytes(String format, int width, int height) throws IOException {
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageIO.write(image, format, out);
		return out.toByteArray();
	}

	private byte[] createMinimalLosslessWebp() {
		// Minimal valid RIFF/WEBP VP8L 1x1 header (30 bytes)
		return new byte[] {
				'R', 'I', 'F', 'F', 22, 0, 0, 0,
				'W', 'E', 'B', 'P',
				'V', 'P', '8', 'L', 10, 0, 0, 0,
				0x2F, 0x00, 0x00, 0x00, 0x00,
				0x00, 0x00, 0x00, 0x00, 0x00
		};
	}
}
