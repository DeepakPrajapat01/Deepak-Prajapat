package com.portfolio.skills.service;

import com.portfolio.shared.exception.ConflictException;
import com.portfolio.shared.exception.ResourceNotFoundException;
import com.portfolio.skills.api.AdminSkillResponse;
import com.portfolio.skills.api.PublicSkillResponse;
import com.portfolio.skills.api.UpsertSkillRequest;
import com.portfolio.skills.domain.Skill;
import com.portfolio.skills.domain.SkillRepository;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application service for managing and reading portfolio skills.
 */
@Service
public class SkillService {

	private static final Logger log = LoggerFactory.getLogger(SkillService.class);

	private final SkillRepository skillRepository;

	public SkillService(SkillRepository skillRepository) {
		this.skillRepository = skillRepository;
	}

	@Transactional(readOnly = true)
	public List<AdminSkillResponse> getAdminSkills() {
		return skillRepository.findAllByOrderByDisplayOrderAscNameAsc().stream()
				.map(this::toAdminResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public AdminSkillResponse getAdminSkill(UUID id) {
		Skill skill = findSkillOrThrow(id);
		return toAdminResponse(skill);
	}

	@Transactional
	public AdminSkillResponse createSkill(UpsertSkillRequest request) {
		if (skillRepository.existsByNameIgnoreCase(request.name())) {
			throw new ConflictException("A skill with this name already exists");
		}

		Skill skill = new Skill(
				UUID.randomUUID(),
				request.name(),
				request.category(),
				request.proficiencyLabel(),
				request.displayOrder(),
				request.visible());

		Skill saved = skillRepository.saveAndFlush(skill);
		log.info("Created skill id={} name={}", saved.getId(), saved.getName());
		return toAdminResponse(saved);
	}

	@Transactional
	public AdminSkillResponse updateSkill(UUID id, UpsertSkillRequest request) {
		Skill skill = findSkillOrThrow(id);

		if (skillRepository.existsByNameIgnoreCaseAndIdNot(request.name(), id)) {
			throw new ConflictException("A skill with this name already exists");
		}

		skill.updateDetails(
				request.name(),
				request.category(),
				request.proficiencyLabel(),
				request.displayOrder(),
				request.visible());

		Skill saved = skillRepository.saveAndFlush(skill);
		log.info("Updated skill id={} name={}", saved.getId(), saved.getName());
		return toAdminResponse(saved);
	}

	@Transactional
	public void deleteSkill(UUID id) {
		Skill skill = findSkillOrThrow(id);
		skillRepository.delete(skill);
		skillRepository.flush();
		log.info("Deleted skill id={}", id);
	}

	@Transactional(readOnly = true)
	public List<PublicSkillResponse> getPublicSkills() {
		return skillRepository.findAllByVisibleTrueOrderByDisplayOrderAscNameAsc().stream()
				.map(this::toPublicResponse)
				.toList();
	}

	private Skill findSkillOrThrow(UUID id) {
		return skillRepository
				.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Skill not found"));
	}

	private AdminSkillResponse toAdminResponse(Skill skill) {
		return new AdminSkillResponse(
				skill.getId(),
				skill.getName(),
				skill.getCategory(),
				skill.getProficiencyLabel(),
				skill.getDisplayOrder(),
				skill.isVisible(),
				skill.getCreatedAt(),
				skill.getUpdatedAt());
	}

	private PublicSkillResponse toPublicResponse(Skill skill) {
		return new PublicSkillResponse(
				skill.getName(),
				skill.getCategory(),
				skill.getProficiencyLabel(),
				skill.getDisplayOrder());
	}
}
