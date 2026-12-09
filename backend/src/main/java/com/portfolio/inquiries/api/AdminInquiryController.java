package com.portfolio.inquiries.api;

import com.portfolio.inquiries.domain.InquiryPriority;
import com.portfolio.inquiries.domain.InquiryStatus;
import com.portfolio.inquiries.domain.InquiryType;
import com.portfolio.inquiries.service.InquiryService;
import com.portfolio.shared.api.ApiConstants;
import com.portfolio.shared.api.PageResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Protected administrative endpoints for managing submitted inquiries and private notes.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/admin/inquiries")
public class AdminInquiryController {

	private final InquiryService inquiryService;

	public AdminInquiryController(InquiryService inquiryService) {
		this.inquiryService = inquiryService;
	}

	@GetMapping
	public ResponseEntity<PageResponse<AdminInquirySummaryResponse>> listInquiries(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) InquiryStatus status,
			@RequestParam(required = false) InquiryType inquiryType,
			@RequestParam(required = false) InquiryPriority priority,
			@RequestParam(required = false) String search) {
		return ResponseEntity.ok(
				inquiryService.getAdminInquiries(page, size, status, inquiryType, priority, search));
	}

	@GetMapping("/{id}")
	public ResponseEntity<AdminInquiryDetailResponse> getInquiry(@PathVariable UUID id) {
		return ResponseEntity.ok(inquiryService.getAdminInquiry(id));
	}

	@PatchMapping("/{id}")
	public ResponseEntity<AdminInquiryDetailResponse> updateInquiry(
			@PathVariable UUID id,
			@Valid @RequestBody UpdateInquiryRequest request) {
		return ResponseEntity.ok(inquiryService.updateInquiry(id, request));
	}

	@PostMapping("/{id}/notes")
	public ResponseEntity<InquiryNoteResponse> addNote(
			@PathVariable UUID id,
			@Valid @RequestBody CreateInquiryNoteRequest request,
			Authentication authentication) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(inquiryService.addNote(id, request, authentication));
	}
}
