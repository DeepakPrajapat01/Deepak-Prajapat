package com.portfolio.inquiries.service;

import com.portfolio.identity.domain.AdminUser;
import com.portfolio.identity.domain.AdminUserRepository;
import com.portfolio.identity.service.AdminUserDetails;
import com.portfolio.inquiries.api.AdminInquiryDetailResponse;
import com.portfolio.inquiries.api.AdminInquirySummaryResponse;
import com.portfolio.inquiries.api.CreateInquiryNoteRequest;
import com.portfolio.inquiries.api.CreateInquiryRequest;
import com.portfolio.inquiries.api.InquiryNoteResponse;
import com.portfolio.inquiries.api.PublicInquiryResponse;
import com.portfolio.inquiries.api.UpdateInquiryRequest;
import com.portfolio.inquiries.domain.Inquiry;
import com.portfolio.inquiries.domain.InquiryNote;
import com.portfolio.inquiries.domain.InquiryNoteRepository;
import com.portfolio.inquiries.domain.InquiryPriority;
import com.portfolio.inquiries.domain.InquiryRepository;
import com.portfolio.inquiries.domain.InquiryStatus;
import com.portfolio.inquiries.domain.InquiryType;
import com.portfolio.shared.api.PageResponse;
import com.portfolio.shared.exception.BadRequestException;
import com.portfolio.shared.exception.ResourceNotFoundException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application service for public inquiry submission and private administrative inquiry triage.
 */
@Service
public class InquiryService {

	private static final Logger log = LoggerFactory.getLogger(InquiryService.class);
	private static final int MAX_PAGE_SIZE = 100;

	private final InquiryRepository inquiryRepository;
	private final InquiryNoteRepository noteRepository;
	private final AdminUserRepository adminUserRepository;
	private final InquiryRateLimiter rateLimiter;

	public InquiryService(
			InquiryRepository inquiryRepository,
			InquiryNoteRepository noteRepository,
			AdminUserRepository adminUserRepository,
			InquiryRateLimiter rateLimiter) {
		this.inquiryRepository = inquiryRepository;
		this.noteRepository = noteRepository;
		this.adminUserRepository = adminUserRepository;
		this.rateLimiter = rateLimiter;
	}

	@Transactional
	public PublicInquiryResponse submitInquiry(CreateInquiryRequest request, String clientIp) {
		rateLimiter.checkAndRecordSubmission(clientIp);

		Inquiry inquiry = new Inquiry(
				UUID.randomUUID(),
				request.name(),
				request.email(),
				request.company(),
				request.inquiryType(),
				request.subject(),
				request.message());

		Inquiry saved = inquiryRepository.saveAndFlush(inquiry);
		// Log only non-PII operational metadata.
		log.info("Submitted inquiry id={} type={}", saved.getId(), saved.getInquiryType());
		return new PublicInquiryResponse("Your inquiry has been received.", saved.getSubmittedAt());
	}

	@Transactional(readOnly = true)
	public PageResponse<AdminInquirySummaryResponse> getAdminInquiries(
			int page,
			int size,
			InquiryStatus status,
			InquiryType inquiryType,
			InquiryPriority priority,
			String search) {
		Pageable pageable = PageRequest.of(
				Math.max(0, page),
				Math.min(Math.max(1, size), MAX_PAGE_SIZE),
				Sort.by(Sort.Order.desc("submittedAt"), Sort.Order.asc("id")));
		String searchPattern = (search == null || search.isBlank())
				? null
				: "%" + search.trim().toLowerCase(Locale.ROOT) + "%";

		Page<Inquiry> result = inquiryRepository.searchInquiries(
				status, inquiryType, priority, searchPattern, pageable);
		return PageResponse.from(result.map(this::toSummaryResponse));
	}

	@Transactional(readOnly = true)
	public AdminInquiryDetailResponse getAdminInquiry(UUID id) {
		Inquiry inquiry = findOrThrow(id);
		List<InquiryNoteResponse> notes = noteRepository
				.findAllByInquiryIdOrderByCreatedAtAsc(id)
				.stream()
				.map(this::toNoteResponse)
				.toList();
		return toDetailResponse(inquiry, notes);
	}

	@Transactional
	public AdminInquiryDetailResponse updateInquiry(UUID id, UpdateInquiryRequest request) {
		if (request.status() == null && request.priority() == null) {
			throw new BadRequestException("At least one of status or priority must be provided");
		}
		Inquiry inquiry = findOrThrow(id);

		if (request.status() != null) {
			if (!inquiry.getStatus().canTransitionTo(request.status())) {
				throw new BadRequestException(
						"Invalid inquiry status transition from "
								+ inquiry.getStatus()
								+ " to "
								+ request.status());
			}
			inquiry.updateStatus(request.status());
		}

		if (request.priority() != null) {
			inquiry.updatePriority(request.priority());
		}

		Inquiry saved = inquiryRepository.saveAndFlush(inquiry);
		log.info("Updated inquiry id={} status={} priority={}", saved.getId(), saved.getStatus(), saved.getPriority());

		List<InquiryNoteResponse> notes = noteRepository
				.findAllByInquiryIdOrderByCreatedAtAsc(id)
				.stream()
				.map(this::toNoteResponse)
				.toList();
		return toDetailResponse(saved, notes);
	}

	@Transactional
	public InquiryNoteResponse addNote(
			UUID inquiryId, CreateInquiryNoteRequest request, Authentication authentication) {
		findOrThrow(inquiryId);
		UUID adminUserId = resolveAdminUserId(authentication);

		InquiryNote note = new InquiryNote(
				UUID.randomUUID(), inquiryId, adminUserId, request.note());
		InquiryNote saved = noteRepository.saveAndFlush(note);
		log.info("Added private note id={} to inquiry id={}", saved.getId(), inquiryId);
		return toNoteResponse(saved);
	}

	private UUID resolveAdminUserId(Authentication authentication) {
		if (authentication == null) {
			return null;
		}
		Object principal = authentication.getPrincipal();
		if (principal instanceof AdminUserDetails details) {
			return details.getId();
		}
		return adminUserRepository
				.findByEmailIgnoreCase(authentication.getName())
				.map(AdminUser::getId)
				.orElse(null);
	}

	private Inquiry findOrThrow(UUID id) {
		return inquiryRepository
				.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Inquiry not found"));
	}

	private AdminInquirySummaryResponse toSummaryResponse(Inquiry inquiry) {
		return new AdminInquirySummaryResponse(
				inquiry.getId(),
				inquiry.getName(),
				inquiry.getEmail(),
				inquiry.getCompany(),
				inquiry.getInquiryType(),
				inquiry.getSubject(),
				inquiry.getStatus(),
				inquiry.getPriority(),
				inquiry.getSubmittedAt(),
				inquiry.getUpdatedAt());
	}

	private AdminInquiryDetailResponse toDetailResponse(
			Inquiry inquiry, List<InquiryNoteResponse> notes) {
		return new AdminInquiryDetailResponse(
				inquiry.getId(),
				inquiry.getName(),
				inquiry.getEmail(),
				inquiry.getCompany(),
				inquiry.getInquiryType(),
				inquiry.getSubject(),
				inquiry.getMessage(),
				inquiry.getStatus(),
				inquiry.getPriority(),
				notes,
				inquiry.getSubmittedAt(),
				inquiry.getUpdatedAt());
	}

	private InquiryNoteResponse toNoteResponse(InquiryNote note) {
		return new InquiryNoteResponse(
				note.getId(),
				note.getInquiryId(),
				note.getAdminUserId(),
				note.getNote(),
				note.getCreatedAt());
	}
}
