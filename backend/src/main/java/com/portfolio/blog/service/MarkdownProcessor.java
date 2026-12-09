package com.portfolio.blog.service;

import com.portfolio.shared.exception.BadRequestException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.commonmark.node.AbstractVisitor;
import org.commonmark.node.HtmlBlock;
import org.commonmark.node.HtmlInline;
import org.commonmark.node.Image;
import org.commonmark.node.Link;
import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.owasp.html.HtmlChangeListener;
import org.owasp.html.HtmlPolicyBuilder;
import org.owasp.html.PolicyFactory;
import org.springframework.stereotype.Component;

/**
 * Dedicated Markdown normalizer, validator, and allowlist HTML sanitizer.
 * Isolates Markdown parsing and XSS sanitization from controllers and persistence.
 */
@Component
public class MarkdownProcessor {

	private static final Set<String> ALLOWED_LINK_SCHEMES = Set.of("http", "https", "mailto");
	private static final Set<String> ALLOWED_IMAGE_SCHEMES = Set.of("http", "https");
	private static final Pattern CONTROL_CHARS = Pattern.compile("[\\u0000-\\u001F\\u007F]");

	private final Parser markdownParser;
	private final HtmlRenderer htmlRenderer;
	private final PolicyFactory htmlSanitizerPolicy;

	public MarkdownProcessor() {
		this.markdownParser = Parser.builder().build();
		this.htmlRenderer = HtmlRenderer.builder()
				.escapeHtml(true)
				.sanitizeUrls(true)
				.build();
		this.htmlSanitizerPolicy = new HtmlPolicyBuilder()
				.allowElements(
						"p", "br", "hr",
						"h1", "h2", "h3", "h4", "h5", "h6",
						"strong", "b", "em", "i", "del", "s",
						"blockquote", "pre", "code",
						"ul", "ol", "li",
						"table", "thead", "tbody", "tr", "th", "td",
						"a", "img")
				.allowUrlProtocols("http", "https", "mailto")
				.allowAttributes("href", "title").onElements("a")
				.requireRelNofollowOnLinks()
				.allowAttributes("src", "alt", "title").onElements("img")
				.allowAttributes("class").matching(Pattern.compile("^language-[a-zA-Z0-9_-]+$")).onElements("code")
				.toFactory();
	}

	/**
	 * Normalizes, validates URLs/embedded HTML against the OWASP allowlist policy,
	 * and returns safe Markdown for storage.
	 */
	public String sanitizeMarkdown(String rawMarkdown) {
		if (rawMarkdown == null || rawMarkdown.isBlank()) {
			throw new BadRequestException("Blog post body is required");
		}
		String normalized = rawMarkdown.replace("\r\n", "\n").replace("\r", "\n").trim();
		Node document = markdownParser.parse(normalized);

		document.accept(new AbstractVisitor() {
			@Override
			public void visit(Link link) {
				validateDestination(link.getDestination(), ALLOWED_LINK_SCHEMES, "link");
				visitChildren(link);
			}

			@Override
			public void visit(Image image) {
				validateDestination(image.getDestination(), ALLOWED_IMAGE_SCHEMES, "image");
				visitChildren(image);
			}

			@Override
			public void visit(HtmlBlock htmlBlock) {
				validateRawHtmlWithPolicy(htmlBlock.getLiteral());
				super.visit(htmlBlock);
			}

			@Override
			public void visit(HtmlInline htmlInline) {
				validateRawHtmlWithPolicy(htmlInline.getLiteral());
				super.visit(htmlInline);
			}
		});

		return normalized;
	}

	/**
	 * Renders Markdown to HTML with HTML escaping and OWASP allowlist sanitization.
	 */
	public String renderSafeHtml(String markdown) {
		if (markdown == null || markdown.isBlank()) {
			return "";
		}
		Node document = markdownParser.parse(markdown);
		String rendered = htmlRenderer.render(document);
		return htmlSanitizerPolicy.sanitize(rendered);
	}

	private void validateRawHtmlWithPolicy(String htmlLiteral) {
		if (htmlLiteral == null || htmlLiteral.isBlank()) {
			return;
		}
		List<String> rejectedConstructs = new ArrayList<>();
		HtmlChangeListener<List<String>> listener = new HtmlChangeListener<>() {
			@Override
			public void discardedTag(List<String> context, String elementName) {
				context.add("tag:" + elementName);
			}

			@Override
			public void discardedAttributes(
					List<String> context, String elementName, String... attributeNames) {
				context.add("attr:" + elementName + ":" + String.join(",", attributeNames));
			}
		};
		htmlSanitizerPolicy.sanitize(htmlLiteral, listener, rejectedConstructs);
		if (!rejectedConstructs.isEmpty()) {
			throw new BadRequestException("Markdown contains disallowed embedded HTML");
		}
	}

	private void validateDestination(String destination, Set<String> allowedSchemes, String kind) {
		if (destination == null || destination.isBlank()) {
			throw new BadRequestException("Markdown " + kind + " URL must not be empty");
		}
		String trimmed = destination.trim();
		if (CONTROL_CHARS.matcher(trimmed).find()) {
			throw new BadRequestException("Markdown " + kind + " URL contains invalid control characters");
		}
		// Allow relative paths starting with '/' (excluding protocol-relative '//' or '/\')
		if (trimmed.startsWith("/") && !trimmed.startsWith("//") && !trimmed.contains("\\")) {
			return;
		}
		if (trimmed.startsWith("#")) {
			return;
		}
		try {
			URI uri = new URI(trimmed);
			String scheme = uri.getScheme();
			if (scheme == null || !allowedSchemes.contains(scheme.toLowerCase(Locale.ROOT))) {
				throw new BadRequestException("Markdown " + kind + " uses a disallowed URL scheme");
			}
			if (!"mailto".equalsIgnoreCase(scheme) && (uri.getHost() == null || uri.getHost().isBlank())) {
				throw new BadRequestException("Markdown " + kind + " URL must include a valid host");
			}
		} catch (URISyntaxException ex) {
			throw new BadRequestException("Markdown " + kind + " URL is malformed");
		}
	}
}
