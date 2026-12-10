package com.portfolio.media.service;

import com.portfolio.media.domain.MediaPurpose;
import com.portfolio.media.storage.MediaProperties;
import com.portfolio.shared.exception.BadRequestException;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * Server-side validator for uploaded media files.
 * Verifies extension, preliminary MIME type, file size, magic bytes, and image dimensions.
 */
@Component
public class MediaFileValidator {

	private static final Map<String, String> EXTENSION_TO_MIME = Map.of(
			"jpg", "image/jpeg",
			"jpeg", "image/jpeg",
			"png", "image/png",
			"webp", "image/webp",
			"ico", "image/x-icon",
			"pdf", "application/pdf");

	private final MediaProperties mediaProperties;

	public MediaFileValidator(MediaProperties mediaProperties) {
		this.mediaProperties = mediaProperties;
	}

	public ValidatedMediaFile validate(MultipartFile file, MediaPurpose purpose) {
		if (file == null || file.isEmpty()) {
			throw new BadRequestException("A non-empty file is required");
		}

		String safeFilename = sanitizeFilename(file.getOriginalFilename());
		String extension = extractExtension(safeFilename);
		String expectedMime = EXTENSION_TO_MIME.get(extension);
		if (expectedMime == null) {
			throw new BadRequestException("Unsupported file extension");
		}

		MediaPurpose effectivePurpose = purpose != null ? purpose : MediaPurpose.IMAGE;
		validatePurposeCompatibility(effectivePurpose, expectedMime);
		validateFileSize(file.getSize(), effectivePurpose);
		validateDeclaredContentType(file.getContentType(), expectedMime);

		byte[] bytes;
		try {
			bytes = file.getBytes();
		} catch (IOException ex) {
			throw new BadRequestException("Unable to read uploaded file");
		}

		if (bytes.length == 0) {
			throw new BadRequestException("A non-empty file is required");
		}

		verifyMagicBytes(bytes, expectedMime);

		Integer width = null;
		Integer height = null;
		if (expectedMime.startsWith("image/")) {
			Dimensions dims = extractImageDimensions(bytes, expectedMime);
			width = dims.width();
			height = dims.height();
		}

		return new ValidatedMediaFile(
				safeFilename,
				extension,
				expectedMime,
				bytes,
				bytes.length,
				width,
				height);
	}

	private String sanitizeFilename(String originalFilename) {
		if (originalFilename == null || originalFilename.isBlank()) {
			throw new BadRequestException("Original filename is required");
		}
		if (originalFilename.indexOf('\0') >= 0
				|| originalFilename.contains("..")
				|| originalFilename.contains("/")
				|| originalFilename.contains("\\")) {
			throw new BadRequestException("Filename contains disallowed path characters");
		}
		String cleaned = originalFilename.replaceAll("[\\u0000-\\u001F\\u007F]", "").trim();
		if (cleaned.isEmpty() || cleaned.length() > 255) {
			throw new BadRequestException("Filename is invalid or exceeds 255 characters");
		}
		return cleaned;
	}

	private String extractExtension(String filename) {
		int lastDot = filename.lastIndexOf('.');
		if (lastDot <= 0 || lastDot == filename.length() - 1) {
			throw new BadRequestException("File must include a valid extension");
		}
		return filename.substring(lastDot + 1).toLowerCase(Locale.ROOT);
	}

	private void validatePurposeCompatibility(MediaPurpose purpose, String mimeType) {
		if (purpose == MediaPurpose.IMAGE && !mimeType.startsWith("image/")) {
			throw new BadRequestException("Only JPEG, PNG, and WebP files are allowed for image uploads");
		}
		if (purpose == MediaPurpose.DOCUMENT && !"application/pdf".equals(mimeType)) {
			throw new BadRequestException("Only PDF files are allowed for document uploads");
		}
	}

	private void validateFileSize(long sizeBytes, MediaPurpose purpose) {
		long maxAllowed = purpose == MediaPurpose.DOCUMENT
				? mediaProperties.maxDocumentSizeBytes()
				: mediaProperties.maxImageSizeBytes();
		if (sizeBytes > maxAllowed) {
			throw new BadRequestException("File exceeds maximum allowed size of " + maxAllowed + " bytes");
		}
	}

	private void validateDeclaredContentType(String declaredContentType, String expectedMime) {
		if (declaredContentType == null || declaredContentType.isBlank()) {
			return;
		}
		String normalized = declaredContentType.split(";")[0].trim().toLowerCase(Locale.ROOT);
		if ("application/octet-stream".equals(normalized)) {
			return;
		}
		if ("image/jpg".equals(normalized)) {
			normalized = "image/jpeg";
		} else if ("image/vnd.microsoft.icon".equals(normalized)) {
			normalized = "image/x-icon";
		}
		if (!expectedMime.equals(normalized)) {
			throw new BadRequestException("Declared Content-Type does not match file type");
		}
	}

