package com.portfolio.inquiries.domain;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Administrative lifecycle states for a submitted inquiry.
 */
public enum InquiryStatus {
	NEW,
	CONTACTED,
	IN_DISCUSSION,
	CONVERTED,
	REJECTED,
	ARCHIVED;

	private static final Map<InquiryStatus, Set<InquiryStatus>> ALLOWED_TRANSITIONS =
			new EnumMap<>(InquiryStatus.class);

	static {
		ALLOWED_TRANSITIONS.put(NEW, EnumSet.of(CONTACTED, IN_DISCUSSION, CONVERTED, REJECTED, ARCHIVED));
		ALLOWED_TRANSITIONS.put(CONTACTED, EnumSet.of(IN_DISCUSSION, CONVERTED, REJECTED, ARCHIVED));
		ALLOWED_TRANSITIONS.put(IN_DISCUSSION, EnumSet.of(CONTACTED, CONVERTED, REJECTED, ARCHIVED));
		ALLOWED_TRANSITIONS.put(CONVERTED, EnumSet.of(ARCHIVED));
		ALLOWED_TRANSITIONS.put(REJECTED, EnumSet.of(ARCHIVED));
		ALLOWED_TRANSITIONS.put(ARCHIVED, EnumSet.of(NEW));
	}

	public boolean canTransitionTo(InquiryStatus target) {
		if (target == null) {
			return false;
		}
		if (this == target) {
			return true;
		}
		return ALLOWED_TRANSITIONS.getOrDefault(this, Set.of()).contains(target);
	}
}
