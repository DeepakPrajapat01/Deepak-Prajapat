package com.portfolio.social.service;

import com.portfolio.shared.exception.BadRequestException;
import com.portfolio.shared.exception.ResourceNotFoundException;
import com.portfolio.social.api.AdminSocialLinkResponse;
import com.portfolio.social.api.PublicSocialLinkResponse;
import com.portfolio.social.api.UpsertSocialLinkRequest;
import com.portfolio.social.domain.SocialLink;
import com.portfolio.social.domain.SocialLinkRepository;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application service for managing and reading portfolio social links.
 */
@Service
public class SocialLinkService {

	private static final Logger log = LoggerFactory.getLogger(SocialLinkService.class);

	private final SocialLinkRepository socialLinkRepository;

	public SocialLinkService(SocialLinkRepository socialLinkRepository) {
		this.socialLinkRepository = socialLinkRepository;
	}

	@Transactional(readOnly = true)
	public List<AdminSocialLinkResponse> getAdminSocialLinks() {
		return socialLinkRepository
				.findAllByOrderByDisplayOrderAscPlatformAscLabelAsc()
				.stream()
				.map(this::toAdminResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public AdminSocialLinkResponse getAdminSocialLink(UUID id) {
		SocialLink link = findSocialLinkOrThrow(id);
		return toAdminResponse(link);
	}

	@Transactional
	public AdminSocialLinkResponse createSocialLink(UpsertSocialLinkRequest request) {
		validateUrl(request.url());

		SocialLink link = new SocialLink(
				UUID.randomUUID(),
				request.platform(),
				request.label(),
				request.url(),
				request.displayOrder(),
				request.visible());

		SocialLink saved = socialLinkRepository.saveAndFlush(link);
		log.info("Created social link id={} platform={}", saved.getId(), saved.getPlatform());
		return toAdminResponse(saved);
	}

	@Transactional
	public AdminSocialLinkResponse updateSocialLink(UUID id, UpsertSocialLinkRequest request) {
		validateUrl(request.url());
		SocialLink link = findSocialLinkOrThrow(id);

		link.updateDetails(
				request.platform(),
				request.label(),
				request.url(),
				request.displayOrder(),
				request.visible());

		SocialLink saved = socialLinkRepository.saveAndFlush(link);
		log.info("Updated social link id={} platform={}", saved.getId(), saved.getPlatform());
		return toAdminResponse(saved);
	}

	@Transactional
	public void deleteSocialLink(UUID id) {
		SocialLink link = findSocialLinkOrThrow(id);
		socialLinkRepository.delete(link);
		socialLinkRepository.flush();
		log.info("Deleted social link id={}", id);
	}

	@Transactional(readOnly = true)
	public List<PublicSocialLinkResponse> getPublicSocialLinks() {
		return socialLinkRepository
				.findAllByVisibleTrueOrderByDisplayOrderAscPlatformAscLabelAsc()
				.stream()
				.map(this::toPublicResponse)
				.toList();
	}

	private void validateUrl(String rawUrl) {
		try {
			URI uri = new URI(rawUrl);
			String scheme = uri.getScheme();
			if (scheme == null) {
				throw new BadRequestException("URL must use http or https");
			}
			String normalizedScheme = scheme.toLowerCase(Locale.ROOT);
			if (!"http".equals(normalizedScheme) && !"https".equals(normalizedScheme)) {
				throw new BadRequestException("URL must use http or https");
			}
			if (uri.getHost() == null || uri.getHost().isBlank()) {
				throw new BadRequestException("URL must include a valid host");
			}
		} catch (URISyntaxException ex) {
			throw new BadRequestException("URL is malformed");
		}
	}

	private SocialLink findSocialLinkOrThrow(UUID id) {
		return socialLinkRepository
				.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Social link not found"));
	}

	private AdminSocialLinkResponse toAdminResponse(SocialLink link) {
		return new AdminSocialLinkResponse(
				link.getId(),
				link.getPlatform(),
				link.getLabel(),
				link.getUrl(),
				link.getDisplayOrder(),
				link.isVisible(),
				link.getCreatedAt(),
				link.getUpdatedAt());
	}

	private PublicSocialLinkResponse toPublicResponse(SocialLink link) {
		return new PublicSocialLinkResponse(
				link.getPlatform(),
				link.getLabel(),
				link.getUrl(),
				link.getDisplayOrder());
	}
}
