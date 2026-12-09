package com.portfolio.inquiries.api;

import com.portfolio.identity.service.ClientIpResolver;
import com.portfolio.inquiries.service.InquiryService;
import com.portfolio.shared.api.ApiConstants;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Publicly accessible endpoint for submitting contact inquiries.
 */
@RestController
@RequestMapping(ApiConstants.API_V1_BASE_PATH + "/public/inquiries")
public class PublicInquiryController {

	private final InquiryService inquiryService;
	private final ClientIpResolver clientIpResolver;

	public PublicInquiryController(
			InquiryService inquiryService,
			ClientIpResolver clientIpResolver) {
		this.inquiryService = inquiryService;
		this.clientIpResolver = clientIpResolver;
	}

	@PostMapping
	public ResponseEntity<PublicInquiryResponse> submitInquiry(
			@Valid @RequestBody CreateInquiryRequest request,
			HttpServletRequest httpRequest) {
		String clientIp = clientIpResolver.resolve(httpRequest);
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(inquiryService.submitInquiry(request, clientIp));
	}
}
