package com.portfolio.experience.service;

import com.portfolio.experience.api.AdminExperienceResponse;
import com.portfolio.experience.api.PublicExperienceResponse;
import com.portfolio.experience.api.UpsertExperienceRequest;
import com.portfolio.experience.domain.Experience;
import com.portfolio.experience.domain.ExperienceRepository;
import com.portfolio.shared.exception.BadRequestException;
import com.portfolio.shared.exception.ResourceNotFoundException;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application service for managing and reading portfolio experience records.
 */
@Service
public class ExperienceService {

	private static final Logger log = LoggerFactory.getLogger(ExperienceService.class);

	private final ExperienceRepository experienceRepository;

	public ExperienceService(ExperienceRepository experienceRepository) {
		this.experienceRepository = experienceRepository;
	}

	@Transactional(readOnly = true)
	public List<AdminExperienceResponse> getAdminExperienceList() {
		return experienceRepository
				.findAllByOrderByDisplayOrderAscStartDateDescOrganizationAsc()
				.stream()
				.map(this::toAdminResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public AdminExperienceResponse getAdminExperience(UUID id) {
		Experience experience = findExperienceOrThrow(id);
		return toAdminResponse(experience);
	}

	@Transactional
	public AdminExperienceResponse createExperience(UpsertExperienceRequest request) {
		validateDateRange(request);

		Experience experience = new Experience(
				UUID.randomUUID(),
				request.organization(),
				request.role(),
				request.location(),
				request.startDate(),
				request.endDate(),
				request.description(),
				request.displayOrder(),
				request.visible());

		Experience saved = experienceRepository.saveAndFlush(experience);
		log.info("Created experience record id={} organization={}", saved.getId(), saved.getOrganization());
		return toAdminResponse(saved);
	}

	@Transactional
	public AdminExperienceResponse updateExperience(UUID id, UpsertExperienceRequest request) {
		validateDateRange(request);
		Experience experience = findExperienceOrThrow(id);

		experience.updateDetails(
				request.organization(),
				request.role(),
				request.location(),
				request.startDate(),
				request.endDate(),
				request.description(),
				request.displayOrder(),
				request.visible());

		Experience saved = experienceRepository.saveAndFlush(experience);
		log.info("Updated experience record id={} organization={}", saved.getId(), saved.getOrganization());
		return toAdminResponse(saved);
	}

	@Transactional
	public void deleteExperience(UUID id) {
		Experience experience = findExperienceOrThrow(id);
		experienceRepository.delete(experience);
		experienceRepository.flush();
		log.info("Deleted experience record id={}", id);
	}

	@Transactional(readOnly = true)
	public List<PublicExperienceResponse> getPublicExperienceList() {
		return experienceRepository
				.findAllByVisibleTrueOrderByDisplayOrderAscStartDateDescOrganizationAsc()
				.stream()
				.map(this::toPublicResponse)
				.toList();
	}

	private void validateDateRange(UpsertExperienceRequest request) {
		if (request.endDate() != null && request.endDate().isBefore(request.startDate())) {
			throw new BadRequestException("End date must not be before start date");
		}
	}

	private Experience findExperienceOrThrow(UUID id) {
		return experienceRepository
				.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Experience record not found"));
	}

	private AdminExperienceResponse toAdminResponse(Experience experience) {
		return new AdminExperienceResponse(
				experience.getId(),
				experience.getOrganization(),
				experience.getRole(),
				experience.getLocation(),
				experience.getStartDate(),
				experience.getEndDate(),
				experience.getDescription(),
				experience.getDisplayOrder(),
				experience.isVisible(),
				experience.getCreatedAt(),
				experience.getUpdatedAt());
	}

	private PublicExperienceResponse toPublicResponse(Experience experience) {
		return new PublicExperienceResponse(
				experience.getOrganization(),
				experience.getRole(),
				experience.getLocation(),
				experience.getStartDate(),
				experience.getEndDate(),
				experience.getDescription(),
				experience.getDisplayOrder());
	}
}
