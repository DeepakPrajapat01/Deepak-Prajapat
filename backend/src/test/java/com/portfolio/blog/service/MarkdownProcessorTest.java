package com.portfolio.blog.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.portfolio.shared.exception.BadRequestException;
import org.junit.jupiter.api.Test;

class MarkdownProcessorTest {

	private final MarkdownProcessor processor = new MarkdownProcessor();

	@Test
	void normalizesValidMarkdownAndRendersSafeHtml() {
		String raw = "# Hello World\r\n\r\nVisit [GitHub](https://github.com/alexmercer) and `System.out.println()`.";
		String sanitized = processor.sanitizeMarkdown(raw);
		assertThat(sanitized).doesNotContain("\r");

		String html = processor.renderSafeHtml(sanitized);
		assertThat(html).contains("<h1>Hello World</h1>");
		assertThat(html).contains("href=\"https://github.com/alexmercer\"");
		assertThat(html).contains("rel=\"nofollow\"");
		assertThat(html).contains("<code>System.out.println()</code>");
	}

	@Test
	void allowsSafeRelativeAndAnchorLinks() {
		String raw = "See [Projects](/projects/demo) and [Section](#overview).";
		String sanitized = processor.sanitizeMarkdown(raw);
		String html = processor.renderSafeHtml(sanitized);
		assertThat(html).contains("href=\"/projects/demo\"");
		assertThat(html).contains("href=\"#overview\"");
	}

	@Test
	void rejectsDangerousLinkAndImageUrlSchemes() {
		assertThatThrownBy(() -> processor.sanitizeMarkdown("[Click me](javascript:alert(1))"))
				.isInstanceOf(BadRequestException.class);

		assertThatThrownBy(() -> processor.sanitizeMarkdown("[Click me](data:text/html,<script>alert(1)</script>)"))
				.isInstanceOf(BadRequestException.class);

		assertThatThrownBy(() -> processor.sanitizeMarkdown("![img](javascript:alert(1))"))
				.isInstanceOf(BadRequestException.class);

		assertThatThrownBy(() -> processor.sanitizeMarkdown("![img](data:image/svg+xml,<svg onload=alert(1)>)"))
				.isInstanceOf(BadRequestException.class);
	}

	@Test
	void rejectsEncodedWhitespaceAndProtocolRelativeUrlTricks() {
		// HTML entity-encoded javascript: scheme decoded by CommonMark parser
		assertThatThrownBy(() -> processor.sanitizeMarkdown("[Click](&#106;avascript:alert(1))"))
				.isInstanceOf(BadRequestException.class);
		assertThatThrownBy(() -> processor.sanitizeMarkdown("[Click](javascript&#58;alert(1))"))
				.isInstanceOf(BadRequestException.class);
		assertThatThrownBy(() -> processor.sanitizeMarkdown("[Click](java&#x09;script:alert(1))"))
				.isInstanceOf(BadRequestException.class);
		// Percent-encoded scheme
		assertThatThrownBy(() -> processor.sanitizeMarkdown("[Click](%6a%61%76%61%73%63%72%69%70%74:alert(1))"))
				.isInstanceOf(BadRequestException.class);
		// Protocol-relative and backslash tricks
		assertThatThrownBy(() -> processor.sanitizeMarkdown("[Click](//evil.example.com)"))
				.isInstanceOf(BadRequestException.class);
		assertThatThrownBy(() -> processor.sanitizeMarkdown("[Click](/\\evil.example.com)"))
				.isInstanceOf(BadRequestException.class);
	}

	@Test
	void rejectsDisallowedEmbeddedHtmlPayloads() {
		assertThatThrownBy(() -> processor.sanitizeMarkdown("<script>alert('xss')</script>"))
				.isInstanceOf(BadRequestException.class);

		assertThatThrownBy(() -> processor.sanitizeMarkdown("Hello <img src=\"https://example.com/a.png\" onerror=\"alert(1)\">"))
				.isInstanceOf(BadRequestException.class);

		assertThatThrownBy(() -> processor.sanitizeMarkdown("<svg onload=\"alert(1)\"></svg>"))
				.isInstanceOf(BadRequestException.class);

		assertThatThrownBy(() -> processor.sanitizeMarkdown("<iframe src=\"https://evil.example.com\"></iframe>"))
				.isInstanceOf(BadRequestException.class);

		assertThatThrownBy(() -> processor.sanitizeMarkdown("<object data=\"https://evil.example.com\"></object>"))
				.isInstanceOf(BadRequestException.class);

		assertThatThrownBy(() -> processor.sanitizeMarkdown("<a href=\"javascript:alert(1)\">click</a>"))
				.isInstanceOf(BadRequestException.class);

		assertThatThrownBy(() -> processor.sanitizeMarkdown("<details open ontoggle=\"alert(1)\">x</details>"))
				.isInstanceOf(BadRequestException.class);

		assertThatThrownBy(() -> processor.sanitizeMarkdown("<scr<script>ipt>alert(1)</script>"))
				.isInstanceOf(BadRequestException.class);
	}

	@Test
	void renderSafeHtmlEscapesAndSanitizesUntrustedHtml() {
		String rendered = processor.renderSafeHtml(
				"Safe text <script>alert(1)</script> <svg onload=alert(1)> <iframe src=\"x\"></iframe>");
		assertThat(rendered).doesNotContain("<script");
		assertThat(rendered).doesNotContain("<svg");
		assertThat(rendered).doesNotContain("<iframe");
		assertThat(rendered).doesNotContain("onload=");
	}
}
