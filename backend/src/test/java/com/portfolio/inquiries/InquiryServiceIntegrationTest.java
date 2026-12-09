package com.portfolio.inquiries;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.portfolio.inquiries.api.AdminInquiryDetailResponse;
import com.portfolio.inquiries.api.AdminInquirySummaryResponse;
import com.portfolio.inquiries.api.CreateInquiryNoteRequest;
import com.portfolio.inquiries.api.CreateInquiryRequest;
import com.portfolio.inquiries.api.InquiryNoteResponse;
import com.portfolio.inquiries.api.PublicInquiryResponse;
import com.portfolio.inquiries.api.UpdateInquiryRequest;
import com.portfolio.inquiries.domain.InquiryNoteRepository;
import com.portfolio.inquiries.domain.InquiryPriority;
import com.portfolio.inquiries.domain.InquiryRepository;
import com.portfolio.inquiries.domain.InquiryStatus;
import com.portfolio.inquiries.domain.InquiryType;
import com.portfolio.inquiries.service.InquiryService;
import com.portfolio.shared.api.PageResponse;
import com.portfolio.shared.exception.BadRequestException;
import com.portfolio.shared.exception.ResourceNotFoundException;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

@SpringBootTest
class InquiryServiceIntegrationTest {

	@Autowired
	private InquiryService inquiryService;

	@Autowired
	private InquiryRepository inquiryRepository;

	@Autowired
	private InquiryNoteRepository noteRepository;

	@BeforeEach
	@AfterEach
	void cleanInquiries() {
		noteRepository.deleteAll();
		inquiryRepository.deleteAll();
	}

	@Test
	void submitsNormalizesEmailAssignsNewStatusAndManagesTriageAndNotes() {
		CreateInquiryRequest request = new CreateInquiryRequest(
				"Jane Doe",
				"  Jane.Doe@Example.COM ",
				"Acme Corp",
				InquiryType.FREELANCE,
				"Architecture Review",
				"Looking for a 4-week backend architecture engagement.");

		PublicInquiryResponse submitted = inquiryService.submitInquiry(request, "198.51.100.1");
		assertThat(submitted.message()).isNotBlank();
		assertThat(submitted.submittedAt()).isNotNull();

		PageResponse<AdminInquirySummaryResponse> page = inquiryService.getAdminInquiries(
				0, 20, InquiryStatus.NEW, InquiryType.FREELANCE, null, "jane.doe");
		assertThat(page.totalElements()).isEqualTo(1);
		AdminInquirySummaryResponse summary = page.content().getFirst();
		assertThat(summary.email()).isEqualTo("jane.doe@example.com");
		assertThat(summary.status()).isEqualTo(InquiryStatus.NEW);
		assertThat(summary.priority()).isEqualTo(InquiryPriority.NORMAL);

		AdminInquiryDetailResponse updated = inquiryService.updateInquiry(
				summary.id(),
				new UpdateInquiryRequest(InquiryStatus.CONTACTED, InquiryPriority.HIGH));
		assertThat(updated.status()).isEqualTo(InquiryStatus.CONTACTED);
		assertThat(updated.priority()).isEqualTo(InquiryPriority.HIGH);

		InquiryNoteResponse note = inquiryService.addNote(
				summary.id(),
				new CreateInquiryNoteRequest("Sent initial availability and rate card."),
				new UsernamePasswordAuthenticationToken("owner@example.com", null));
		assertThat(note.id()).isNotNull();
		assertThat(note.inquiryId()).isEqualTo(summary.id());
		assertThat(note.note()).isEqualTo("Sent initial availability and rate card.");

		AdminInquiryDetailResponse detail = inquiryService.getAdminInquiry(summary.id());
		assertThat(detail.notes()).hasSize(1);
		assertThat(detail.notes().getFirst().note()).isEqualTo("Sent initial availability and rate card.");
	}

	@Test
	void validatesStatusTransitionsAndMissingInquiries() {
		inquiryService.submitInquiry(
				new CreateInquiryRequest(
						"John Smith",
						"john@example.com",
						null,
						InquiryType.FULL_TIME,
						"Staff Engineer Role",
						"Interested in discussing a staff backend position."),
				"198.51.100.2");

		UUID id = inquiryService.getAdminInquiries(0, 10, null, null, null, null)
				.content().getFirst().id();

		inquiryService.updateInquiry(id, new UpdateInquiryRequest(InquiryStatus.CONVERTED, null));

		// Cannot transition from CONVERTED directly back to NEW
		assertThatThrownBy(() -> inquiryService.updateInquiry(
						id, new UpdateInquiryRequest(InquiryStatus.NEW, null)))
				.isInstanceOf(BadRequestException.class);

		// Empty update rejected
		assertThatThrownBy(() -> inquiryService.updateInquiry(id, new UpdateInquiryRequest(null, null)))
				.isInstanceOf(BadRequestException.class);

		UUID missingId = UUID.randomUUID();
		assertThatThrownBy(() -> inquiryService.getAdminInquiry(missingId))
				.isInstanceOf(ResourceNotFoundException.class);
	}
}
