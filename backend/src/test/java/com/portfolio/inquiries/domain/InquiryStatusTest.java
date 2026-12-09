package com.portfolio.inquiries.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class InquiryStatusTest {

	@Test
	void verifiesEveryPermittedAndRejectedLifecycleTransition() {
		Map<InquiryStatus, Set<InquiryStatus>> expectedAllowed = Map.of(
				InquiryStatus.NEW, EnumSet.allOf(InquiryStatus.class),
				InquiryStatus.CONTACTED, EnumSet.of(
						InquiryStatus.CONTACTED,
						InquiryStatus.IN_DISCUSSION,
						InquiryStatus.CONVERTED,
						InquiryStatus.REJECTED,
						InquiryStatus.ARCHIVED),
				InquiryStatus.IN_DISCUSSION, EnumSet.of(
						InquiryStatus.CONTACTED,
						InquiryStatus.IN_DISCUSSION,
						InquiryStatus.CONVERTED,
						InquiryStatus.REJECTED,
						InquiryStatus.ARCHIVED),
				InquiryStatus.CONVERTED, EnumSet.of(InquiryStatus.CONVERTED, InquiryStatus.ARCHIVED),
				InquiryStatus.REJECTED, EnumSet.of(InquiryStatus.REJECTED, InquiryStatus.ARCHIVED),
				InquiryStatus.ARCHIVED, EnumSet.of(InquiryStatus.ARCHIVED, InquiryStatus.NEW));

		for (InquiryStatus from : InquiryStatus.values()) {
			Set<InquiryStatus> allowedTargets = expectedAllowed.get(from);
			for (InquiryStatus to : InquiryStatus.values()) {
				assertThat(from.canTransitionTo(to))
						.as("Transition %s -> %s", from, to)
						.isEqualTo(allowedTargets.contains(to));
			}
			assertThat(from.canTransitionTo(null)).isFalse();
		}
	}
}