	private void verifyMagicBytes(byte[] bytes, String expectedMime) {
		boolean matches = switch (expectedMime) {
			case "image/jpeg" -> bytes.length >= 3
					&& (bytes[0] & 0xFF) == 0xFF
					&& (bytes[1] & 0xFF) == 0xD8
					&& (bytes[2] & 0xFF) == 0xFF;
			case "image/png" -> bytes.length >= 8
					&& (bytes[0] & 0xFF) == 0x89
					&& bytes[1] == 0x50
					&& bytes[2] == 0x4E
					&& bytes[3] == 0x47
					&& bytes[4] == 0x0D
					&& bytes[5] == 0x0A
					&& bytes[6] == 0x1A
					&& bytes[7] == 0x0A;
			case "image/webp" -> bytes.length >= 12
					&& bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
					&& bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
			case "image/x-icon" -> bytes.length >= 22
					&& bytes[0] == 0x00 && bytes[1] == 0x00
					&& bytes[2] == 0x01 && bytes[3] == 0x00
					&& (((bytes[4] & 0xFF) | ((bytes[5] & 0xFF) << 8)) >= 1);
			case "application/pdf" -> bytes.length >= 5
					&& bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F'
					&& bytes[4] == '-';
			default -> false;
		};
		if (!matches) {
			throw new BadRequestException("File signature does not match declared file type");
		}
	}

	private Dimensions extractImageDimensions(byte[] bytes, String mimeType) {
		if ("image/webp".equals(mimeType)) {
			return extractWebpDimensions(bytes);
		}
		if ("image/x-icon".equals(mimeType)) {
			return extractIcoDimensions(bytes);
		}
		try {
			BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
			if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) {
				throw new BadRequestException("Uploaded image could not be decoded");
			}
			return new Dimensions(image.getWidth(), image.getHeight());
		} catch (IOException ex) {
			throw new BadRequestException("Uploaded image could not be decoded");
		}
	}

	private Dimensions extractWebpDimensions(byte[] bytes) {
		if (bytes.length < 30) {
			throw new BadRequestException("Uploaded WebP image is malformed");
		}
		String chunk = new String(bytes, 12, 4);
		if ("VP8X".equals(chunk)) {
			int width = 1 + ((bytes[24] & 0xFF) | ((bytes[25] & 0xFF) << 8) | ((bytes[26] & 0xFF) << 16));
			int height = 1 + ((bytes[27] & 0xFF) | ((bytes[28] & 0xFF) << 8) | ((bytes[29] & 0xFF) << 16));
			return new Dimensions(width, height);
		}
		if ("VP8 ".equals(chunk)) {
			int width = ((bytes[26] & 0xFF) | ((bytes[27] & 0xFF) << 8)) & 0x3FFF;
			int height = ((bytes[28] & 0xFF) | ((bytes[29] & 0xFF) << 8)) & 0x3FFF;
			if (width > 0 && height > 0) {
				return new Dimensions(width, height);
			}
		}
		if ("VP8L".equals(chunk)) {
			int b0 = bytes[21] & 0xFF;
			int b1 = bytes[22] & 0xFF;
			int b2 = bytes[23] & 0xFF;
			int b3 = bytes[24] & 0xFF;
			int width = 1 + (b0 | ((b1 & 0x3F) << 8));
			int height = 1 + (((b1 & 0xC0) >> 6) | (b2 << 2) | ((b3 & 0x0F) << 10));
			return new Dimensions(width, height);
		}
		throw new BadRequestException("Uploaded WebP image is malformed");
	}

	private Dimensions extractIcoDimensions(byte[] bytes) {
		if (bytes.length < 22) {
			throw new BadRequestException("Uploaded ICO image is malformed");
		}
		int rawWidth = bytes[6] & 0xFF;
		int rawHeight = bytes[7] & 0xFF;
		int width = rawWidth == 0 ? 256 : rawWidth;
		int height = rawHeight == 0 ? 256 : rawHeight;
		return new Dimensions(width, height);
	}

	private record Dimensions(int width, int height) {
	}

	public record ValidatedMediaFile(
			String safeFilename,
			String extension,
			String mimeType,
			byte[] bytes,
			long fileSizeBytes,
			Integer width,
			Integer height) {
	}
}
