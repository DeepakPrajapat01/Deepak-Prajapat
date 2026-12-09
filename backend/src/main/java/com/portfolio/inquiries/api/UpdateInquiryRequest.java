package com.portfolio.inquiries.api;

import com.portfolio.inquiries.domain.InquiryPriority;
import com.portfolio.inquiries.domain.InquiryStatus;

/**
 * Administrative request DTO for updating an inquiry's status and/or priority.
 */
public record UpdateInquiryRequest(
		InquiryStatus status,
		InquiryPriority priority) {
}
