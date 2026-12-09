package com.portfolio.social;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.portfolio.shared.exception.BadRequestException;
import com.portfolio.shared.exception.ResourceNotFoundException;
import com.portfolio.social.api.AdminSocialLinkResponse;
import com.portfolio.social.api.PublicSocialLinkResponse;
import com.portfolio.social.api.UpsertSocialLinkRequest;
import com.portfolio.social.domain.SocialLinkRepository;
import com.portfolio.social.service.SocialLinkService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class SocialLinkServiceIntegrationTest {

	@Autowired
	private SocialLinkService socialLinkService;

	@Autowired
	private SocialLinkRepository socialLinkRepository;

	@BeforeEach
	@AfterEach
	void cleanSocialLinks() {
		socialLinkRepository.deleteAll();
	}

	@Test
	void createsRetrievesUpdatesAndDeletesSocialLink() {
		UpsertSocialLinkRequest createRequest = new UpsertSocialLinkRequest(
				"GitHub",
				"GitHub Profile",
				"https://github.com/alexmercer",
				1,
				true);

		AdminSocialLinkResponse created = socialLinkService.createSocialLink(createRequest);
		assertThat(created.id()).isNotNull();
		assertThat(created.platform()).isEqualTo("GitHub");
		assertThat(created.label()).isEqualTo("GitHub Profile");
		assertThat(created.url()).isEqualTo("https://github.com/alexmercer");
		assertThat(created.displayOrder()).isEqualTo(1);
		assertThat(created.visible()).isTrue();
		assertThat(created.createdAt()).isNotNull();
		assertThat(created.updatedAt()).isNotNull();

		AdminSocialLinkResponse fetched = socialLinkService.getAdminSocialLink(created.id());
		assertThat(fetched.id()).isEqualTo(created.id());

		UpsertSocialLinkRequest updateRequest = new UpsertSocialLinkRequest(
				"GitHub",
				"OSS Repositories",
				"https://github.com/alexmercer?tab=repositories",
				2,
				false);

		AdminSocialLinkResponse updated = socialLinkService.updateSocialLink(created.id(), updateRequest);
		assertThat(updated.id()).isEqualTo(created.id());
		assertThat(updated.label()).isEqualTo("OSS Repositories");
		assertThat(updated.displayOrder()).isEqualTo(2);
		assertThat(updated.visible()).isFalse();

		socialLinkService.deleteSocialLink(created.id());
		assertThat(socialLinkRepository.count()).isZero();
	}

	@Test
	void throwsNotFoundForMissingSocialLink() {
		UUID missingId = UUID.randomUUID();
		UpsertSocialLinkRequest sample = new UpsertSocialLinkRequest(
				"LinkedIn",
				"LinkedIn",
				"https://www.linkedin.com/in/alexmercer",
				0,
				true);

		assertThatThrownBy(() -> socialLinkService.getAdminSocialLink(missingId))
				.isInstanceOf(ResourceNotFoundException.class);
		assertThatThrownBy(() -> socialLinkService.updateSocialLink(missingId, sample))
				.isInstanceOf(ResourceNotFoundException.class);
		assertThatThrownBy(() -> socialLinkService.deleteSocialLink(missingId))
				.isInstanceOf(ResourceNotFoundException.class);
	}

	@Test
	void rejectsUnsafeOrMalformedUrls() {
		assertThatThrownBy(() -> socialLinkService.createSocialLink(
						new UpsertSocialLinkRequest("X", "XSS", "javascript:alert(1)", 0, true)))
				.isInstanceOf(BadRequestException.class);

		assertThatThrownBy(() -> socialLinkService.createSocialLink(
						new UpsertSocialLinkRequest("Data", "Data", "data:text/html,<script>", 0, true)))
				.isInstanceOf(BadRequestException.class);

		assertThatThrownBy(() -> socialLinkService.createSocialLink(
						new UpsertSocialLinkRequest("Bad", "No host", "https:///missing-host", 0, true)))
				.isInstanceOf(BadRequestException.class);
	}

	@Test
	void ordersSocialLinksAndFiltersPublicVisibility() {
		socialLinkService.createSocialLink(
				new UpsertSocialLinkRequest("LinkedIn", "LinkedIn", "https://linkedin.com/in/a", 2, true));
		socialLinkService.createSocialLink(
				new UpsertSocialLinkRequest("GitHub", "GitHub", "https://github.com/a", 1, true));
		socialLinkService.createSocialLink(
				new UpsertSocialLinkRequest("Blog", "Tech Blog", "https://blog.example.com", 1, true));
		socialLinkService.createSocialLink(
				new UpsertSocialLinkRequest("Internal", "Private", "https://internal.example.com", 0, false));

		List<AdminSocialLinkResponse> adminList = socialLinkService.getAdminSocialLinks();
		assertThat(adminList)
				.extracting(AdminSocialLinkResponse::platform)
				.containsExactly("Internal", "Blog", "GitHub", "LinkedIn");

		List<PublicSocialLinkResponse> publicList = socialLinkService.getPublicSocialLinks();
		assertThat(publicList)
				.extracting(PublicSocialLinkResponse::platform)
				.containsExactly("Blog", "GitHub", "LinkedIn");
	}
}
