package com.portfolio.inquiries.service;

/**
 * Rate limiter contract for public inquiry submissions.
 */
public interface InquiryRateLimiter {

	void checkAndRecordSubmission(String clientKey);
}
