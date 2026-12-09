package com.portfolio.education.service;

import com.portfolio.education.api.AdminEducationResponse;
import com.portfolio.education.api.PublicEducationResponse;
import com.portfolio.education.api.UpsertEducationRequest;
import com.portfolio.education.domain.Education;
import com.portfolio.education.domain.EducationRepository;
import com.portfolio.shared.exception.BadRequestException;
import com.portfolio.shared.exception.ResourceNotFoundException;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application service for managing and reading portfolio education records.
 */
@Service
public class EducationService {

	private static final Logger log = LoggerFactory.getLogger(EducationService.class);

	private final EducationRepository educationRepository;

	public EducationService(EducationRepository educationRepository) {
		this.educationRepository = educationRepository;
	}

	@Transactional(readOnly = true)
	public List<AdminEducationResponse> getAdminEducationList() {
		return educationRepository
				.findAllByOrderByDisplayOrderAscStartDateDescInstitutionAsc()
				.stream()
				.map(this::toAdminResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public AdminEducationResponse getAdminEducation(UUID id) {
		Education education = findEducationOrThrow(id);
		return toAdminResponse(education);
	}

	@Transactional
	public AdminEducationResponse createEducation(UpsertEducationRequest request) {
		validateDateRange(request);

		Education education = new Education(
				UUID.randomUUID(),
				request.institution(),
				request.qualification(),
				request.fieldOfStudy(),
				request.startDate(),
				request.endDate(),
				request.description(),
				request.displayOrder(),
				request.visible());

		Education saved = educationRepository.saveAndFlush(education);
		log.info("Created education record id={} institution={}", saved.getId(), saved.getInstitution());
		return toAdminResponse(saved);
	}

	@Transactional
	public AdminEducationResponse updateEducation(UUID id, UpsertEducationRequest request) {
		validateDateRange(request);
		Education education = findEducationOrThrow(id);

		education.updateDetails(
				request.institution(),
				request.qualification(),
				request.fieldOfStudy(),
				request.startDate(),
				request.endDate(),
				request.description(),
				request.displayOrder(),
				request.visible());

		Education saved = educationRepository.saveAndFlush(education);
		log.info("Updated education record id={} institution={}", saved.getId(), saved.getInstitution());
		return toAdminResponse(saved);
	}

	@Transactional
	public void deleteEducation(UUID id) {
		Education education = findEducationOrThrow(id);
		educationRepository.delete(education);
		educationRepository.flush();
		log.info("Deleted education record id={}", id);
	}

	@Transactional(readOnly = true)
	public List<PublicEducationResponse> getPublicEducationList() {
		return educationRepository
				.findAllByVisibleTrueOrderByDisplayOrderAscStartDateDescInstitutionAsc()
				.stream()
				.map(this::toPublicResponse)
				.toList();
	}

	private void validateDateRange(UpsertEducationRequest request) {
		if (request.endDate() != null && request.endDate().isBefore(request.startDate())) {
			throw new BadRequestException("End date must not be before start date");
		}
	}

	private Education findEducationOrThrow(UUID id) {
		return educationRepository
				.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Education record not found"));
	}

	private AdminEducationResponse toAdminResponse(Education education) {
		return new AdminEducationResponse(
				education.getId(),
				education.getInstitution(),
				education.getQualification(),
				education.getFieldOfStudy(),
				education.getStartDate(),
				education.getEndDate(),
				education.getDescription(),
				education.getDisplayOrder(),
				education.isVisible(),
				education.getCreatedAt(),
				education.getUpdatedAt());
	}

	private PublicEducationResponse toPublicResponse(Education education) {
		return new PublicEducationResponse(
				education.getInstitution(),
				education.getQualification(),
				education.getFieldOfStudy(),
				education.getStartDate(),
				education.getEndDate(),
				education.getDescription(),
				education.getDisplayOrder());
	}
}
