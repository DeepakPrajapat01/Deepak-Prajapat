package com.portfolio.media.storage;

import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

/**
 * AWS SDK v2 S3 implementation compatible with MinIO and S3-compatible object stores.
 */
@Service
public class S3ObjectStorageService implements ObjectStorageService {

	private static final Logger log = LoggerFactory.getLogger(S3ObjectStorageService.class);

	private final S3StorageProperties properties;
	private final S3Client s3Client;

	public S3ObjectStorageService(S3StorageProperties properties) {
		this.properties = properties;
		this.s3Client = buildClient(properties);
	}

	@Override
	public void putObject(String storageKey, byte[] content, String mimeType) {
		try {
			PutObjectRequest request = PutObjectRequest.builder()
					.bucket(properties.bucket())
					.key(storageKey)
					.contentType(mimeType)
					.contentLength((long) content.length)
					.build();
			s3Client.putObject(request, RequestBody.fromBytes(content));
		} catch (RuntimeException ex) {
			log.error("Failed to upload object key={}", storageKey, ex);
			throw new StorageException("Unable to store media object");
		}
	}

	@Override
	public byte[] getObject(String storageKey) {
		try {
			GetObjectRequest request = GetObjectRequest.builder()
					.bucket(properties.bucket())
					.key(storageKey)
					.build();
			ResponseBytes<GetObjectResponse> response = s3Client.getObjectAsBytes(request);
			return response.asByteArray();
		} catch (NoSuchKeyException ex) {
			throw new StorageException("Media object could not be found in storage");
		} catch (RuntimeException ex) {
			log.error("Failed to retrieve object key={}", storageKey, ex);
			throw new StorageException("Unable to retrieve media object");
		}
	}

	@Override
	public void deleteObject(String storageKey) {
		try {
			DeleteObjectRequest request = DeleteObjectRequest.builder()
					.bucket(properties.bucket())
					.key(storageKey)
					.build();
			s3Client.deleteObject(request);
		} catch (RuntimeException ex) {
			log.error("Failed to delete object key={}", storageKey, ex);
			throw new StorageException("Unable to delete media object from storage");
		}
	}

	@Override
	public boolean exists(String storageKey) {
		try {
			HeadObjectRequest request = HeadObjectRequest.builder()
					.bucket(properties.bucket())
					.key(storageKey)
					.build();
			s3Client.headObject(request);
			return true;
		} catch (NoSuchKeyException ex) {
			return false;
		} catch (S3Exception ex) {
			if (ex.statusCode() == 404) {
				return false;
			}
			log.error("Failed to check object existence key={}", storageKey, ex);
			throw new StorageException("Unable to verify media object in storage");
		} catch (RuntimeException ex) {
			log.error("Failed to check object existence key={}", storageKey, ex);
			throw new StorageException("Unable to verify media object in storage");
		}
	}

	@Override
	public String buildPublicUrl(String storageKey) {
		String baseUrl = properties.publicBaseUrl();
		if (baseUrl == null || baseUrl.isBlank()) {
			return null;
		}
		String trimmedBase = baseUrl.endsWith("/")
				? baseUrl.substring(0, baseUrl.length() - 1)
				: baseUrl;
		return trimmedBase + "/" + storageKey;
	}

	private static S3Client buildClient(S3StorageProperties properties) {
		String region = (properties.region() != null && !properties.region().isBlank())
				? properties.region()
				: "us-east-1";
		String accessKey = properties.accessKey() != null ? properties.accessKey() : "";
		String secretKey = properties.secretKey() != null ? properties.secretKey() : "";

		S3ClientBuilder builder = S3Client.builder()
				.region(Region.of(region))
				.credentialsProvider(StaticCredentialsProvider.create(
						AwsBasicCredentials.create(accessKey, secretKey)))
				.serviceConfiguration(S3Configuration.builder()
						.pathStyleAccessEnabled(properties.pathStyleAccess())
						.build());

		if (properties.endpoint() != null && !properties.endpoint().isBlank()) {
			builder.endpointOverride(URI.create(properties.endpoint()));
		}

		return builder.build();
	}
}
