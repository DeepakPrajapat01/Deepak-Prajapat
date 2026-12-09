package com.portfolio.blog.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ReadingTimeCalculatorTest {

	private final ReadingTimeCalculator calculator = new ReadingTimeCalculator(200);

	@Test
	void returnsMinimumOneMinuteForShortContent() {
		assertThat(calculator.calculateMinutes("# Short title\n\nJust five words here.")).isEqualTo(1);
	}

	@Test
	void calculatesMinutesExcludingMarkdownSyntax() {
		StringBuilder body = new StringBuilder("# Heading\n\n");
		for (int i = 0; i < 450; i++) {
			body.append("word ");
		}
		// 451 words at 200 WPM => ceil(451 / 200) = 3 minutes
		assertThat(calculator.calculateMinutes(body.toString())).isEqualTo(3);
	}
}
